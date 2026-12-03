package ui.gdx;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.audio.Music;
import com.badlogic.gdx.backends.lwjgl3.audio.OpenALMusic;
import java.lang.reflect.Method;
import com.badlogic.gdx.files.FileHandle;
import org.lwjgl.openal.AL10;
import org.lwjgl.openal.AL11;

import java.util.Arrays;

public class AudioBeatAnalyzer {
    private static final int ENV_FPS = 60;

    private final float[] beatEnv; // Low-end kick/bass + transient beat punch (0..1)
    private final float[] highEnv; // High-end snare/hi-hat/treble energy (0..1)
    private final float durationSec;

    private AudioBeatAnalyzer(float[] beatEnv, float[] highEnv, float durationSec) {
        this.beatEnv = beatEnv;
        this.highEnv = highEnv;
        this.durationSec = Math.max(0.1f, durationSec);
    }

    public float getDurationSec() {
        return durationSec;
    }

    public float sampleBeat(float playbackSec) {
        return sampleArray(beatEnv, playbackSec);
    }

    public float sampleHigh(float playbackSec) {
        return sampleArray(highEnv, playbackSec);
    }

    private float sampleArray(float[] arr, float sec) {
        if (arr == null || arr.length == 0) return 0f;
        float wrapped = sec % durationSec;
        if (wrapped < 0f) wrapped += durationSec;
        float pos = wrapped * ENV_FPS;
        int i0 = ((int) pos) % arr.length;
        int i1 = (i0 + 1) % arr.length;
        float frac = pos - (int) pos;
        return arr[i0] + (arr[i1] - arr[i0]) * frac;
    }

    private static Method cachedGetSourceId = null;
    private static boolean sourceIdLookupDone = false;

    /** Queries the exact OpenAL hardware playback position (handles pitch changes & exact loop wrap). */
    public static float getActivePlaybackSeconds(long soundId) {
        if (soundId == -1 || Gdx.audio == null) return -1f;
        try {
            if (!sourceIdLookupDone) {
                sourceIdLookupDone = true;
                Class<?> cls = Gdx.audio.getClass();
                try {
                    cachedGetSourceId = cls.getMethod("getSourceId", long.class);
                } catch (NoSuchMethodException e) {
                    cachedGetSourceId = cls.getDeclaredMethod("getSourceId", long.class);
                    cachedGetSourceId.setAccessible(true);
                }
            }
            if (cachedGetSourceId != null) {
                int sourceId = (int) cachedGetSourceId.invoke(Gdx.audio, soundId);
                if (sourceId != -1) {
                    return AL10.alGetSourcef(sourceId, AL11.AL_SEC_OFFSET);
                }
            }
        } catch (Throwable ignored) {}
        return -1f;
    }

    /** Decodes any .ogg, .wav, or .mp3 FileHandle using LibGDX's built-in codec and extracts beat/treble curves. */
    public static AudioBeatAnalyzer analyzeFile(FileHandle file) {
        Music music = null;
        try {
            music = Gdx.audio.newMusic(file);
            if (!(music instanceof OpenALMusic oalMusic)) {
                return null;
            }
            Builder builder = null;
            byte[] buf = new byte[16384];
            int bytesRead;
            while ((bytesRead = oalMusic.read(buf)) > 0) {
                if (builder == null) {
                    int channels = Math.max(1, oalMusic.getChannels());
                    int sampleRate = Math.max(8000, oalMusic.getRate());
                    builder = new Builder(channels, sampleRate);
                }
                builder.feed(buf, bytesRead);
            }
            return (builder != null) ? builder.build() : null;
        } catch (Throwable ignored) {
            return null;
        } finally {
            if (music != null) {
                try { music.dispose(); } catch (Throwable ignored) {}
            }
        }
    }

    /** Extracts beat/treble curves directly from generated 16-bit PCM audio. */
    public static AudioBeatAnalyzer analyzePcm(byte[] pcm, int channels, int sampleRate) {
        if (pcm == null || pcm.length < 4) return null;
        Builder builder = new Builder(Math.max(1, channels), Math.max(8000, sampleRate));
        builder.feed(pcm, pcm.length);
        return builder.build();
    }

    private static class Builder {
        private final int channels;
        private final int sampleRate;
        private final int framesPerBin;
        private final float lpAlpha;
        private final float hpAlpha;

