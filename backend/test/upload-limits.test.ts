import assert from "node:assert/strict";
import { describe, it } from "node:test";
import {
  IMPORT_MAX_BYTES,
  IMPORT_MAX_DURATION_MS,
  IN_APP_MAX_DURATION_MS,
  isBusinessRuleViolation,
  partCountFor,
  validateUploadLimits,
} from "../src/media/limits.js";
import { computeLocalFingerprint, parseWavPcm } from "../src/media/fingerprint.js";
import { parseVtt, serializeVtt } from "../src/media/vtt.js";

function wavFixture(): Buffer {
  const samples = 1600;
  const dataSize = samples * 2;
  const buffer = Buffer.alloc(44 + dataSize);
  buffer.write("RIFF", 0);
  buffer.writeUInt32LE(36 + dataSize, 4);
  buffer.write("WAVE", 8);
  buffer.write("fmt ", 12);
  buffer.writeUInt32LE(16, 16);
  buffer.writeUInt16LE(1, 20);
  buffer.writeUInt16LE(1, 22);
  buffer.writeUInt32LE(16000, 24);
  buffer.writeUInt32LE(32000, 28);
  buffer.writeUInt16LE(2, 32);
  buffer.writeUInt16LE(16, 34);
  buffer.write("data", 36);
  buffer.writeUInt32LE(dataSize, 40);
  for (let i = 0; i < samples; i += 1) {
    buffer.writeInt16LE(Math.round(Math.sin(i / 8) * 12000), 44 + i * 2);
  }
  return buffer;
}

describe("upload limits", () => {
  it("rejects camera clips longer than 8 minutes", () => {
    const issues = validateUploadLimits({
      filename: "clip.mp4",
      mimeType: "video/mp4",
      byteSize: 2_000_000,
      durationMs: IN_APP_MAX_DURATION_MS + 1,
      source: "in_app",
    });
    assert.equal(issues.some((issue) => issue.issue === "in_app_max_8_min"), true);
    assert.equal(isBusinessRuleViolation(issues), true);
  });

  it("rejects imports longer than 1 hour or larger than 8 GB", () => {
    const duration = validateUploadLimits({
      filename: "clip.mp4",
      mimeType: "video/mp4",
      byteSize: 2_000_000,
      durationMs: IMPORT_MAX_DURATION_MS + 1,
      source: "import",
    });
    const size = validateUploadLimits({
      filename: "clip.mp4",
      mimeType: "video/mp4",
      byteSize: IMPORT_MAX_BYTES + 1,
      durationMs: 10_000,
      source: "import",
    });
    assert.equal(duration.some((issue) => issue.issue === "import_max_1_hour"), true);
    assert.equal(size.some((issue) => issue.issue === "import_max_8_gb"), true);
  });

  it("accepts a valid in-app clip and counts multipart parts", () => {
    const issues = validateUploadLimits({
      filename: "clip.mp4",
      mimeType: "video/mp4",
      byteSize: 20_000_000,
      durationMs: 15_000,
      source: "in_app",
    });
    assert.deepEqual(issues, []);
    assert.equal(partCountFor(20_000_000), 3);
  });
});

describe("fingerprint and captions", () => {
  it("computes a stable local fingerprint from real PCM", () => {
    const wav = wavFixture();
    const pcm = parseWavPcm(wav);
    assert.equal(pcm.sampleRate, 16000);
    const first = computeLocalFingerprint(wav);
    const second = computeLocalFingerprint(wav);
    assert.equal(first, second);
    assert.equal(first.length, 64);
  });

  it("round-trips VTT captions", () => {
    const vtt = serializeVtt([{ startMs: 0, endMs: 1200, body: "Hello Chamey" }]);
    const cues = parseVtt(vtt);
    assert.equal(cues[0]?.body, "Hello Chamey");
    assert.equal(cues[0]?.endMs, 1200);
  });
});
