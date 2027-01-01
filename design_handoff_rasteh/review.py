"""Build the local review page. Prefer actual exports over inferred frame geometry."""
import json
import re
from verify_renders import ROOT, NAMES, EVIDENCE


def build():
    pen = json.loads((ROOT.parent / "rasteh-redesign.pen").read_text())
    frames = {item["id"]: item for page in pen["children"] for item in page["children"]}
    screens = []
    for line in (ROOT / "screens.md").read_text().splitlines():
        if not re.match(r"^\|\d+\|", line):
            continue
        _, i, title, code, role, module, light, dark, _ = line.split("|")
        code = code.strip("`")
        ids = [re.search(r"\w+", field)[0] for field in (light, dark)]
        screens.append(dict(name=i+" · "+title, route=NAMES.get(code, code), role=role,
                            frames=[frames[k] for k in ids], exported=[
                                (ROOT / f"previews/{k}.png").is_file() for k in ids]))
    assert len(screens) == 112
    data = dict(screens=screens, refs={k: v for k, v in frames.items() if v.get("reusable")},
                colors=pen["variables"])
    html = (ROOT / "review.template.html").read_text()
    (EVIDENCE / "review.html").write_text(html.replace("/*frames*/", json.dumps(data, ensure_ascii=False).replace("<", r"\u003c")))


if __name__ == "__main__":
    build()
