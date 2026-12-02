"""Speedrun Mobile promo video (run from a scratch directory; see docs/promo/README.md): 1920x1080 @ 30 fps, Spanish (Spain) narration.

Visuals are real app screens rendered by the Robolectric screenshot tests with fictional demo
data. Music is synthesized here (no third-party audio). Output: promo.mp4 + promo.srt.
"""
import math, subprocess, wave, os, sys
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import numpy as np
from PIL import Image, ImageDraw, ImageFilter, ImageFont
from script import SCENES

REPO = str(__import__("pathlib").Path(__file__).resolve().parents[2])
GFX = f"{REPO}/docs/play-store/graphics"
STORE = f"{REPO}/app/build/outputs/store"
FONT_SG = f"{REPO}/core/designsystem/src/main/res/font/space_grotesk.ttf"
FONT_MONO = f"{REPO}/core/designsystem/src/main/res/font/jetbrains_mono.ttf"
W, H, FPS = 1920, 1080, 30
SR = 44100
VIOLET, TEAL, PINK, AMBER = (124, 92, 255), (47, 230, 192), (255, 95, 162), (255, 193, 69)
LEAD, TAIL = 0.7, 0.9  # silence before/after each narration line (seconds)


def font(path, size, weight):
    f = ImageFont.truetype(path, size)
    try:
        f.set_variation_by_axes([weight])
    except Exception:
        pass
    return f


def ease_out(t):  # cubic
    t = min(max(t, 0.0), 1.0)
    return 1 - (1 - t) ** 3


def with_alpha(img, a):
    if a >= 0.999:
        return img
    out = img.copy()
    out.putalpha(img.getchannel("A").point(lambda v: int(v * max(a, 0.0))))
    return out


# ------------------------------------------------------------------ assets
def gradient_bg():
    y = np.linspace(0, 1, H)[:, None]
    x = np.linspace(0, 1, W)[None, :]
    t = np.clip(0.55 * x + 0.45 * y, 0, 1)[..., None]
    c0, c1, c2 = np.array([12, 14, 20]), np.array([26, 18, 64]), np.array([11, 42, 43])
    rgb = np.where(t < 0.5, c0 + (c1 - c0) * (t / 0.5), c1 + (c2 - c1) * ((t - 0.5) / 0.5))
    return Image.fromarray(rgb.astype(np.uint8), "RGB").convert("RGBA")


def glow(color, radius, alpha):
    size = radius * 2
    yy, xx = np.mgrid[0:size, 0:size]
    d = np.sqrt((xx - radius) ** 2 + (yy - radius) ** 2) / radius
    a = np.clip(1 - d, 0, 1) ** 2 * alpha
    arr = np.zeros((size, size, 4), np.uint8)
    arr[..., :3] = color
    arr[..., 3] = (a * 255).astype(np.uint8)
    return Image.fromarray(arr, "RGBA")


def rounded_mask(size, r):
    m = Image.new("L", size, 0)
    ImageDraw.Draw(m).rounded_rectangle([0, 0, size[0] - 1, size[1] - 1], radius=r, fill=255)
    return m


def phone(screen_path, screen_h=860):
    """Phone mockup (RGBA) with bezel, shadow and a soft brand glow."""
    scr = Image.open(screen_path).convert("RGB")
    sw = round(scr.width * screen_h / scr.height)
    scr = scr.resize((sw, screen_h), Image.LANCZOS)
    bez = 14
    pw, ph = sw + 2 * bez, screen_h + 2 * bez
    pad = 70
    out = Image.new("RGBA", (pw + 2 * pad, ph + 2 * pad), (0, 0, 0, 0))
    sh = Image.new("RGBA", out.size, (0, 0, 0, 0))
    ImageDraw.Draw(sh).rounded_rectangle([pad + 10, pad + 30, pad + pw - 10, pad + ph + 10], radius=60, fill=(0, 0, 0, 170))
    out = Image.alpha_composite(out, sh.filter(ImageFilter.GaussianBlur(28)))
    g = Image.new("RGBA", out.size, (0, 0, 0, 0))
    ImageDraw.Draw(g).rounded_rectangle([pad - 6, pad - 6, pad + pw + 6, pad + ph + 6], radius=64, fill=VIOLET + (90,))
    out = Image.alpha_composite(out, g.filter(ImageFilter.GaussianBlur(30)))
    body = Image.new("RGBA", (pw, ph), (0, 0, 0, 0))
    d = ImageDraw.Draw(body)
    d.rounded_rectangle([0, 0, pw - 1, ph - 1], radius=58, fill=(6, 7, 11, 255), outline=(58, 62, 80, 255), width=3)
    body.paste(scr, (bez, bez), rounded_mask((sw, screen_h), 44))
    out.paste(body, (pad, pad), body)
    return out


