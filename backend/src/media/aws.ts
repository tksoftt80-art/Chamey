import {
  AbortMultipartUploadCommand,
  CompleteMultipartUploadCommand,
  CreateMultipartUploadCommand,
  GetObjectCommand,
  HeadObjectCommand,
  ListObjectsV2Command,
  ListPartsCommand,
  PutObjectCommand,
  S3Client,
  UploadPartCommand,
} from "@aws-sdk/client-s3";
import { getSignedUrl } from "@aws-sdk/s3-request-presigner";
import {
  CreateJobCommand,
  GetJobCommand,
  MediaConvertClient,
} from "@aws-sdk/client-mediaconvert";
import {
  GetContentModerationCommand,
  RekognitionClient,
  StartContentModerationCommand,
} from "@aws-sdk/client-rekognition";
import {
  GetTranscriptionJobCommand,
  StartTranscriptionJobCommand,
  TranscribeClient,
} from "@aws-sdk/client-transcribe";

function requiredEnv(name: string): string {
  const value = process.env[name];
  if (!value || value.trim() === "") {
    throw new Error(`Missing required environment variable ${name}`);
  }
  return value;
}

export function rawBucket(): string {
  return requiredEnv("CHAMEY_RAW_BUCKET");
}

export function processedBucket(): string {
  return requiredEnv("CHAMEY_PROCESSED_BUCKET");
}

export function mediaConvertRoleArn(): string {
  return requiredEnv("CHAMEY_MEDIACONVERT_ROLE_ARN");
}

const s3 = new S3Client({});
const mediaConvert = new MediaConvertClient({});
const rekognition = new RekognitionClient({});
const transcribe = new TranscribeClient({});

export async function createMultipartUpload(key: string, mimeType: string): Promise<string> {
  const response = await s3.send(
    new CreateMultipartUploadCommand({
      Bucket: rawBucket(),
      Key: key,
      ContentType: mimeType,
      ServerSideEncryption: "aws:kms",
      SSEKMSKeyId: process.env.CHAMEY_DATA_KEY_ARN,
    }),
  );
  if (!response.UploadId) {
    throw new Error("S3 did not return a multipart upload id");
  }
  return response.UploadId;
}

export async function presignUploadPart(
  key: string,
  uploadId: string,
  partNumber: number,
): Promise<string> {
  return getSignedUrl(
    s3,
    new UploadPartCommand({
      Bucket: rawBucket(),
      Key: key,
      UploadId: uploadId,
      PartNumber: partNumber,
    }),
    { expiresIn: 60 * 60 },
  );
}

export async function listUploadedParts(
  key: string,
  uploadId: string,
): Promise<Array<{ partNumber: number; etag: string; byteSize: number }>> {
  const parts: Array<{ partNumber: number; etag: string; byteSize: number }> = [];
  let marker: string | undefined;
  do {
    const response = await s3.send(
      new ListPartsCommand({
        Bucket: rawBucket(),
        Key: key,
        UploadId: uploadId,
        PartNumberMarker: marker,
      }),
    );
    for (const part of response.Parts ?? []) {
      if (part.PartNumber && part.ETag) {
        parts.push({
          partNumber: part.PartNumber,
          etag: part.ETag.replaceAll('"', ""),
          byteSize: part.Size ?? 0,
        });
      }
    }
    marker = response.IsTruncated ? response.NextPartNumberMarker : undefined;
  } while (marker);
  return parts;
}

export async function completeMultipartUpload(
  key: string,
  uploadId: string,
  parts: Array<{ partNumber: number; etag: string }>,
): Promise<void> {
  await s3.send(
    new CompleteMultipartUploadCommand({
      Bucket: rawBucket(),
      Key: key,
      UploadId: uploadId,
      MultipartUpload: {
        Parts: parts
          .slice()
          .sort((a, b) => a.partNumber - b.partNumber)
          .map((part) => ({
            ETag: part.etag,
            PartNumber: part.partNumber,
          })),
      },
    }),
  );
}

export async function abortMultipartUpload(key: string, uploadId: string): Promise<void> {
  await s3.send(
    new AbortMultipartUploadCommand({
      Bucket: rawBucket(),
      Key: key,
      UploadId: uploadId,
    }),
  );
}

export async function headRawObject(key: string): Promise<{ contentLength: number }> {
  const response = await s3.send(
    new HeadObjectCommand({
      Bucket: rawBucket(),
      Key: key,
    }),
  );
  return { contentLength: response.ContentLength ?? 0 };
}

