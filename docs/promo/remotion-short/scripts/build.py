"""Builds src/data/timeline.json, public/captions.json, public/audio/{music,blip,gold}.wav.

Scene lengths come from the real voice-over durations. Captions use Remotion's Caption type:
word timestamps from whisper.cpp, aligned to the intended caption text (so brand names are
spelled right even when Whisper heard them phonetically).
"""
import difflib, json, os, re, unicodedata, wave
import numpy as np

HERE = os.path.dirname(os.path.abspath(__file__)); ROOT = os.path.dirname(HERE)
FPS, SR = 30, 44100
script = json.load(open(os.path.join(HERE, "script.json"), encoding="utf-8"))
# (min seconds, lead-in before the voice) per scene. The hook speaks on frame 1.
SCENES = {"hook": (3.0, 0.03), "wr": (4.0, 0.15), "deltas": (5.2, 0.15), "card": (3.6, 0.15),
          "more": (6.6, 0.15), "free": (3.2, 0.15), "cta": (4.2, 0.15), "loop": (2.6, 0.15)}

def vo_len(i):
    with wave.open(os.path.join(ROOT, "public/vo", f"{i}.wav")) as w:
        return w.getnframes() / w.getframerate()

def norm(w):
    w = unicodedata.normalize("NFD", w.lower())
    return re.sub(r"[^a-z0-9]", "", "".join(c for c in w if unicodedata.category(c) != "Mn"))

def whisper_words(i):
    toks = json.load(open(os.path.join(HERE, "whisper", f"{i}.json"), encoding="utf-8"))
    words = []
    for t in toks:
        txt = t["text"]
        if not txt.strip():
            continue
        if txt.startswith(" ") or not words:
            words.append([txt.strip(), t["startMs"], t["endMs"]])
        else:
            words[-1][0] += txt; words[-1][2] = t["endMs"]
    return words

def align(caption, ww, vo_ms):
    target = caption.split()
    a = [norm(w) for w in target]; b = [norm(w[0]) for w in ww]
    times = [None] * len(target)
    for blk in difflib.SequenceMatcher(None, a, b, autojunk=False).get_matching_blocks():
        for k in range(blk.size):
            times[blk.a + k] = (ww[blk.b + k][1], ww[blk.b + k][2])
    # Unmatched words: spread between the surrounding known times (end of clip as last bound).
    known = [(i, t) for i, t in enumerate(times) if t]
    for i in range(len(target)):
        if times[i]:
            continue
        prev = max([k for k in known if k[0] < i], default=(-1, (0, 0)), key=lambda k: k[0])
        nxt = min([k for k in known if k[0] > i], default=(len(target), (vo_ms, vo_ms)), key=lambda k: k[0])
        span = nxt[0] - prev[0]; s0 = prev[1][1]; s1 = nxt[1][0]
        step = (s1 - s0) / span
        times[i] = (s0 + step * (i - prev[0] - 1) + 1, s0 + step * (i - prev[0]))
    return list(zip(target, times))

timeline, captions, t = [], [], 0.0
for line in script["lines"]:
    sid = line["id"]; mn, lead = SCENES[sid]; vo = vo_len(sid)
    dur = max(mn, lead + vo + 0.45)
    frames = round(dur * FPS)
    start_f = round(t * FPS)
    timeline.append({"id": sid, "from": start_f, "durationInFrames": frames, "voFrom": round(lead * FPS),
                     "voDurationInFrames": round(vo * FPS) + 1, "headline": line["headline"], "caption": line["caption"]})
    base = start_f / FPS * 1000 + lead * 1000
    words = align(line["caption"], whisper_words(sid), vo * 1000)
    # Frame (relative to the scene) where each word starts, to sync effects with the voice.
    timeline[-1]["wordFrames"] = {norm(w): round((lead * 1000 + s) / 1000 * FPS) for w, (s, e) in reversed(words)}
    for k, (w, (s, e)) in enumerate(words):
        captions.append({"text": (" " if k else "") + w, "startMs": round(base + s), "endMs": round(base + max(e, s + 60)),
                         "timestampMs": round(base + (s + e) / 2), "confidence": None,
                         **({"pageBreakAfter": True} if k == len(words) - 1 else {})})
    t = (start_f + frames) / FPS