def text_layer(lines, max_w=None):
    """lines: list of (text, font, color, gap_after). Returns RGBA layer."""
    tmp = ImageDraw.Draw(Image.new("RGBA", (1, 1)))
    boxes = [tmp.textbbox((0, 0), t, font=f) for t, f, _, _ in lines]
    w = max_w or max(b[2] for b in boxes) + 10
    h = sum((b[3] + g) for b, (_, _, _, g) in zip(boxes, lines)) + 10
    img = Image.new("RGBA", (w, h), (0, 0, 0, 0))
    d = ImageDraw.Draw(img)
    y = 0
    for (t, f, c, g), b in zip(lines, boxes):
        d.text((0, y), t, font=f, fill=c)
        y += b[3] + g
    return img


def wrap(text, f, max_w):
    d = ImageDraw.Draw(Image.new("RGBA", (1, 1)))
    words, lines, cur = text.split(), [], ""
    for w_ in words:
        nxt = (cur + " " + w_).strip()
        if d.textlength(nxt, font=f) <= max_w:
            cur = nxt
        else:
            lines.append(cur)
            cur = w_
    if cur:
        lines.append(cur)
    return lines


F_TITLE = font(FONT_SG, 84, 700)
F_HEAD = font(FONT_SG, 72, 700)
F_SUB = font(FONT_SG, 36, 500)
F_PILL = font(FONT_SG, 22, 700)
F_CAP = font(FONT_SG, 34, 500)
F_SMALL = font(FONT_SG, 24, 500)
F_URL = font(FONT_MONO, 34, 700)

PILLS = {
    "onboarding": "PRIMEROS PASOS", "home": "DATOS DE SPEEDRUN.COM", "leaderboard": "DATOS DE SPEEDRUN.COM",
    "game": "DATOS DE SPEEDRUN.COM", "timer": "KIT DE PRÁCTICA", "stats": "KIT DE PRÁCTICA",
    "race": "KIT DE PRÁCTICA", "moderation": "MODERACIÓN", "themes": "DISEÑO",
}


def pill(text, color):
    tw = ImageDraw.Draw(Image.new("RGBA", (1, 1))).textlength(text, font=F_PILL)
    img = Image.new("RGBA", (int(tw) + 40, 46), (0, 0, 0, 0))
    d = ImageDraw.Draw(img)
    d.rounded_rectangle([0, 0, img.width - 1, 45], radius=23, fill=color + (46,), outline=color + (150,), width=2)
    d.text((20, 9), text, font=F_PILL, fill=color + (255,))
    return img


def headline(sid, head, sub):
    layer = text_layer([(head, F_HEAD, (255, 255, 255, 255), 18), (sub, F_SUB, (200, 200, 220, 230), 0)])
    if sid in PILLS:
        p = pill(PILLS[sid], TEAL if PILLS[sid] == "KIT DE PRÁCTICA" else VIOLET if "DATOS" in PILLS[sid] else PINK)
        out = Image.new("RGBA", (max(layer.width, p.width), layer.height + p.height + 26), (0, 0, 0, 0))
        out.paste(p, (0, 0), p)
        out.paste(layer, (0, p.height + 26), layer)
        return out
    return layer


