import json, os, sys, wave
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from script import SCENES

LEAD, TAIL = 0.25, 0.55
MIN = {"hook": 3.2, "title": 6.0, "podium": 5.4, "timer": 6.2, "gold": 3.2, "stats": 4.4, "race": 5.2, "mod": 4.0, "outro": 6.5}
EVENTS = {
    "podium": {"landings": [0.45, 0.85, 1.25], "confetti": 1.35},
    "timer": {"passes": [1.0, 2.2, 3.4, 4.6], "deltas": ["-1.0", "-3.0", "-4.0", "-6.0"], "finish": 5.6},
    "gold": {"burst": 0.35},
    "stats": {"bars": [0.3, 0.6, 0.9, 1.2, 1.5]},
    "race": {"trip": 2.0},
    "mod": {"stamps": [0.9, 2.0, 3.1]},
    "outro": {},
    "hook": {"jump": 2.4},
    "title": {"reveal": 0.2},
}

def build():
    out, t = [], 0.0
    for sid, caption, _ in SCENES:
        with wave.open(f"vo_{sid}.wav") as w:
            vo = w.getnframes() / w.getframerate()
        dur = max(MIN[sid], LEAD + vo + TAIL)
        out.append({"id": sid, "start": round(t, 4), "dur": round(dur, 4), "lead": LEAD, "vo": round(vo, 4), "caption": caption, "events": EVENTS[sid]})
        t += dur
    return {"total": round(t, 4), "fps": 30, "scenes": out}

if __name__ == "__main__":
    tl = build()
    json.dump(tl, open("timeline.json", "w"), ensure_ascii=False, indent=1)
    print(tl["total"], [(s["id"], s["dur"]) for s in tl["scenes"]])
