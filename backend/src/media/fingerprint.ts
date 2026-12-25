import { createHash } from "node:crypto";

export type FingerprintResult = {
  fingerprint: string;
  vendor: string;
  result: "clear" | "match" | "error";
  matchedTitle: string | null;
  matchedArtist: string | null;
  confidence: number | null;
  vendorJobId: string | null;
};

type WavPcm = {
  sampleRate: number;
  channels: number;
  samples: Int16Array;
};

export function parseWavPcm(buffer: Buffer): WavPcm {
  if (buffer.length < 44 || buffer.toString("ascii", 0, 4) !== "RIFF" || buffer.toString("ascii", 8, 12) !== "WAVE") {
    throw new Error("Audio fingerprint requires a WAV PCM payload");
  }
  let offset = 12;
  let sampleRate = 0;
  let channels = 0;
  let bitsPerSample = 0;
  let dataOffset = -1;
  let dataSize = 0;
  while (offset + 8 <= buffer.length) {
    const chunkId = buffer.toString("ascii", offset, offset + 4);
    const chunkSize = buffer.readUInt32LE(offset + 4);
    const chunkData = offset + 8;
    if (chunkId === "fmt ") {
      const audioFormat = buffer.readUInt16LE(chunkData);
      channels = buffer.readUInt16LE(chunkData + 2);
      sampleRate = buffer.readUInt32LE(chunkData + 4);
      bitsPerSample = buffer.readUInt16LE(chunkData + 14);
      if (audioFormat !== 1 || bitsPerSample !== 16) {
        throw new Error("Audio fingerprint requires 16-bit PCM WAV");
      }
    } else if (chunkId === "data") {
      dataOffset = chunkData;
      dataSize = chunkSize;
      break;
    }
    offset = chunkData + chunkSize + (chunkSize % 2);
  }
  if (dataOffset < 0 || sampleRate <= 0 || channels <= 0) {
    throw new Error("WAV payload is missing PCM data");
  }
  const sampleCount = Math.floor(dataSize / 2);
  const samples = new Int16Array(sampleCount);
  for (let i = 0; i < sampleCount; i += 1) {
    samples[i] = buffer.readInt16LE(dataOffset + i * 2);
  }
  return { sampleRate, channels, samples };
}

function mixToMono(pcm: WavPcm): Float64Array {
  const frames = Math.floor(pcm.samples.length / pcm.channels);
  const mono = new Float64Array(frames);
  for (let i = 0; i < frames; i += 1) {
    let sum = 0;
    for (let channel = 0; channel < pcm.channels; channel += 1) {
      sum += pcm.samples[i * pcm.channels + channel] ?? 0;
    }
    mono[i] = sum / pcm.channels / 32768;
  }
  return mono;
}

export function computeLocalFingerprint(buffer: Buffer): string {
  const pcm = parseWavPcm(buffer);
  const mono = mixToMono(pcm);
  const window = Math.max(1, Math.floor(pcm.sampleRate / 10));
  const bands = 8;
  const hashes: string[] = [];
  for (let start = 0; start + window <= mono.length; start += window) {
    const energies = new Array<number>(bands).fill(0);
    for (let i = 0; i < window; i += 1) {
      const sample = mono[start + i] ?? 0;
      const band = Math.min(bands - 1, Math.floor((i / window) * bands));
      energies[band] = (energies[band] ?? 0) + sample * sample;
    }
    const signature = energies
      .map((energy) => Math.min(255, Math.round(Math.sqrt(energy / window) * 255)))
      .join(",");
    hashes.push(signature);
  }
  return createHash("sha256").update(hashes.join("|")).digest("hex");
}

export function fingerprintsMatch(left: string, right: string): boolean {
  return left.length > 0 && left === right;
}

type AcrCloudConfig = {
  host: string;
  accessKey: string;
  accessSecret: string;
};