def subtitle_layer(text, max_w=700, center=False):
    lines = wrap(text, F_CAP, max_w)
    d = ImageDraw.Draw(Image.new("RGBA", (1, 1)))
    lh = 46
    w = int(max(d.textlength(l, font=F_CAP) for l in lines)) + 56
    h = lh * len(lines) + 30
    img = Image.new("RGBA", (w, h), (0, 0, 0, 0))
    dd = ImageDraw.Draw(img)
    dd.rounded_rectangle([0, 0, w - 1, h - 1], radius=18, fill=(5, 6, 10, 175))
    for i, l in enumerate(lines):
        lw = dd.textlength(l, font=F_CAP)
        dd.text(((w - lw) / 2 if center else 28, 13 + i * lh), l, font=F_CAP, fill=(255, 255, 255, 245))
    return img


# ------------------------------------------------------------------ timeline
durations = []
for sid, *_ in SCENES:
    with wave.open(f"vo_{sid}.wav") as w:
        vo = w.getnframes() / w.getframerate()
    lead = 1.0 if sid == "intro" else LEAD
    tail = 2.6 if sid == "outro" else TAIL
    durations.append((lead, vo, lead + vo + tail))
starts = np.cumsum([0] + [d[2] for d in durations[:-1]])
TOTAL = float(starts[-1] + durations[-1][2])
print(f"total {TOTAL:.1f}s")

# ------------------------------------------------------------------ audio
def load_vo(path):
    tmp = path.replace(".wav", "_44k.wav")
    subprocess.run(["ffmpeg", "-y", "-loglevel", "error", "-i", path, "-ar", str(SR), "-ac", "1", tmp], check=True)
    with wave.open(tmp) as w:
        a = np.frombuffer(w.readframes(w.getnframes()), np.int16).astype(np.float32) / 32768
    return a / max(1e-6, np.abs(a).max()) * 0.89


n = int(TOTAL * SR) + SR
voice = np.zeros(n, np.float32)
for (sid, *_), st, (lead, vo, _) in zip(SCENES, starts, durations):
    a = load_vo(f"vo_{sid}.wav")
    i = int((st + lead) * SR)
    voice[i:i + len(a)] += a[: n - i]


def note(m):  # MIDI -> Hz
    return 440.0 * 2 ** ((m - 69) / 12)


