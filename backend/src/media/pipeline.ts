import {
  blockedFingerprints,
  findJobByMediaConvertId,
  findJobByRekognitionId,
  findJobByTranscribeName,
  findJobByVideoId,
  getSound,
  getVideo,
  incrementSoundUsage,
  insertCopyrightCheck,
  insertOriginalSound,
  insertProcessingNotification,
  latestCopyrightCheck,
  saveTranscribeCaptions,
  setVideoState,
  updateJobIds,
  updateSoundCopyright,
  upsertVideoAsset,
} from "./store.js";
import {
  getObjectBuffer,
  getRekognitionModeration,
  getTranscribeJob,
  listProcessedKeys,
  processedBucket,
  putProcessedObject,
  startMediaConvertJob,
  startRekognitionModeration,
  startTranscribeJob,
} from "./aws.js";
import { fingerprintAudio } from "./fingerprint.js";
import { parseVtt, serializeVtt } from "./vtt.js";

const BLOCK_LABELS = new Set([
  "Explicit Nudity",
  "Graphic Violence",
  "Visually Disturbing",
  "Hate Symbols",
]);

export async function startProcessingPipeline(input: {
  videoId: string;
  rawKey: string;
  durationMs: number;
  height: number | null;
}): Promise<void> {
  const media = await startMediaConvertJob(input);
  const rekognitionJobId = await startRekognitionModeration(input.rawKey, input.videoId);
  await updateJobIds({
    videoId: input.videoId,
    mediaConvertJobId: media.jobId,
    rekognitionJobId,
    progress: 10,
    status: "processing",
  });
}

function pickKey(keys: string[], predicate: (key: string) => boolean, fallback: string): string {
  return keys.find(predicate) ?? fallback;
}

async function registerOutputs(videoId: string): Promise<{ audioKey: string; wavKey: string }> {
  const prefix = `videos/${videoId}`;
  const keys = await listProcessedKeys(`${prefix}/`);
  const assets: Array<{ kind: string; key: string }> = [
    {
      kind: "hls_master",
      key: pickKey(keys, (key) => key.endsWith("/hls/index.m3u8") || key.endsWith(".m3u8") && key.includes("/hls/") && !/_\d+\.m3u8$/.test(key), `${prefix}/hls/index.m3u8`),
    },
    {
      kind: "dash_manifest",
      key: pickKey(keys, (key) => key.endsWith(".mpd"), `${prefix}/dash/index.mpd`),
    },
    {
      kind: "cover",
      key: pickKey(keys, (key) => key.includes("/cover/") && (key.endsWith(".jpg") || key.endsWith(".jpeg") || key.endsWith(".png")), `${prefix}/cover/original.0000000.jpg`),
    },
    {
      kind: "audio_aac",
      key: pickKey(keys, (key) => key.includes("/audio/") && (key.endsWith(".mp4") || key.endsWith(".m4a")), `${prefix}/audio/original_full.mp4`),
    },
    {
      kind: "audio_wav",
      key: pickKey(keys, (key) => key.includes("/audio/") && key.endsWith(".wav"), `${prefix}/audio/original_fingerprint.wav`),
    },
    {
      kind: "mp4_download",
      key: pickKey(keys, (key) => key.includes("/download/") && key.endsWith(".mp4"), `${prefix}/download/original_chamey.mp4`),
    },
  ];
  for (const asset of assets) {
    await upsertVideoAsset({
      videoId,
      kind: asset.kind,
      s3Key: asset.key,
      cloudfrontPath: `/${asset.key}`,
    });
  }
  return {
    audioKey: assets.find((asset) => asset.kind === "audio_aac")?.key ?? `${prefix}/audio/original_full.mp4`,
    wavKey: assets.find((asset) => asset.kind === "audio_wav")?.key ?? `${prefix}/audio/original_fingerprint.wav`,
  };
}

