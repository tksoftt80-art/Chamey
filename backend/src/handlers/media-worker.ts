import type { EventBridgeEvent, SNSEvent, SNSHandler } from "aws-lambda";
import {
  handleMediaConvertEvent,
  handleRekognitionEvent,
  handleTranscribeEvent,
} from "../media/pipeline.js";

type MediaConvertDetail = {
  jobId?: string;
  status?: string;
  userMetadata?: { videoId?: string };
};

type TranscribeDetail = {
  TranscriptionJobName?: string;
  TranscriptionJobStatus?: string;
};

export async function handler(
  event: EventBridgeEvent<string, MediaConvertDetail | TranscribeDetail> | SNSEvent,
): Promise<void> {
  if ("Records" in event) {
    for (const record of event.Records) {
      const payload = JSON.parse(record.Sns.Message) as { JobId?: string; Status?: string };
      await handleRekognitionEvent(payload);
    }
    return;
  }

  if (event.source === "aws.mediaconvert") {
    await handleMediaConvertEvent(event.detail as MediaConvertDetail);
    return;
  }
  if (event.source === "aws.transcribe") {
    await handleTranscribeEvent(event.detail as TranscribeDetail);
  }
}

export const snsHandler: SNSHandler = async (event) => {
  await handler(event);
};