        // Cascaded 2-pole low-pass (~145 Hz) isolates kick drum thump & rejects vocals/snares/hi-hats
        private float lp1 = 0f;
        private float lp2 = 0f;
        private float hpState = 0f;
        private float prevMono = 0f;

        private double lowSqSum = 0.0;
        private double highSqSum = 0.0;
        private int binFrameCount = 0;
        private long totalFrames = 0;

        private float[] rawLow = new float[2048];
        private float[] rawHigh = new float[2048];
        private int binCount = 0;

        Builder(int channels, int sampleRate) {
            this.channels = channels;
            this.sampleRate = sampleRate;
            this.framesPerBin = Math.max(1, sampleRate / ENV_FPS);
            this.lpAlpha = (float) (1.0 - Math.exp(-2.0 * Math.PI * 145.0 / sampleRate));
            this.hpAlpha = (float) (1.0 / (1.0 + 2.0 * Math.PI * 2400.0 / sampleRate));
        }

        void feed(byte[] buf, int length) {
            int frameBytes = channels * 2;
            for (int i = 0; i + frameBytes <= length; i += frameBytes) {
                float mono = 0f;
                for (int c = 0; c < channels; c++) {
                    int off = i + c * 2;
                    short sample = (short) ((buf[off] & 0xFF) | (buf[off + 1] << 8));
                    mono += sample / 32768f;
                }
                mono /= channels;

                lp1 += lpAlpha * (mono - lp1);
                lp2 += lpAlpha * (lp1 - lp2);
                hpState = hpAlpha * (hpState + mono - prevMono);
                prevMono = mono;

                lowSqSum += lp2 * lp2;
                highSqSum += hpState * hpState;
                binFrameCount++;
                totalFrames++;

                if (binFrameCount >= framesPerBin) {
                    pushBin();
                }
            }
        }

        private void pushBin() {
            if (binCount >= rawLow.length) {
                rawLow = Arrays.copyOf(rawLow, rawLow.length * 2);
                rawHigh = Arrays.copyOf(rawHigh, rawHigh.length * 2);
            }
            rawLow[binCount] = (float) Math.sqrt(lowSqSum / binFrameCount);
            rawHigh[binCount] = (float) Math.sqrt(highSqSum / binFrameCount);
            binCount++;
            lowSqSum = 0.0;
            highSqSum = 0.0;
            binFrameCount = 0;
        }