def music():
    t = np.arange(n) / SR
    out = np.zeros((n, 2), np.float32)
    beat = 60 / 96
    bar = 4 * beat
    chords = [[57, 60, 64], [53, 57, 60], [48, 52, 55], [55, 59, 62]]  # Am F C G
    total_bars = int(TOTAL / bar) + 2
    for b in range(total_bars):
        ch = chords[(b // 2) % 4]
        s0 = b * bar
        i0, i1 = int(s0 * SR), min(n, int((s0 + bar) * SR))
        if i0 >= n:
            break
        tt = t[i0:i1] - s0
        env = np.minimum(1, tt / 0.35) * np.minimum(1, (bar - tt) / 0.35)
        pad = np.zeros_like(tt)
        for m in ch + [ch[0] - 12]:
            f = note(m)
            for k, amp in ((1, 1.0), (2, 0.35), (3, 0.15)):
                pad += amp * np.sin(2 * np.pi * f * k * tt + k)
        pad *= env * 0.045
        out[i0:i1, 0] += pad
        out[i0:i1, 1] += pad * 0.95
        # arpeggio: 8th notes, pluck
        arp = [ch[0] + 12, ch[1] + 12, ch[2] + 12, ch[1] + 12]
        for e in range(8):
            st = s0 + e * beat / 2
            j0 = int(st * SR)
            if j0 >= n:
                break
            j1 = min(n, j0 + int(0.5 * SR))
            te = t[j0:j1] - st
            f = note(arp[e % 4])
            v = np.sin(2 * np.pi * f * te) * np.exp(-te * 7) * 0.05
            pan = 0.35 if e % 2 else -0.35
            out[j0:j1, 0] += v * (1 - pan)
            out[j0:j1, 1] += v * (1 + pan)
        # soft kick on beats 1 and 3, hats on off-beats
        for q in range(4):
            st = s0 + q * beat
            j0 = int(st * SR)
            if j0 >= n:
                break
            if q % 2 == 0:
                j1 = min(n, j0 + int(0.25 * SR))
                te = t[j0:j1] - st
                ph = 2 * np.pi * (50 * te + 70 * (1 - np.exp(-te * 30)) / 30)
                k_ = np.sin(ph) * np.exp(-te * 14) * 0.16
                out[j0:j1] += k_[:, None]
            st2 = st + beat / 2
            j0 = int(st2 * SR)
            j1 = min(n, j0 + int(0.06 * SR))
            if j0 < n:
                hn = np.random.default_rng(q + b * 7).standard_normal(j1 - j0)
                hn = np.diff(np.concatenate([[0], hn])) * np.exp(-np.arange(j1 - j0) / SR * 60) * 0.012
                out[j0:j1] += hn[:, None]
    return out


mus = music()
# ducking under narration
act = np.convolve(np.abs(voice) > 0.02, np.ones(int(0.25 * SR)) / (0.25 * SR), mode="same")
duck = 1.0 - 0.55 * np.clip(act * 3, 0, 1)
fade = np.ones(n)
fade[: int(1.5 * SR)] = np.linspace(0, 1, int(1.5 * SR))
end = int(TOTAL * SR)
fade[end - int(3 * SR): end] = np.linspace(1, 0, int(3 * SR))
fade[end:] = 0
mix = mus * (duck * fade)[:, None] * 0.9 + voice[:, None]
mix = mix[: int(TOTAL * SR)]
mix = mix / max(1.0, np.abs(mix).max() / 0.95)
with wave.open("audio.wav", "wb") as w:
    w.setnchannels(2); w.setsampwidth(2); w.setframerate(SR)
    w.writeframes((mix * 32767).astype(np.int16).tobytes())

# ------------------------------------------------------------------ subtitles (.srt)
def ts(x):
    ms = int(round(x * 1000))
    return f"{ms // 3600000:02}:{ms // 60000 % 60:02}:{ms // 1000 % 60:02},{ms % 1000:03}"

with open("promo.srt", "w", encoding="utf-8") as f:
    for i, ((sid, _, _, _, shown, _), st, (lead, vo, _)) in enumerate(zip(SCENES, starts, durations), 1):
        f.write(f"{i}\n{ts(st + lead - 0.1)} --> {ts(st + lead + vo + 0.3)}\n{shown}\n\n")

# ------------------------------------------------------------------ visuals
BG = gradient_bg()
GLOWS = [(glow(VIOLET, 520, 0.55), 1350, 200, 0.07), (glow(TEAL, 420, 0.30), 250, 900, 0.05), (glow(PINK, 300, 0.18), 1700, 950, 0.09)]
ICON = Image.open(f"{GFX}/icon-512.png").convert("RGBA")
icon_r = ICON.resize((190, 190), Image.LANCZOS)
icon_r.putalpha(rounded_mask(icon_r.size, 44))

phones = {}
def get_phone(path, h=860):
    key = (path, h)
    if key not in phones:
        phones[key] = phone(path, h)
    return phones[key]

SCENE_PHONE = {sid: f"{GFX}/{vis}.png" for sid, vis, *_ in SCENES if vis.startswith("phone-")}
TIMER_SEQ = [f"{STORE}/video_timer_es/timer_seq_{k}.png" for k in range(7)]
HEADS = {sid: headline(sid, head, sub) for sid, _, head, sub, *_ in SCENES}
SUBS = {sid: subtitle_layer(shown, 1500, True) if sid == "outro" else subtitle_layer(shown) for sid, _, _, _, shown, _ in SCENES}

# intro & outro & themes assets
INTRO_TITLE = text_layer([("Speedrun Mobile", F_TITLE, (255, 255, 255, 255), 16),
                          ("Clasificaciones de speedrun.com", F_SUB, (210, 210, 230, 235), 6),
                          ("y un cronómetro con splits, en tu bolsillo.", F_SUB, (210, 210, 230, 235), 0)])
INTRO_PHONES = [get_phone(f"{GFX}/phone-es-3-leaderboard.png", 700), get_phone(f"{GFX}/phone-es-5-timer_finished.png", 760), get_phone(f"{GFX}/phone-es-2-home.png", 700)]
OUTRO = text_layer([("Descárgala gratis", F_TITLE, (255, 255, 255, 255), 18),
                    ("Sin anuncios · Sin seguimiento · Android 8.0+", F_SUB, (210, 210, 230, 235), 0)])
URL = text_layer([("github.com/Gonzaloprogame/Speedrun.com-Android", F_URL, TEAL + (255,), 0)])
DISCLAIMER = text_layer([("App independiente, no afiliada a speedrun.com · Datos de speedrun.com bajo CC BY-NC 4.0 · Capturas con datos de demostración", F_SMALL, (170, 170, 190, 220), 0)])
TABLET = Image.open(f"{GFX}/tablet-es-2-leaderboard.png").convert("RGB")
tab_w = 820
TABLET = TABLET.resize((tab_w, round(TABLET.height * tab_w / TABLET.width)), Image.LANCZOS)
tab = Image.new("RGBA", (TABLET.width + 28, TABLET.height + 28), (0, 0, 0, 0))
ImageDraw.Draw(tab).rounded_rectangle([0, 0, tab.width - 1, tab.height - 1], radius=36, fill=(6, 7, 11, 255), outline=(58, 62, 80, 255), width=3)
tab.paste(TABLET, (14, 14), rounded_mask(TABLET.size, 22))
LIGHT_PHONE = get_phone(f"{STORE}/video_light_es/home.png", 640)
DARK_PHONE = get_phone(f"{GFX}/phone-es-2-home.png", 640)


def rotate(img, deg):
    return img.rotate(deg, resample=Image.BICUBIC, expand=True)

INTRO_PHONES_R = [rotate(INTRO_PHONES[0], 9), INTRO_PHONES[1], rotate(INTRO_PHONES[2], -9)]


def paste(frame, layer, x, y, a=1.0):
    if a <= 0.01:
        return
    frame.alpha_composite(with_alpha(layer, a), (int(x), int(y)))


def background(t):
    f = BG.copy()
    for g, cx, cy, sp in GLOWS:
        x = cx + 120 * math.sin(t * sp * 2 * math.pi) - g.width / 2
        y = cy + 80 * math.cos(t * sp * 1.6 * math.pi) - g.height / 2
        f.alpha_composite(g, (int(x), int(y)))
    return f


def scene_alpha(lt, dur):
    return ease_out(lt / 0.55) * (1 - ease_out((lt - (dur - 0.45)) / 0.45))


def draw_phone_scene(f, sid, lt, dur, a):
    ph = get_phone(SCENE_PHONE[sid]) if sid != "timer" else None
    if sid == "timer":
        # timer advancing through the run: crossfade between successive states
        span = (dur - 0.8) / len(TIMER_SEQ)
        k = min(len(TIMER_SEQ) - 1, int(max(0, lt - 0.3) / span))
        frac = (max(0, lt - 0.3) - k * span) / span
        ph = get_phone(TIMER_SEQ[k])
        if k + 1 < len(TIMER_SEQ) and frac > 0.82:
            nxt = get_phone(TIMER_SEQ[k + 1])
            ph = Image.blend(ph, nxt, (frac - 0.82) / 0.18)
    e = ease_out(lt / 0.7)
    x = 1100 + (1 - e) * 140
    y = (H - ph.height) / 2 + 10 * math.sin(lt * 1.3) + (1 - e) * 40
    paste(f, ph, x, y, a)
    hd = HEADS[sid]
    he = ease_out((lt - 0.15) / 0.6)
    paste(f, hd, 150 - (1 - he) * 60, 300, a * he)


def frame_at(t):
    i = int(np.searchsorted(starts, t, side="right") - 1)
    sid, vis, *_ = SCENES[i]
    lead, vo, dur = durations[i]
    lt = t - starts[i]
    a = scene_alpha(lt, dur)
    f = background(t)
    if sid == "intro":
        e = ease_out(lt / 0.9)
        paste(f, icon_r, 150, 250 - (1 - e) * 40, a * e)
        te = ease_out((lt - 0.3) / 0.8)
        paste(f, INTRO_TITLE, 150 - (1 - te) * 60, 480, a * te)
        for j, (ph, dx, dy) in enumerate(zip(INTRO_PHONES_R, (980, 1270, 1500), (190, 120, 190))):
            pe = ease_out((lt - 0.5 - j * 0.25) / 0.8)
            order = [0, 2, 1][j]
            ph_ = INTRO_PHONES_R[order]
            dx_, dy_ = (980, 1500, 1240)[j], (190, 190, 110)[j]
            paste(f, ph_, dx_ - 120 + (1 - pe) * 120, dy_ - 80 + (1 - pe) * 80 + 8 * math.sin(lt * 1.2 + j), a * pe)
    elif sid == "themes":
        hd = HEADS[sid]
        he = ease_out((lt - 0.15) / 0.6)
        paste(f, hd, 150 - (1 - he) * 60, 330, a * he)
        te = ease_out(lt / 0.8)
        paste(f, tab, 1000 + (1 - te) * 120, 210, a * te)
        le = ease_out((lt - 0.4) / 0.7)
        paste(f, DARK_PHONE, 900 - (1 - le) * 80, 270 + 6 * math.sin(lt * 1.4), a * le)
        ke = ease_out((lt - 0.8) / 0.7)
        paste(f, LIGHT_PHONE, 1490 + (1 - ke) * 80, 300 + 6 * math.sin(lt * 1.4 + 1), a * ke)
    elif sid == "outro":
        e = ease_out(lt / 0.8)
        cx = W / 2
        paste(f, icon_r, cx - icon_r.width / 2, 150 - (1 - e) * 40, a * e)
        te = ease_out((lt - 0.25) / 0.7)
        paste(f, OUTRO, cx - OUTRO.width / 2, 390, a * te)
        ue = ease_out((lt - 0.6) / 0.7)
        box = Image.new("RGBA", (URL.width + 60, URL.height + 34), (0, 0, 0, 0))
        ImageDraw.Draw(box).rounded_rectangle([0, 0, box.width - 1, box.height - 1], radius=22, fill=(255, 255, 255, 18), outline=TEAL + (150,), width=2)
        box.alpha_composite(URL, (30, 17))
        paste(f, box, cx - box.width / 2, 640, a * ue)
        paste(f, DISCLAIMER, cx - DISCLAIMER.width / 2, 960, a * ue)
    else:
        draw_phone_scene(f, sid, lt, dur, a)
    # burned-in subtitles while the line is spoken
    if lead - 0.1 <= lt <= lead + vo + 0.3 and sid != "outro":
        s = SUBS[sid]
        sa = min(1, (lt - lead + 0.1) / 0.2, (lead + vo + 0.3 - lt) / 0.2)
        paste(f, s, 150, 790 if sid == "intro" else 700, sa)
    elif sid == "outro" and lead - 0.1 <= lt <= lead + vo + 0.3:
        s = SUBS[sid]
        sa = min(1, (lt - lead + 0.1) / 0.2, (lead + vo + 0.3 - lt) / 0.2)
        paste(f, s, (W - s.width) / 2, 800, sa)
    return f.convert("RGB")


if __name__ == "__main__":
    import sys
    if len(sys.argv) > 1 and sys.argv[1] == "preview":
        for i, st in enumerate(starts):
            frame_at(st + durations[i][0] + durations[i][1] * 0.5).save(f"preview_{i:02}.png")
        sys.exit()
    ff = subprocess.Popen([
        "ffmpeg", "-y", "-loglevel", "error", "-f", "rawvideo", "-pix_fmt", "rgb24", "-s", f"{W}x{H}", "-r", str(FPS), "-i", "-",
        "-i", "audio.wav", "-c:v", "libx264", "-preset", "medium", "-crf", "20", "-pix_fmt", "yuv420p",
        "-c:a", "aac", "-b:a", "192k", "-shortest", "-movflags", "+faststart", "promo.mp4"], stdin=subprocess.PIPE)
    frames = int(TOTAL * FPS)
    for k in range(frames):
        ff.stdin.write(frame_at(k / FPS).tobytes())
        if k % 300 == 0:
            print(f"frame {k}/{frames}", flush=True)
    ff.stdin.close()
    ff.wait()
    print("promo.mp4 done")