async function runCopyrightCheck(videoId: string, wavKey: string, audioKey: string): Promise<"clear" | "match" | "error"> {
  const video = await getVideo(videoId);
  if (!video) {
    return "error";
  }
  const wav = await getObjectBuffer(processedBucket(), wavKey);
  const blocked = await blockedFingerprints();
  const fingerprint = await fingerprintAudio(wav, blocked);
  let soundId = video.sound_id;
  if (!soundId) {
    soundId = await insertOriginalSound({
      videoId,
      artistUserId: video.creator_id,
      title: video.caption.trim() || "Original sound",
      durationMs: video.duration_ms ?? 1000,
      audioKey,
      reuseAllowed: video.allow_sound_reuse,
    });
  } else {
    await incrementSoundUsage(soundId);
  }
  await insertCopyrightCheck({
    videoId,
    soundId,
    vendor: fingerprint.vendor,
    vendorJobId: fingerprint.vendorJobId,
    result: fingerprint.result,
    matchedTitle: fingerprint.matchedTitle,
    matchedArtist: fingerprint.matchedArtist,
    confidence: fingerprint.confidence,
    fingerprint: fingerprint.fingerprint,
  });
  const sound = await getSound(soundId);
  if (fingerprint.result === "match") {
    await updateSoundCopyright({
      soundId,
      fingerprint: fingerprint.fingerprint,
      copyrightState: "match",
      status: "copyright_blocked",
      reuseAllowed: false,
    });
    return "match";
  }
  if (fingerprint.result === "error") {
    return "error";
  }
  await updateSoundCopyright({
    soundId,
    fingerprint: fingerprint.fingerprint,
    copyrightState: "clear",
    status: sound?.reuse_allowed === false || video.allow_sound_reuse === false ? "reuse_disabled" : "active",
    reuseAllowed: video.allow_sound_reuse && sound?.reuse_allowed !== false,
  });
  return "clear";
}

async function startCaptions(videoId: string, audioKey: string): Promise<void> {
  const job = await findJobByVideoId(videoId);
  if (job?.transcribe_job_name) {
    return;
  }
  const jobName = await startTranscribeJob({
    videoId,
    audioKey,
  });
  await updateJobIds({ videoId, transcribeJobName: jobName, progress: 70 });
}

async function rekognitionState(jobId: string | null): Promise<"pending" | "clean" | "flagged" | "blocked"> {
  if (!jobId) {
    return "pending";
  }
  const result = await getRekognitionModeration(jobId);
  if (result.JobStatus === "IN_PROGRESS") {
    return "pending";
  }
  if (result.JobStatus !== "SUCCEEDED") {
    return "flagged";
  }
  const labels = result.ModerationLabels ?? [];
  const blocked = labels.some((label) => BLOCK_LABELS.has(label.ModerationLabel?.ParentName ?? "") || BLOCK_LABELS.has(label.ModerationLabel?.Name ?? ""));
  if (blocked) {
    return "blocked";
  }
  if (labels.length > 0) {
    return "flagged";
  }
  return "clean";
}

export async function finalizeIfReady(videoId: string): Promise<void> {
  const video = await getVideo(videoId);
  const job = await findJobByVideoId(videoId);
  if (!video || !job || video.status === "ready" || video.status === "blocked" || video.status === "failed") {
    return;
  }
  const copyright = await latestCopyrightCheck(videoId);
  if (!copyright || copyright.result === "pending") {
    return;
  }
  const moderation = await rekognitionState(job.rekognition_job_id);
  if (moderation === "pending") {
    return;
  }
  if (copyright.result === "match" || moderation === "blocked") {
    await setVideoState({
      videoId,
      status: "blocked",
      moderationState: moderation === "blocked" ? "blocked" : video.moderation_state,
      failureCode: copyright.result === "match" ? "copyright_match" : "moderation_blocked",
    });
    await updateJobIds({ videoId, status: "failed", progress: 100, errorCode: "blocked" });
    await insertProcessingNotification(video.creator_id, videoId, "blocked");
    return;
  }
  if (copyright.result === "error") {
    await setVideoState({
      videoId,
      status: "failed",
      failureCode: "copyright_check_failed",
    });
    await updateJobIds({ videoId, status: "failed", errorCode: "copyright_check_failed" });
    await insertProcessingNotification(video.creator_id, videoId, "failed");
    return;
  }
  await setVideoState({
    videoId,
    status: "ready",
    moderationState: moderation === "flagged" ? "flagged" : "clean",
    published: true,
  });
  await updateJobIds({ videoId, status: "completed", progress: 100 });
  await insertProcessingNotification(video.creator_id, videoId, "ready");
}

