"""Index and verify real Compose renders. This does not certify design parity."""
import argparse
import hashlib
import re
import shutil
from pathlib import Path
from struct import unpack

ROOT = Path(__file__).resolve().parent
EVIDENCE = ROOT / "evidence"
BUILD = ROOT.parent / "feature/bazaar/build/reports/redesign"
NAMES = {
    'homeProducts': 'home', 'homeStores': 'stores', 'marketResults': 'results',
    'sellerDashboard': 'seller', 'reports': 'admin', 'support': 'faq', 'priceHistory': 'history',
}
EXTRA = {'offline': 'خطای خانه', 'trustActivity': 'فعالیت اعتماد', 'connectedDevices': 'دستگاه‌های متصل'}
WIDTHS = (320, 390, 600)
VARIANTS = ("1.0-LIGHT", "1.0-DARK", "1.5-LIGHT", "1.5-DARK")


def scenes():
    data = (ROOT / "screens.md").read_text()
    result = {}
    for i, title, key in re.findall(r"^\|(\d+)\|([^|]+)\|`([^|]+)`\|", data, re.M):
        result[NAMES.get(key, key)] = f"{i} · {title}"
    assert len(result) == 112
    return {**result, **EXTRA}


def check(folder, record=False):
    index = ["# شواهد رندر Compose", "",
             "برای ۱۱۲ ردیف طرح و سه حالت اضافه، از صفحه یا جزء اصلی آن در Compose Desktop تصویر گرفته شده است. "
             "هر سطر جدول، روشن و تاریک را در دو مقیاس متن نشان می‌دهد. داده‌ها آزمایشی‌اند. "
             "متن فارسی و انگلیسی و ارقام رابط با خانوادهٔ وزیرمتن رندر می‌شوند. "
             "عکس‌های تکی طراحی فقط در صورت وجود فایل محلی به جزء تصویر تزریق می‌شوند. "
             "شیت‌ها و پنجره‌ها با محتوای درون آن‌ها آزموده شده‌اند. "
             "این آزمون تطابق پیکسلی، اسکرول، کارکرد سرور یا پرداخت واقعی را اثبات نمی‌کند.", "",
             "[کد رندر](../../feature/bazaar/src/jvmTest/kotlin/com/kazemieh/bazaar/RedesignRenderTest.kt) · "
             "[داده و مسیرها](../../feature/bazaar/src/jvmTest/kotlin/com/kazemieh/bazaar/MarketRouteSamples.kt)", "",
             "|بخش|عرض|عادی روشن|عادی تاریک|۱۵۰٪ روشن|۱۵۰٪ تاریک|", "|---|---|---|---|---|---|"]
    issues, files, signatures = [], [], {}
    for name, title in scenes().items():
        signature = []
        for width in WIDTHS:
            links, hashes = [], []
            for variant in VARIANTS:
                path = folder / f"{name}-{width}-{variant}.png"
                raw = path.read_bytes()
                assert raw.startswith(b"\x89PNG\r\n\x1a\n"), path
                assert unpack(">II", raw[16:24]) == (width, 844), path
                hashes.append(hashlib.sha256(raw).digest())
                files.append(path)
                links.append(f"[تصویر]({path.name})")
            if len(set(hashes)) != 4:
                issues.append((name, width, "identical variants"))
            signature.extend(hashes)
            index.append(f"|{title}|{width}|" + "|".join(links) + "|")
        other = signatures.setdefault(tuple(signature), name)
        if name != other:
            issues.append((name, other, "duplicate scene"))
    assert not issues, issues
    if record:
        EVIDENCE.mkdir(exist_ok=True)
        for path in files:
            shutil.copyfile(path, EVIDENCE / path.name)
        (EVIDENCE / "README.md").write_text("\n".join(index) + "\n")
    print(f"{len(signatures)} scenes, {len(files)} PNGs across all sizes, scales and themes")


if __name__ == "__main__":
    parser = argparse.ArgumentParser()
    parser.add_argument("--record", action="store_true", help="Verify and copy the JVM test output")
    args = parser.parse_args()
    check(BUILD if args.record else EVIDENCE, args.record)