total_frames = round(t * FPS)
json.dump({"fps": FPS, "width": 1080, "height": 1920, "durationInFrames": total_frames, "scenes": timeline},
          open(os.path.join(ROOT, "src/data/timeline.json"), "w", encoding="utf-8"), ensure_ascii=False, indent=1)
json.dump(captions, open(os.path.join(ROOT, "public/captions.json"), "w", encoding="utf-8"), ensure_ascii=False, indent=1)

# ---- original audio: chiptune bed + two SFX (no third-party audio)
def note(m): return 440.0 * 2 ** ((m - 69) / 12)
def sq(f, tt, duty=0.5): return np.where((tt * f) % 1.0 < duty, 1.0, -1.0)
def tri(f, tt): return 2 * np.abs(2 * ((tt * f) % 1.0) - 1) - 1
def save(name, x, ch=2):
    x = x / max(1.0, np.abs(x).max() / 0.95)
    if ch == 2 and x.ndim == 1: x = np.stack([x, x], 1)
    with wave.open(os.path.join(ROOT, "public/audio", name), "wb") as w:
        w.setnchannels(ch); w.setsampwidth(2); w.setframerate(SR); w.writeframes((x * 32767).astype(np.int16).tobytes())

n = int((t + 1) * SR); tt = np.arange(n) / SR; music = np.zeros((n, 2)); step = 60 / 150 / 2
prog = [[57, 60, 64], [53, 57, 60], [48, 52, 55], [55, 59, 62]]
mel = [76, 79, 81, 79, 76, 0, 74, 76, 72, 0, 74, 72, 69, 72, 74, 0]
rng = np.random.default_rng(5)
for k in range(int(t / step) + 2):
    s0 = k * step; i0, i1 = int(s0 * SR), min(n, int((s0 + step) * SR))
    if i0 >= n: break
    x = tt[i0:i1] - s0; ch = prog[(k // 16) % 4]
    music[i0:i1] += (tri(note(ch[0] - 24 + (12 if k % 2 else 0)), x) * np.exp(-x * 3) * 0.11)[:, None]
    a = sq(note(ch[k % 3] + 12), x, 0.25) * np.exp(-x * 9) * 0.035; music[i0:i1, 0] += a; music[i0:i1, 1] += a * 0.6
    m = mel[k % 16]
    if m and k >= 8:
        l = sq(note(m), x, 0.5) * np.minimum(1, (step - x) / 0.02) * 0.03; music[i0:i1, 0] += l * 0.7; music[i0:i1, 1] += l
    if k % 4 == 0:
        j1 = min(n, i0 + int(0.18 * SR)); xx = tt[i0:j1] - s0
        music[i0:j1] += (np.sin(2 * np.pi * (55 * xx + 90 * (1 - np.exp(-xx * 35)) / 35)) * np.exp(-xx * 16) * 0.24)[:, None]
    if k % 8 == 4 and k >= 8:
        j1 = min(n, i0 + int(0.15 * SR)); xx = tt[i0:j1] - s0
        music[i0:j1] += (rng.standard_normal(j1 - i0) * np.exp(-xx * 22) * 0.07)[:, None]
    if k % 2 == 1:
        j1 = min(n, i0 + int(0.04 * SR)); xx = tt[i0:j1] - s0
        music[i0:j1] += (np.diff(np.concatenate([[0], rng.standard_normal(j1 - i0)])) * np.exp(-xx * 80) * 0.02)[:, None]
save("music.wav", music)
x = np.arange(int(0.13 * SR)) / SR
save("blip.wav", sq(1, np.cumsum(np.where(x < 0.06, 988, 1480)) / SR) * np.exp(-x * 12) * 0.5)
parts = []
for m, d in ((84, 0.08), (88, 0.08), (91, 0.08), (96, 0.45)):
    x = np.arange(int(d * SR)) / SR; parts.append((sq(note(m), x, 0.5) * 0.6 + np.sin(2 * np.pi * note(m) * 2 * x) * 0.3) * np.exp(-x * 5))
save("gold.wav", np.concatenate(parts) * 0.5)
print("frames", total_frames, "seconds", round(total_frames / FPS, 2))
print([(s["id"], s["durationInFrames"]) for s in timeline])
