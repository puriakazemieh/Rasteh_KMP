"""Check design inputs against the implementation matrix and Kotlin palette.

Run with Python 3 from any directory. This is a structural audit, not a
screenshot comparison or an assertion that a destination is feature complete.
"""
import json
import re
from pathlib import Path

HERE = Path(__file__).resolve().parent
PROJECT = HERE.parent
PEN = json.loads((PROJECT / "rasteh-redesign.pen").read_text(encoding="utf-8"))
TOKENS = json.loads((HERE / "tokens.json").read_text(encoding="utf-8"))
MODES = ("light", "dark")


def walk(node):
    yield node
    for child in node.get("children", []):
        yield from walk(child)


INDEX = {node["id"]: node for node in walk(PEN) if "id" in node}


def resolve(value, mode):
    if isinstance(value, str) and value.startswith("$"):
        return TOKENS[value[1:]][mode]
    if isinstance(value, list):
        return [resolve(item, mode) for item in value]
    if isinstance(value, dict):
        if value.get("type") == "ref":
            # The current file only uses top-level overrides on component refs.
            assert "descendants" not in value, value["id"]
            base = INDEX[value["ref"]]
            value = {**base, **value, "type": base["type"]}
        return {key: resolve(item, mode) for key, item in value.items()}
    return value


def table(name):
    lines = (HERE / name).read_text(encoding="utf-8").splitlines()
    rows = [line.strip("|").split("|") for line in lines if re.match(r"^\|\d+\|", line)]
    assert [int(row[0]) for row in rows] == list(range(1, 113)), name
    return rows


def verify_frames():
    boards = [{node["id"]: node for node in page["children"]} for page in PEN["children"][:2]]
    keys, ids = set(), set()
    for spec, status in zip(table("screens.md"), table("IMPLEMENTATION_STATUS.md")):
        key = spec[2].strip("`")
        assert key == status[1] and key not in keys, key
        keys.add(key)
        link = re.search(r"\]\((.+?)\)", status[3])
        assert link and (HERE / link[1]).is_file(), key
        content = []
        for i, mode in enumerate(MODES):
            frame_id = re.search(r"\w+", spec[5 + i])[0]
            assert status[4 + i].split()[0] == frame_id and frame_id not in ids, key
            ids.add(frame_id)
            frame = resolve(boards[i][frame_id], mode)
            assert (frame["width"], frame["height"]) == (390, 844), key
            content.append([node.get("content") for node in walk(frame)])
        assert content[0] == content[1], key
    print(len(keys), "screen keys,", len(ids), "unique frames and valid destination links")


def verify_colors():
    source = PROJECT / "core/designSystem/src/commonMain/kotlin/com/kazemieh/designsystem/Colors.kt"
    kotlin = source.read_text(encoding="utf-8")
    assert len(TOKENS) == 30
    for mode in MODES:
        block = kotlin.split(f"val {mode.title()}Palette = RastehPalette(", 1)[1].split("\n)", 1)[0]
        palette = dict(re.findall(r"(\w+) = Color\(0x([A-Fa-f0-9]+)\)", block))
        for name, modes in TOKENS.items():
            raw = modes[mode].lstrip("#").upper()
            variable = PEN["variables"][name]["value"]
            assert next(item["value"] for item in variable if item["theme"]["mode"] == mode).upper() == "#" + raw
            argb = (raw[6:] or "FF") + raw[:6]
            assert palette[name].upper() == argb, (name, mode, argb, palette[name])
    print("60 palette values agree across PEN, JSON and Kotlin")


if __name__ == "__main__":
    if not __debug__:
        raise RuntimeError("Run without -O so validation remains enabled")
    verify_colors()
    verify_frames()