export async function getObjectBuffer(bucket: string, key: string): Promise<Buffer> {
  const response = await s3.send(new GetObjectCommand({ Bucket: bucket, Key: key }));
  const bytes = await response.Body?.transformToByteArray();
  if (!bytes) {
    throw new Error(`S3 object ${bucket}/${key} is empty`);
  }
  return Buffer.from(bytes);
}

export async function putProcessedObject(
  key: string,
  body: Buffer | string,
  contentType: string,
): Promise<void> {
  await s3.send(
    new PutObjectCommand({
      Bucket: processedBucket(),
      Key: key,
      Body: body,
      ContentType: contentType,
      ServerSideEncryption: "aws:kms",
      SSEKMSKeyId: process.env.CHAMEY_DATA_KEY_ARN,
    }),
  );
}

export type MediaConvertOutputs = {
  jobId: string;
};

export async function startMediaConvertJob(input: {
  videoId: string;
  rawKey: string;
  durationMs: number;
  height: number | null;
}): Promise<MediaConvertOutputs> {
  const rawUri = `s3://${rawBucket()}/${input.rawKey}`;
  const dest = `s3://${processedBucket()}/videos/${input.videoId}/`;
  const watermark = `s3://${processedBucket()}/brand/watermark.png`;
  const maxHeight = input.height && input.height > 0 ? input.height : 1080;
  const renditions = [360, 540, 720, 1080].filter((height) => height <= Math.max(360, maxHeight));

  const hlsOutputs = renditions.map((height) => ({
    NameModifier: `_${height}`,
    ContainerSettings: { Container: "M3U8" as const },
    VideoDescription: {
      Height: height,
      CodecSettings: {
        Codec: "H_264" as const,
        H264Settings: {
          RateControlMode: "QVBR" as const,
          MaxBitrate: height >= 1080 ? 5_000_000 : height >= 720 ? 3_000_000 : 1_500_000,
          QvbrSettings: { QvbrQualityLevel: 7 },
        },
      },
    },
    AudioDescriptions: [
      {
        CodecSettings: {
          Codec: "AAC" as const,
          AacSettings: { Bitrate: 96_000, CodingMode: "CODING_MODE_2_0" as const, SampleRate: 48_000 },
        },
      },
    ],
  }));

  const dashOutputs = renditions.map((height) => ({
    NameModifier: `_${height}`,
    ContainerSettings: { Container: "MPD" as const },
    VideoDescription: {
      Height: height,
      CodecSettings: {
        Codec: "H_264" as const,
        H264Settings: {
          RateControlMode: "QVBR" as const,
          MaxBitrate: height >= 1080 ? 5_000_000 : height >= 720 ? 3_000_000 : 1_500_000,
          QvbrSettings: { QvbrQualityLevel: 7 },
        },
      },
    },
    AudioDescriptions: [
      {
        CodecSettings: {
          Codec: "AAC" as const,
          AacSettings: { Bitrate: 96_000, CodingMode: "CODING_MODE_2_0" as const, SampleRate: 48_000 },
        },
      },
    ],
  }));

  const response = await mediaConvert.send(
    new CreateJobCommand({
      Role: mediaConvertRoleArn(),
      UserMetadata: { videoId: input.videoId },
      Settings: {
        Inputs: [
          {
            FileInput: rawUri,
            AudioSelectors: {
              "Audio Selector 1": { DefaultSelection: "DEFAULT" },
            },
            VideoSelector: {},
            TimecodeSource: "ZEROBASED",
          },
        ],
        OutputGroups: [
          {
            Name: "HLS",
            OutputGroupSettings: {
              Type: "HLS_GROUP_SETTINGS",
              HlsGroupSettings: {
                Destination: `${dest}hls/index`,
                SegmentLength: 4,
                MinSegmentLength: 0,
              },
            },
            Outputs: hlsOutputs,
          },
          {
            Name: "DASH",
            OutputGroupSettings: {
              Type: "DASH_ISO_GROUP_SETTINGS",
              DashIsoGroupSettings: {
                Destination: `${dest}dash/index`,
                SegmentLength: 4,
                FragmentLength: 2,
              },
            },
            Outputs: dashOutputs,
          },
          {
            Name: "Cover",
            OutputGroupSettings: {
              Type: "FILE_GROUP_SETTINGS",
              FileGroupSettings: { Destination: `${dest}cover/` },
            },
            Outputs: [
              {
                ContainerSettings: { Container: "RAW" },
                VideoDescription: {
                  CodecSettings: {
                    Codec: "FRAME_CAPTURE",
                    FrameCaptureSettings: {
                      FramerateNumerator: 1,
                      FramerateDenominator: Math.max(1, Math.round(input.durationMs / 1000)),
                      MaxCaptures: 3,
                      Quality: 80,
                    },
                  },
                },
              },
            ],
          },
          {
            Name: "Audio",
            OutputGroupSettings: {
              Type: "FILE_GROUP_SETTINGS",
              FileGroupSettings: { Destination: `${dest}audio/` },
            },
            Outputs: [
              {
                NameModifier: "_full",
                ContainerSettings: { Container: "MP4" },
                AudioDescriptions: [
                  {
                    CodecSettings: {
                      Codec: "AAC",
                      AacSettings: { Bitrate: 128_000, CodingMode: "CODING_MODE_2_0", SampleRate: 48_000 },
                    },
                  },
                ],
              },
              {
                NameModifier: "_fingerprint",
                ContainerSettings: { Container: "RAW" },
                AudioDescriptions: [
                  {
                    CodecSettings: {
                      Codec: "WAV",
                      WavSettings: { BitDepth: 16, Channels: 1, SampleRate: 16_000 },
                    },
                  },
                ],
              },
            ],
          },
          {
            Name: "Download",
            OutputGroupSettings: {
              Type: "FILE_GROUP_SETTINGS",
              FileGroupSettings: { Destination: `${dest}download/` },
            },
            Outputs: [
              {
                NameModifier: "_chamey",
                ContainerSettings: { Container: "MP4" },
                VideoDescription: {
                  CodecSettings: {
                    Codec: "H_264",
                    H264Settings: {
                      RateControlMode: "QVBR",
                      MaxBitrate: 4_000_000,
                      QvbrSettings: { QvbrQualityLevel: 7 },
                    },
                  },
                  VideoPreprocessors: {
                    ImageInserter: {
                      InsertableImages: [
                        {
                          ImageInserterInput: watermark,
                          ImageX: 24,
                          ImageY: 24,
                          Layer: 1,
                          Opacity: 70,
                        },
                      ],
                    },
                  },
                },
                AudioDescriptions: [
                  {
                    CodecSettings: {
                      Codec: "AAC",
                      AacSettings: { Bitrate: 128_000, CodingMode: "CODING_MODE_2_0", SampleRate: 48_000 },
                    },
                  },
                ],
              },
            ],
          },
        ],
      },
    }),
  );
  const jobId = response.Job?.Id;
  if (!jobId) {
    throw new Error("MediaConvert did not return a job id");
  }
  return { jobId };
}

