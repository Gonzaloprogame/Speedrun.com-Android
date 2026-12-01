"""Composites the 3D pixel frames with crisp UI overlays, chiptune music, SFX and narration.

Inputs: timeline.json, frames3d/f_XXXXX.png (216x384), vo_<scene>.wav, app screenshots.
Output: tiktok.mp4 (1080x1920, 30 fps) + tiktok.srt
"""
import json, math, os, subprocess, sys, wave
import numpy as np
from PIL import Image, ImageDraw, ImageFilter, ImageFont

HERE = os.path.dirname(os.path.abspath(__file__))
REPO = os.environ.get("REPO") or str(__import__("pathlib").Path(__file__).resolve().parents[3])
GFX = f"{REPO}/docs/play-store/graphics"
STORE = f"{REPO}/app/build/outputs/store"
FONT_SG = f"{REPO}/core/designsystem/src/main/res/font/space_grotesk.ttf"
FONT_MONO = f"{REPO}/core/designsystem/src/main/res/font/jetbrains_mono.ttf"
W, H, FPS, SR = 1080, 1920, 30, 44100
TL = json.load(open(os.path.join(HERE, "timeline.json")))
SC = {s["id"]: s for s in TL["scenes"]}
TOTAL = TL["total"]
VIOLET, TEAL, PINK, AMBER, GREEN, RED = (124, 92, 255), (47, 230, 192), (255, 95, 162), (255, 193, 69), (34, 197, 94), (255, 77, 109)


def font(path, size, weight):
    f = ImageFont.truetype(path, size)
    try:
        f.set_variation_by_axes([weight])
    except Exception:
        pass
    return f


def clamp(v, a=0.0, b=1.0):
    return min(b, max(a, v))


def ease_out(t):
    return 1 - (1 - clamp(t)) ** 3


def ease_back(t):
    t = clamp(t); c1 = 1.9; c3 = c1 + 1
    return 1 + c3 * (t - 1) ** 3 + c1 * (t - 1) ** 2


def with_alpha(img, a):
    if a >= 0.999:
        return img
    out = img.copy()
    out.putalpha(img.getchannel("A").point(lambda v: int(v * clamp(a))))
    return out


def paste(frame, layer, cx, cy, a=1.0, scale=1.0, anchor="center"):
    if a <= 0.01 or scale <= 0.01:
        return
    if abs(scale - 1) > 0.01:
        layer = layer.resize((max(1, int(layer.width * scale)), max(1, int(layer.height * scale))), Image.BILINEAR)
    x = cx - layer.width / 2 if anchor == "center" else cx
    y = cy - layer.height / 2
    frame.alpha_composite(with_alpha(layer, a), (int(x), int(y)))