        AudioBeatAnalyzer build() {
            if (binFrameCount > 0) pushBin();
            if (binCount == 0) return null;

            // 1. Build pure kick-drum onset curve (sharp sub-bass attacks only)
            float[] onset = new float[binCount];
            float[] high = new float[binCount];
            int halfWin = 24; // ~0.8s local average

            for (int i = 0; i < binCount; i++) {
                float lowSum = 0f;
                for (int w = -halfWin; w <= halfWin; w++) {
                    lowSum += rawLow[wrap(i + w)];
                }
                float localLowAvg = lowSum / (halfWin * 2 + 1);
                float prevMin = Math.min(rawLow[wrap(i - 1)], rawLow[wrap(i - 2)]);
                float flux = Math.max(0f, rawLow[i] - prevMin);
                float excess = Math.max(0f, rawLow[i] - localLowAvg * 1.06f);
                onset[i] = flux * 1.7f + excess * 0.75f;
                high[i] = rawHigh[i];
            }

            normalizeByPercentile(onset, 0.98f);
            normalizeByPercentile(high, 0.96f);

            // Noise floor so silent intros/breakdowns don't trigger phantom kicks
            float[] sortedLow = Arrays.copyOf(rawLow, binCount);
            Arrays.sort(sortedLow);
            float lowNoiseFloor = sortedLow[Math.min(binCount - 1, (int) (binCount * 0.98f))] * 0.18f;

            // 2. Estimate local kick tempo every ~3s via autocorrelation (handles tempo changes!)
            int blockSize = 180;
            int numBlocks = Math.max(1, (binCount + blockSize - 1) / blockSize);
            int[] blockLag = new int[numBlocks];
            for (int b = 0; b < numBlocks; b++) {
                int center = Math.min(binCount - 1, b * blockSize + blockSize / 2);
                blockLag[b] = detectLocalBeatLag(onset, center);
            }

            // 3. Peak-pick discrete kick hits with a smart tempo-locked cooldown
            float[] kickHits = new float[binCount];
            int lastKick = -10000;
            int firstKick = -1;

            for (int i = 0; i < binCount; i++) {
                if (rawLow[i] < lowNoiseFloor) continue;
                float val = onset[i];
                // Must be a local peak across neighboring bins
                if (val <= onset[wrap(i - 1)] || val < onset[wrap(i + 1)] || val < onset[wrap(i + 2)]) {
                    continue;
                }

                // Local adaptive onset threshold so soft background rumble gets ignored
                float onSum = 0f;
                for (int w = -24; w <= 24; w++) {
                    onSum += onset[wrap(i + w)];
                }
                float localOnAvg = onSum / 49f;
                if (val < Math.max(0.24f, localOnAvg * 1.65f)) continue;

                // Enforce refractory period = 72% of detected local kick interval
                int lag = blockLag[Math.min(numBlocks - 1, i / blockSize)];
                int minGap = Math.max(15, (int) (lag * 0.72f));
                if (i - lastKick < minGap) continue;

                kickHits[i] = 0.72f + 0.28f * val;
                lastKick = i;
                if (firstKick == -1) firstKick = i;
            }

            // Prevent a double-flash right across the song loop seam
            if (firstKick != -1 && lastKick > firstKick) {
                int seamLag = blockLag[0];
                int seamGap = Math.max(15, (int) (seamLag * 0.72f));
                if ((binCount - lastKick + firstKick) < seamGap) {
                    kickHits[lastKick] = 0f;
                }
            }

            // 4. Render a clean Patapon-style surge + decay from each detected kick hit
            float[] beat = new float[binCount];
            int distSinceKick = 10000;
            float activePeak = 0f;
            int activeLag = blockLag[0];

            // Pre-roll from the end of the track so loop wrap decays smoothly
            if (lastKick != -1) {
                for (int i = binCount - 1; i >= 0; i--) {
                    if (kickHits[i] > 0f) {
                        distSinceKick = binCount - i;
                        activePeak = kickHits[i];
                        activeLag = blockLag[Math.min(numBlocks - 1, i / blockSize)];
                        break;
                    }
                }
            }

            for (int i = 0; i < binCount; i++) {
                if (kickHits[i] > 0f) {
                    distSinceKick = 0;
                    activePeak = kickHits[i];
                    activeLag = blockLag[Math.min(numBlocks - 1, i / blockSize)];
                }
                float decayBins = Math.max(10f, activeLag * 0.58f);
                if (distSinceKick < decayBins) {
                    float t = distSinceKick / decayBins;
                    beat[i] = activePeak * (float) Math.pow(1f - t, 2.3);
                } else {
                    beat[i] = 0f;
                }
                distSinceKick++;
            }

            float durationSec = (float) totalFrames / sampleRate;
            return new AudioBeatAnalyzer(beat, high, durationSec);
        }

        private int detectLocalBeatLag(float[] onset, int center) {
            int start = Math.max(0, center - 300);
            int end = Math.min(binCount, center + 300);
            int minLag = 21; // ~171 BPM
            int maxLag = 48; // ~75 BPM
            int bestLag = 30; // Default 120 BPM
            double bestScore = -1.0;

            for (int lag = minLag; lag <= maxLag; lag++) {
                double sum = 0.0;
                int count = 0;
                for (int i = start; i + lag < end; i++) {
                    sum += onset[i] * onset[i + lag];
                    count++;
                }
                if (count < 20) continue;
                // Mild preference for natural 100-145 BPM range to avoid half/double-time lock
                double bpm = (ENV_FPS * 60.0) / lag;
                double weight = 0.85 + 0.15 * Math.exp(-Math.pow((bpm - 122.0) / 36.0, 2));
                double score = (sum / count) * weight;
                if (score > bestScore) {
                    bestScore = score;
                    bestLag = lag;
                }
            }
            return bestLag;
        }

        private int wrap(int idx) {
            int m = idx % binCount;
            return (m < 0) ? (m + binCount) : m;
        }

        private void normalizeByPercentile(float[] arr, float percentile) {
            float[] sorted = arr.clone();
            Arrays.sort(sorted);
            int pIdx = Math.min(sorted.length - 1, Math.max(0, (int) (sorted.length * percentile)));
            float scale = sorted[pIdx];
            if (scale < 0.0001f) scale = sorted[sorted.length - 1];
            if (scale < 0.0001f) return;
            for (int i = 0; i < arr.length; i++) {
                arr[i] = Math.min(1f, arr[i] / scale);
            }
        }
    }
}