export function acrCloudConfigFromEnv(): AcrCloudConfig | null {
  const host = process.env.CHAMEY_ACRCLOUD_HOST?.trim();
  const accessKey = process.env.CHAMEY_ACRCLOUD_ACCESS_KEY?.trim();
  const accessSecret = process.env.CHAMEY_ACRCLOUD_ACCESS_SECRET?.trim();
  if (!host || !accessKey || !accessSecret) {
    return null;
  }
  return { host, accessKey, accessSecret };
}

async function identifyWithAcrCloud(
  wav: Buffer,
  config: AcrCloudConfig,
): Promise<Pick<FingerprintResult, "result" | "matchedTitle" | "matchedArtist" | "confidence" | "vendorJobId">> {
  const timestamp = Math.floor(Date.now() / 1000).toString();
  const stringToSign = ["POST", "/v1/identify", config.accessKey, "audio", "1", timestamp].join("\n");
  const { createHmac } = await import("node:crypto");
  const signature = createHmac("sha1", config.accessSecret).update(stringToSign).digest("base64");
  const boundary = `chamey${Date.now()}`;
  const fields: Array<[string, string]> = [
    ["access_key", config.accessKey],
    ["sample_bytes", String(wav.length)],
    ["timestamp", timestamp],
    ["signature", signature],
    ["data_type", "audio"],
    ["signature_version", "1"],
  ];
  const chunks: Buffer[] = [];
  for (const [name, value] of fields) {
    chunks.push(
      Buffer.from(
        `--${boundary}\r\nContent-Disposition: form-data; name="${name}"\r\n\r\n${value}\r\n`,
      ),
    );
  }
  chunks.push(
    Buffer.from(
      `--${boundary}\r\nContent-Disposition: form-data; name="sample"; filename="sample.wav"\r\nContent-Type: audio/wav\r\n\r\n`,
    ),
  );
  chunks.push(wav);
  chunks.push(Buffer.from(`\r\n--${boundary}--\r\n`));
  const body = Buffer.concat(chunks);
  const response = await fetch(`https://${config.host}/v1/identify`, {
    method: "POST",
    headers: { "content-type": `multipart/form-data; boundary=${boundary}` },
    body,
  });
  if (!response.ok) {
    throw new Error(`ACRCloud identify failed with HTTP ${response.status}`);
  }
  const payload = (await response.json()) as {
    status?: { code?: number; msg?: string };
    metadata?: { music?: Array<{ title?: string; artists?: Array<{ name?: string }>; score?: number; acrid?: string }> };
  };
  const music = payload.metadata?.music?.[0];
  if (payload.status?.code === 0 && music) {
    return {
      result: "match",
      matchedTitle: music.title ?? null,
      matchedArtist: music.artists?.[0]?.name ?? null,
      confidence: typeof music.score === "number" ? music.score : null,
      vendorJobId: music.acrid ?? null,
    };
  }
  if (payload.status?.code === 1001 || payload.status?.code === 0) {
    return {
      result: "clear",
      matchedTitle: null,
      matchedArtist: null,
      confidence: null,
      vendorJobId: null,
    };
  }
  throw new Error(payload.status?.msg ?? "ACRCloud identify returned an unexpected status");
}

export async function fingerprintAudio(
  wav: Buffer,
  blockedFingerprints: string[],
): Promise<FingerprintResult> {
  const fingerprint = computeLocalFingerprint(wav);
  const localMatch = blockedFingerprints.some((blocked) => fingerprintsMatch(blocked, fingerprint));
  if (localMatch) {
    return {
      fingerprint,
      vendor: "chamey-local",
      result: "match",
      matchedTitle: null,
      matchedArtist: null,
      confidence: 100,
      vendorJobId: null,
    };
  }

  const acr = acrCloudConfigFromEnv();
  if (acr) {
    const identified = await identifyWithAcrCloud(wav, acr);
    return {
      fingerprint,
      vendor: "acrcloud",
      ...identified,
    };
  }

  return {
    fingerprint,
    vendor: "chamey-local",
    result: "clear",
    matchedTitle: null,
    matchedArtist: null,
    confidence: null,
    vendorJobId: null,
  };
}
