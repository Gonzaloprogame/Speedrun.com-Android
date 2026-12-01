"""Builds docs/privacy-policy.html from the policy bundled in the app
(feature/settings/src/main/res/raw*/privacy_policy.md), so both always match.
Usage: python3 docs/tools/privacy_html.py"""
import html, pathlib, re

ROOT = pathlib.Path(__file__).resolve().parents[2]
RES = ROOT / "feature/settings/src/main/res"

def render(md: str) -> str:
    out, in_list = [], False
    for raw in md.splitlines():
        line = raw.strip()
        if in_list and not line.startswith("- "):
            out.append("</ul>"); in_list = False
        if not line:
            continue
        text = re.sub(r"(https?://[^\s)]+)", r'<a href="\1">\1</a>', html.escape(line.lstrip("#- ").strip()))
        if line.startswith("## "): out.append(f"<h2>{text}</h2>")
        elif line.startswith("# "): out.append(f"<h1>{text}</h1>")
        elif line.startswith("- "):
            if not in_list: out.append("<ul>"); in_list = True
            out.append(f"<li>{text}</li>")
        else: out.append(f"<p>{text}</p>")
    if in_list: out.append("</ul>")
    return "\n".join(out)

es = render((RES / "raw-es/privacy_policy.md").read_text(encoding="utf-8"))
en = render((RES / "raw/privacy_policy.md").read_text(encoding="utf-8"))
page = f"""<!doctype html>
<html lang="es"><head><meta charset="utf-8"><meta name="viewport" content="width=device-width, initial-scale=1">
<title>Speedrun Mobile · Política de privacidad / Privacy policy</title>
<style>
:root{{color-scheme:light dark;--bg:#fff;--fg:#1b1b22;--muted:#5b5b6b;--accent:#6d4cff}}
@media (prefers-color-scheme:dark){{:root{{--bg:#0c0e14;--fg:#ececf3;--muted:#a3a3b5;--accent:#9d86ff}}}}
body{{margin:0;background:var(--bg);color:var(--fg);font:16px/1.6 system-ui,sans-serif}}
main{{max-width:760px;margin:0 auto;padding:24px 16px 64px}}
nav{{display:flex;gap:16px;margin-bottom:8px}} a{{color:var(--accent)}}
h1{{font-size:1.6rem;line-height:1.25}} h2{{font-size:1.15rem;margin-top:2rem;border-left:4px solid var(--accent);padding-left:10px}}
p,li{{color:var(--muted)}} hr{{margin:48px 0;border:none;border-top:1px solid #8884}}
</style></head><body><main>
<nav><a href="#es">Español</a><a href="#en">English</a></nav>
<section id="es" lang="es">
{es}
</section>
<hr>
<section id="en" lang="en">
{en}
</section>
</main></body></html>
"""
(ROOT / "docs/privacy-policy.html").write_text(page, encoding="utf-8")
print("docs/privacy-policy.html")