export async function getMediaConvertJob(jobId: string) {
  return mediaConvert.send(new GetJobCommand({ Id: jobId }));
}

export async function startRekognitionModeration(rawKey: string, videoId: string): Promise<string> {
  const topic = process.env.CHAMEY_REKOGNITION_TOPIC_ARN;
  const role = process.env.CHAMEY_REKOGNITION_ROLE_ARN;
  const response = await rekognition.send(
    new StartContentModerationCommand({
      Video: { S3Object: { Bucket: rawBucket(), Name: rawKey } },
      MinConfidence: 70,
      JobTag: videoId,
      ...(topic && role
        ? { NotificationChannel: { SNSTopicArn: topic, RoleArn: role } }
        : {}),
    }),
  );
  if (!response.JobId) {
    throw new Error("Rekognition did not return a job id");
  }
  return response.JobId;
}

export async function getRekognitionModeration(jobId: string) {
  return rekognition.send(new GetContentModerationCommand({ JobId: jobId, MaxResults: 1000 }));
}

export async function startTranscribeJob(input: {
  videoId: string;
  audioKey: string;
  localeHint?: string;
}): Promise<string> {
  const jobName = `chamey-${input.videoId}-${Date.now()}`;
  await transcribe.send(
    new StartTranscriptionJobCommand({
      TranscriptionJobName: jobName,
      IdentifyLanguage: true,
      LanguageOptions: ["en-US", "ro-RO"],
      Media: { MediaFileUri: `s3://${processedBucket()}/${input.audioKey}` },
      OutputBucketName: processedBucket(),
      OutputKey: `videos/${input.videoId}/captions/`,
      Subtitles: { Formats: ["vtt"] },
    }),
  );
  return jobName;
}

export async function getTranscribeJob(jobName: string) {
  return transcribe.send(new GetTranscriptionJobCommand({ TranscriptionJobName: jobName }));
}

export async function listProcessedKeys(prefix: string): Promise<string[]> {
  const keys: string[] = [];
  let token: string | undefined;
  do {
    const response = await s3.send(
      new ListObjectsV2Command({
        Bucket: processedBucket(),
        Prefix: prefix,
        ContinuationToken: token,
      }),
    );
    for (const item of response.Contents ?? []) {
      if (item.Key) {
        keys.push(item.Key);
      }
    }
    token = response.IsTruncated ? response.NextContinuationToken : undefined;
  } while (token);
  return keys;
}