export async function handleMediaConvertEvent(detail: {
  jobId?: string;
  status?: string;
  userMetadata?: { videoId?: string };
}): Promise<void> {
  const jobId = detail.jobId;
  if (!jobId) {
    return;
  }
  const job = await findJobByMediaConvertId(jobId);
  const videoId = job?.video_id ?? detail.userMetadata?.videoId;
  if (!videoId) {
    return;
  }
  if (detail.status === "ERROR" || detail.status === "CANCELED") {
    const video = await getVideo(videoId);
    await setVideoState({ videoId, status: "failed", failureCode: "mediaconvert_failed" });
    await updateJobIds({ videoId, status: "failed", errorCode: "mediaconvert_failed" });
    if (video) {
      await insertProcessingNotification(video.creator_id, videoId, "failed");
    }
    return;
  }
  if (detail.status !== "COMPLETE") {
    await updateJobIds({ videoId, progress: 40 });
    return;
  }
  const outputs = await registerOutputs(videoId);
  await updateJobIds({ videoId, progress: 60 });
  try {
    await runCopyrightCheck(videoId, outputs.wavKey, outputs.audioKey);
  } catch (error) {
    console.error("copyright_check_failed", { videoId, reason: error instanceof Error ? error.message : "unknown" });
    const video = await getVideo(videoId);
    await insertCopyrightCheck({
      videoId,
      soundId: video?.sound_id ?? null,
      vendor: "chamey-local",
      vendorJobId: null,
      result: "error",
      matchedTitle: null,
      matchedArtist: null,
      confidence: null,
      fingerprint: "",
    });
  }
  try {
    await startCaptions(videoId, outputs.audioKey);
  } catch (error) {
    console.error("transcribe_start_failed", { videoId, reason: error instanceof Error ? error.message : "unknown" });
    await saveTranscribeCaptions({
      videoId,
      locale: "en",
      jobName: `failed-${videoId}`,
      vttKey: "",
      cues: [],
      status: "failed",
    });
  }
  await finalizeIfReady(videoId);
}

export async function handleTranscribeEvent(detail: {
  TranscriptionJobName?: string;
  TranscriptionJobStatus?: string;
}): Promise<void> {
  const jobName = detail.TranscriptionJobName;
  if (!jobName) {
    return;
  }
  const job = await findJobByTranscribeName(jobName);
  if (!job) {
    return;
  }
  if (detail.TranscriptionJobStatus === "FAILED") {
    await saveTranscribeCaptions({
      videoId: job.video_id,
      locale: "en",
      jobName,
      vttKey: "",
      cues: [],
      status: "failed",
    });
    await finalizeIfReady(job.video_id);
    return;
  }
  if (detail.TranscriptionJobStatus !== "COMPLETED") {
    return;
  }
  const transcribe = await getTranscribeJob(jobName);
  const locale = transcribe.TranscriptionJob?.LanguageCode?.startsWith("ro") ? "ro" : "en";
  const vttKey = `videos/${job.video_id}/captions/${jobName}.vtt`;
  let cues: Array<{ startMs: number; endMs: number; body: string }> = [];
  try {
    const vtt = (await getObjectBuffer(processedBucket(), vttKey)).toString("utf8");
    cues = parseVtt(vtt);
    await putProcessedObject(`videos/${job.video_id}/captions/live.vtt`, serializeVtt(cues), "text/vtt");
    await upsertVideoAsset({
      videoId: job.video_id,
      kind: "captions_vtt",
      s3Key: `videos/${job.video_id}/captions/live.vtt`,
      cloudfrontPath: `/videos/${job.video_id}/captions/live.vtt`,
    });
  } catch (error) {
    console.error("transcribe_vtt_read_failed", { jobName, reason: error instanceof Error ? error.message : "unknown" });
  }
  await saveTranscribeCaptions({
    videoId: job.video_id,
    locale,
    jobName,
    vttKey,
    cues,
    status: cues.length > 0 ? "ready" : "failed",
  });
  await finalizeIfReady(job.video_id);
}

export async function handleRekognitionEvent(payload: { JobId?: string; Status?: string }): Promise<void> {
  const jobId = payload.JobId;
  if (!jobId) {
    return;
  }
  const job = await findJobByRekognitionId(jobId);
  if (!job) {
    return;
  }
  await finalizeIfReady(job.video_id);
}