# ------------------------------------------------------------------ text styles
def pixel_text(text, size_px, color, outline=(10, 8, 24), scale=5, weight=700):
    """Blocky pixel-art text: rendered small without antialiasing, upscaled nearest."""
    f = font(FONT_SG, max(6, size_px // scale), weight)
    d0 = ImageDraw.Draw(Image.new("L", (1, 1)))
    bb = d0.textbbox((0, 0), text, font=f)
    w, h = bb[2] - bb[0] + 4, bb[3] - bb[1] + 4
    small = Image.new("RGBA", (w, h), (0, 0, 0, 0))
    d = ImageDraw.Draw(small); d.fontmode = "1"
    for dx, dy in ((-1, 0), (1, 0), (0, -1), (0, 1), (1, 1), (-1, 1), (1, -1), (-1, -1)):
        d.text((2 - bb[0] + dx, 2 - bb[1] + dy), text, font=f, fill=outline + (255,))
    d.text((2 - bb[0], 2 - bb[1] + 1), text, font=f, fill=tuple(int(c * 0.55) for c in color) + (255,))  # drop shade
    d.text((2 - bb[0], 2 - bb[1]), text, font=f, fill=color + (255,))
    return small.resize((w * scale, h * scale), Image.NEAREST)


F_CAP = font(FONT_SG, 64, 700)
F_MONO = font(FONT_MONO, 44, 800)
F_URL = font(FONT_MONO, 30, 700)
F_SMALL = font(FONT_SG, 26, 500)


def caption_frame(words, active, max_w=940):
    """TikTok caption: white bold, black stroke, current word in yellow. Returns RGBA."""
    d0 = ImageDraw.Draw(Image.new("RGBA", (1, 1)))
    space = d0.textlength(" ", font=F_CAP)
    lines, cur, cw = [], [], 0
    for i, w in enumerate(words):
        ww = d0.textlength(w, font=F_CAP)
        if cur and cw + space + ww > max_w:
            lines.append((cur, cw)); cur, cw = [], 0
        cur.append((i, w, ww)); cw += (space if len(cur) > 1 else 0) + ww
    lines.append((cur, cw))
    lh = 80
    img = Image.new("RGBA", (max_w + 40, lh * len(lines) + 30), (0, 0, 0, 0))
    d = ImageDraw.Draw(img)
    for li, (ws, lw) in enumerate(lines):
        x = (img.width - lw) / 2
        for i, w, ww in ws:
            col = (255, 214, 63, 255) if i == active else (255, 255, 255, 255)
            d.text((x, 10 + li * lh), w, font=F_CAP, fill=col, stroke_width=7, stroke_fill=(0, 0, 0, 255))
            x += ww + space
    return img


# ------------------------------------------------------------------ phone mockup
def rounded_mask(size, r):
    m = Image.new("L", size, 0)
    ImageDraw.Draw(m).rounded_rectangle([0, 0, size[0] - 1, size[1] - 1], radius=r, fill=255)
    return m


def phone(screen_path, screen_h=880):
    scr = Image.open(screen_path).convert("RGB")
    sw = round(scr.width * screen_h / scr.height)
    scr = scr.resize((sw, screen_h), Image.LANCZOS)
    bez, pad = 14, 60
    pw, ph = sw + 2 * bez, screen_h + 2 * bez
    out = Image.new("RGBA", (pw + 2 * pad, ph + 2 * pad), (0, 0, 0, 0))
    sh = Image.new("RGBA", out.size, (0, 0, 0, 0))
    ImageDraw.Draw(sh).rounded_rectangle([pad + 10, pad + 26, pad + pw - 10, pad + ph + 10], radius=60, fill=(0, 0, 0, 190))
    out = Image.alpha_composite(out, sh.filter(ImageFilter.GaussianBlur(24)))
    body = Image.new("RGBA", (pw, ph), (0, 0, 0, 0))
    ImageDraw.Draw(body).rounded_rectangle([0, 0, pw - 1, ph - 1], radius=58, fill=(6, 7, 11, 255), outline=(255, 255, 255, 90), width=4)
    body.paste(scr, (bez, bez), rounded_mask((sw, screen_h), 44))
    out.paste(body, (pad, pad), body)
    return out


PHONE_SRC = {
    "podium": [f"{GFX}/phone-es-3-leaderboard.png"],
    "timer": [f"{STORE}/video_timer_es/timer_seq_{k}.png" for k in range(7)],
    "stats": [f"{GFX}/phone-es-6-split_stats.png"],
    "race": [f"{GFX}/phone-es-7-multitimer_race.png"],
    "mod": [f"{GFX}/phone-es-8-moderation_queue.png"],
}
PHONES = {k: [phone(p).rotate(-3, resample=Image.BICUBIC, expand=True) for p in v] for k, v in PHONE_SRC.items()}


def timer_phone_index(lt):
    ev = SC["timer"]["events"]
    if lt < 0.2:
        return 0
    k = 1 + sum(lt >= p for p in ev["passes"])
    return 6 if lt >= ev["finish"] else k


# ------------------------------------------------------------------ static overlays
TITLE_1 = pixel_text("SPEEDRUN", 150, (255, 255, 255))
TITLE_2 = pixel_text("MOBILE", 150, TEAL)
GOLD_POP = pixel_text("¡ORO!", 200, AMBER)
DNF_POP = pixel_text("DNF", 170, RED)
PB_POP = pixel_text("¡PB!", 170, AMBER)
OK_POP = pixel_text("¡VERIFICADA!", 76, GREEN)
DELTA_POPS = {d: pixel_text(d, 120, GREEN) for d in SC["timer"]["events"]["deltas"]}
FREE = pixel_text("GRATIS · SIN ANUNCIOS", 62, AMBER)
GH = pixel_text("BÚSCALA EN GITHUB", 62, (255, 255, 255))


def url_box():
    t = "github.com/Gonzaloprogame/Speedrun.com-Android"
    d0 = ImageDraw.Draw(Image.new("RGBA", (1, 1)))
    tw = d0.textlength(t, font=F_URL)
    img = Image.new("RGBA", (int(tw) + 56, 76), (0, 0, 0, 0))
    d = ImageDraw.Draw(img)
    d.rounded_rectangle([0, 0, img.width - 1, 75], radius=20, fill=(10, 8, 24, 220), outline=TEAL + (255,), width=3)
    d.text((28, 18), t, font=F_URL, fill=TEAL + (255,))
    return img


URL = url_box()
DISC = Image.new("RGBA", (1000, 70), (0, 0, 0, 0))
_d = ImageDraw.Draw(DISC)
for i, line in enumerate(["App independiente, no afiliada a speedrun.com. Datos de speedrun.com", "bajo CC BY-NC 4.0. Personajes y capturas con datos de demostración."]):
    tw = _d.textlength(line, font=F_SMALL)
    _d.text(((1000 - tw) / 2, i * 34), line, font=F_SMALL, fill=(235, 235, 245, 230), stroke_width=3, stroke_fill=(0, 0, 0, 200))


def hud(t, final=False):
    """Speedrun-style HUD: running time of the video + one segment per scene."""
    ms = int(t * 100)
    txt = f"{ms // 6000}:{ms // 100 % 60:02}.{ms % 100:02}"
    img = Image.new("RGBA", (440, 120), (0, 0, 0, 0))
    d = ImageDraw.Draw(img)
    d.rounded_rectangle([0, 0, 439, 119], radius=30, fill=(10, 8, 24, 200), outline=(255, 255, 255, 60), width=2)
    col = AMBER if final else (255, 255, 255)
    tw = d.textlength(txt, font=F_MONO)
    d.text(((440 - tw) / 2, 12), txt, font=F_MONO, fill=col + (255,))
    n = len(TL["scenes"]); sw = (440 - 60 - (n - 1) * 6) / n
    for i, s in enumerate(TL["scenes"]):
        x = 30 + i * (sw + 6)
        done = t >= s["start"] + s["dur"] - 0.05 or final
        cur = s["start"] <= t < s["start"] + s["dur"]
        c = (AMBER if s["id"] in ("gold",) else TEAL) if done else (VIOLET if cur else (70, 70, 100))
        d.rounded_rectangle([x, 88, x + sw, 100], radius=5, fill=c + (255,))
    return img


# ------------------------------------------------------------------ word timings for captions
def word_times(s):
    words = s["caption"].split()
    weights = np.array([len(w) + 2 for w in words], float)
    ends = np.cumsum(weights) / weights.sum() * s["vo"]
    return words, ends


CAPS = {s["id"]: word_times(s) for s in TL["scenes"]}


# ------------------------------------------------------------------ audio
def note(m):
    return 440.0 * 2 ** ((m - 69) / 12)


def sq(f, t, duty=0.5):
    return np.where((t * f) % 1.0 < duty, 1.0, -1.0)


def tri(f, t):
    return 2 * np.abs(2 * ((t * f) % 1.0) - 1) - 1


def synth():
    n = int(TOTAL * SR) + SR
    t = np.arange(n) / SR
    out = np.zeros((n, 2), np.float32)
    bpm = 140; beat = 60 / bpm; step = beat / 2
    prog = [[57, 60, 64], [53, 57, 60], [48, 52, 55], [55, 59, 62]]  # Am F C G
    melody = [76, 0, 72, 74, 76, 79, 76, 74, 72, 0, 69, 72, 74, 0, 72, 69,
              76, 0, 72, 74, 76, 79, 81, 79, 76, 0, 74, 72, 74, 76, 74, 0]
    nsteps = int(TOTAL / step) + 1
    rngn = np.random.default_rng(3)
    for k in range(nsteps):
        s0 = k * step; i0 = int(s0 * SR); i1 = min(n, int((s0 + step) * SR))
        if i0 >= n:
            break
        tt = t[i0:i1] - s0; bar = k // 8
        ch = prog[(bar // 2) % 4]
        intro = s0 < 1.8  # sparse start
        # bass (triangle) on 8ths
        bn = ch[0] - 24 + (12 if k % 2 else 0)
        out[i0:i1] += (tri(note(bn), tt) * np.exp(-tt * 3) * 0.10)[:, None]
        # arpeggio (25% square)
        an = ch[k % 3] + 12
        a = sq(note(an), tt, 0.25) * np.exp(-tt * 9) * 0.035
        out[i0:i1, 0] += a; out[i0:i1, 1] += a * 0.6
        # lead melody (50% square) after the intro
        m = melody[k % len(melody)]
        if m and not intro:
            l = sq(note(m), tt, 0.5) * np.minimum(1, (step - tt) / 0.02) * 0.032
            out[i0:i1, 0] += l * 0.7; out[i0:i1, 1] += l
        # drums
        if k % 4 == 0:  # kick
            j1 = min(n, i0 + int(0.18 * SR)); te = t[i0:j1] - s0
            out[i0:j1] += (np.sin(2 * np.pi * (55 * te + 90 * (1 - np.exp(-te * 35)) / 35)) * np.exp(-te * 16) * 0.22)[:, None]
        if k % 8 == 4 and not intro:  # snare
            j1 = min(n, i0 + int(0.16 * SR)); te = t[i0:j1] - s0
            out[i0:j1] += (rngn.standard_normal(j1 - i0) * np.exp(-te * 22) * 0.08)[:, None]
        if k % 2 == 1:  # hat
            j1 = min(n, i0 + int(0.04 * SR)); te = t[i0:j1] - s0
            hn = np.diff(np.concatenate([[0], rngn.standard_normal(j1 - i0)])) * np.exp(-te * 80) * 0.02
            out[i0:j1] += hn[:, None]
    # final chord sting
    return out, n


def sfx_add(buf, at, sig, gain=1.0):
    i = int(at * SR)
    if i >= len(buf):
        return
    j = min(len(buf), i + len(sig))
    buf[i:j] += (sig[: j - i] * gain)[:, None]


def s_blip(f0=880, f1=1320, d=0.12):
    tt = np.arange(int(d * SR)) / SR
    f = np.where(tt < d / 2, f0, f1)
    return sq(1, np.cumsum(f) / SR, 0.5) * np.exp(-tt * 10) * 0.12


def s_coin():
    return np.concatenate([s_blip(988, 988, 0.07), s_blip(1319, 1319, 0.25)])


def s_whoosh(d=0.35):
    n = int(d * SR); tt = np.arange(n) / SR
    noise = np.random.default_rng(int(d * 1000)).standard_normal(n)
    env = np.sin(np.pi * tt / d) ** 2
    lp = np.convolve(noise, np.ones(12) / 12, mode="same")
    return lp * env * 0.18


def s_thud():
    tt = np.arange(int(0.25 * SR)) / SR
    return np.sin(2 * np.pi * (70 * tt + 60 * (1 - np.exp(-tt * 25)) / 25)) * np.exp(-tt * 14) * 0.35


def s_trip():
    tt = np.arange(int(0.6 * SR)) / SR
    f = 700 * np.exp(-tt * 3.2)
    return sq(1, np.cumsum(f) / SR, 0.5) * np.exp(-tt * 2) * 0.08


def s_stamp():
    tt = np.arange(int(0.2 * SR)) / SR
    return (np.random.default_rng(9).standard_normal(len(tt)) * 0.5 + np.sin(2 * np.pi * 90 * tt)) * np.exp(-tt * 25) * 0.25


def s_fanfare():
    seq = [(72, 0.12), (76, 0.12), (79, 0.12), (84, 0.5)]
    parts = []
    for m, d in seq:
        tt = np.arange(int(d * SR)) / SR
        parts.append(sq(note(m), tt, 0.5) * np.exp(-tt * 3) * 0.09)
    return np.concatenate(parts)


def load_vo(path):
    tmp = path.replace(".wav", "_44k.wav")
    subprocess.run(["ffmpeg", "-y", "-loglevel", "error", "-i", path, "-ar", str(SR), "-ac", "1", tmp], check=True)
    with wave.open(tmp) as w:
        a = np.frombuffer(w.readframes(w.getnframes()), np.int16).astype(np.float32) / 32768
    return a / max(1e-6, np.abs(a).max()) * 0.92


def build_audio():
    music, n = synth()
    sfx = np.zeros((n, 1), np.float32)
    voice = np.zeros(n, np.float32)
    for s in TL["scenes"]:
        st = s["start"]; ev = s["events"]
        if st > 0:
            sfx_add(sfx, st - 0.18, s_whoosh())
        a = load_vo(os.path.join(HERE, f"vo_{s['id']}.wav"))
        i = int((st + s["lead"]) * SR); voice[i:i + len(a)] += a[: n - i]
        if s["id"] == "podium":
            for x in ev["landings"]:
                sfx_add(sfx, st + x, s_thud())
            sfx_add(sfx, st + ev["confetti"], s_fanfare(), 0.9)
        if s["id"] == "timer":
            for x in ev["passes"]:
                sfx_add(sfx, st + x, s_blip())
            sfx_add(sfx, st + ev["finish"], s_fanfare(), 0.9)
        if s["id"] == "gold":
            sfx_add(sfx, st + ev["burst"], s_coin(), 1.2)
        if s["id"] == "race":
            sfx_add(sfx, st + ev["trip"], s_trip())
        if s["id"] == "mod":
            for x in ev["stamps"]:
                sfx_add(sfx, st + x, s_stamp())
                sfx_add(sfx, st + x + 0.05, s_blip(1175, 1568, 0.1), 0.7)
        if s["id"] == "title":
            sfx_add(sfx, st + 0.15, s_coin(), 0.8)
        if s["id"] == "outro":
            sfx_add(sfx, st + 0.2, s_fanfare(), 1.0)
    act = np.convolve(np.abs(voice) > 0.02, np.ones(int(0.2 * SR)) / (0.2 * SR), mode="same")
    duck = 1.0 - 0.45 * np.clip(act * 3, 0, 1)
    end = int(TOTAL * SR)
    fade = np.ones(n); fade[end - int(1.5 * SR): end] = np.linspace(1, 0, int(1.5 * SR)); fade[end:] = 0
    mix = music * (duck * fade)[:, None] + sfx * fade[:, None] + voice[:, None] * 1.0
    mix = mix[:end]
    mix = mix / max(1.0, np.abs(mix).max() / 0.95)
    with wave.open(os.path.join(HERE, "tiktok_audio.wav"), "wb") as w:
        w.setnchannels(2); w.setsampwidth(2); w.setframerate(SR)
        w.writeframes((mix * 32767).astype(np.int16).tobytes())


def write_srt():
    def ts(x):
        ms = int(round(x * 1000))
        return f"{ms // 3600000:02}:{ms // 60000 % 60:02}:{ms // 1000 % 60:02},{ms % 1000:03}"
    with open(os.path.join(HERE, "tiktok.srt"), "w", encoding="utf-8") as f:
        for i, s in enumerate(TL["scenes"], 1):
            a = s["start"] + s["lead"]
            f.write(f"{i}\n{ts(a)} --> {ts(a + s['vo'] + 0.3)}\n{s['caption']}\n\n")


# ------------------------------------------------------------------ frame composition
def scene_at(t):
    for s in reversed(TL["scenes"]):
        if t >= s["start"]:
            return s
    return TL["scenes"][0]


def base_frame(k, lt):
    small = Image.open(os.path.join(HERE, "frames3d", f"f_{k:05d}.png")).convert("RGB")
    z = 1 + 0.12 * (1 - ease_out(lt / 0.35))  # punch-in at every cut
    if z > 1.001:
        w, h = small.size; cw, ch = int(w / z), int(h / z)
        small = small.crop(((w - cw) // 2, (h - ch) // 2, (w - cw) // 2 + cw, (h - ch) // 2 + ch)).resize((w, h), Image.NEAREST)
    return small.resize((W, H), Image.NEAREST).convert("RGBA")


def frame(k):
    t = k / FPS
    s = scene_at(t); sid = s["id"]; lt = t - s["start"]; ev = s["events"]
    f = base_frame(k, lt)
    out_a = 1 - ease_out((lt - (s["dur"] - 0.2)) / 0.2)  # overlays leave before the cut
    has_phone = sid in PHONES
    # phone with real app screens
    if has_phone:
        p_in = ease_back((lt - 0.25) / 0.55)
        idx = timer_phone_index(lt) if sid == "timer" else 0
        ph = PHONES[sid][idx]
        y = 1380 + (1 - p_in) * 900 + math.sin(lt * 2.2) * 8
        paste(f, ph, W / 2 + 10, y, out_a)
    # scene-specific pops and titles
    if sid == "title":
        a1 = ease_back((lt - 0.35) / 0.5); a2 = ease_back((lt - 0.6) / 0.5)
        paste(f, TITLE_1, W / 2, 1180, out_a, scale=a1)
        paste(f, TITLE_2, W / 2, 1330, out_a, scale=a2)
    if sid == "timer":
        for x, d in zip(ev["passes"], ev["deltas"]):
            p = (lt - x) / 0.9
            if 0 <= p <= 1:
                paste(f, DELTA_POPS[d], W / 2 + 230, 520 - p * 120, (1 - p) ** 0.5, scale=ease_back(p / 0.3))
        p = (lt - ev["finish"]) / 1.0
        if p >= 0:
            paste(f, PB_POP, W / 2, 470, out_a * clamp(1.6 - p), scale=ease_back(p / 0.3))
    if sid == "gold":
        p = (lt - ev["burst"]) / 0.4
        if p >= 0:
            paste(f, GOLD_POP, W / 2, 360 + math.sin(lt * 6) * 10, out_a, scale=ease_back(p) * (1 + 0.04 * math.sin(lt * 12)))
    if sid == "race":
        p = (lt - ev["trip"] - 0.4) / 0.4
        if p >= 0:
            paste(f, DNF_POP, W / 2 - 200, 420, out_a * clamp(2.6 - p * 0.4), scale=ease_back(p))
    if sid == "mod":
        for i, x in enumerate(ev["stamps"]):
            p = (lt - x) / 0.35
            if p >= 0:
                paste(f, OK_POP, W / 2, 510, out_a * clamp(1.4 - (lt - x) / 1.0), scale=ease_back(p))
    if sid == "outro":
        band = Image.new("RGBA", (W, 700), (0, 0, 0, 0))
        bd = np.zeros((700, W, 4), np.uint8); bd[..., 3] = (np.linspace(0, 200, 700)[:, None]).astype(np.uint8)
        f.alpha_composite(Image.fromarray(bd, "RGBA"), (0, H - 700))
        a1 = ease_back((lt - 0.3) / 0.5); a2 = ease_back((lt - 0.55) / 0.5)
        paste(f, TITLE_1, W / 2, 1270, 1, scale=a1 * 0.85)
        paste(f, TITLE_2, W / 2, 1400, 1, scale=a2 * 0.85)
        paste(f, FREE, W / 2, 1530, ease_out((lt - 0.9) / 0.4))
        paste(f, GH, W / 2, 1640, ease_out((lt - 1.1) / 0.4))
        paste(f, URL, W / 2, 1745, ease_out((lt - 1.3) / 0.4))
        paste(f, DISC, W / 2, 1855, ease_out((lt - 1.5) / 0.4))
    # captions (word highlight)
    words, ends = CAPS[sid]
    vt = lt - s["lead"]
    if -0.1 <= vt <= s["vo"] + 0.35:
        active = int(np.searchsorted(ends, max(0, vt)))
        cap = caption_frame(words, min(active, len(words) - 1) if vt <= s["vo"] else -1)
        cy = 700 if has_phone else (1620 if sid == "title" else 560 if sid == "outro" else 1330)
        pop = ease_back((vt + 0.1) / 0.25)
        paste(f, cap, W / 2, cy, out_a, scale=0.85 + 0.15 * pop)
    # HUD
    final = sid == "outro" and lt > 0.2
    paste(f, hud(min(t, s["start"] + 0.2) if final else t, final), W / 2, 250)
    # white flash at cuts
    if lt < 0.12 and s["start"] > 0:
        fl = Image.new("RGBA", (W, H), (255, 255, 255, int(150 * (1 - lt / 0.12))))
        f.alpha_composite(fl)
    return f.convert("RGB")


if __name__ == "__main__":
    if len(sys.argv) > 1 and sys.argv[1] == "preview":
        ts = [float(x) for x in sys.argv[2].split(",")]
        for i, t in enumerate(ts):
            frame(int(t * FPS)).save(os.path.join(HERE, f"tk_prev_{i:02}.png"))
        sys.exit()
    build_audio(); write_srt()
    nframes = len([x for x in os.listdir(os.path.join(HERE, "frames3d")) if x.endswith(".png")])
    ff = subprocess.Popen(["ffmpeg", "-y", "-loglevel", "error", "-f", "rawvideo", "-pix_fmt", "rgb24", "-s", f"{W}x{H}", "-r", str(FPS), "-i", "-",
                           "-i", os.path.join(HERE, "tiktok_audio.wav"), "-c:v", "libx264", "-preset", "medium", "-crf", "19", "-pix_fmt", "yuv420p",
                           "-c:a", "aac", "-b:a", "192k", "-shortest", "-movflags", "+faststart", os.path.join(HERE, "tiktok.mp4")], stdin=subprocess.PIPE)
    for k in range(nframes):
        ff.stdin.write(frame(k).tobytes())
        if k % 150 == 0:
            print(f"frame {k}/{nframes}", flush=True)
    ff.stdin.close(); ff.wait()
    print("tiktok.mp4 done")
