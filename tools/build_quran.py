"""Build the full-Quran reader dataset from Tanzil files.

    python tools/build_quran.py <tanzil-dir> app/src/main/assets/quran

<tanzil-dir> holds quran-uthmani.txt, id.indonesian.txt, en.pickthall.txt and quran-data.xml
from tanzil.net. Every text is copied verbatim; nothing is typed by hand.

Output:
  surahs.json  [{n, name, latin, en, ayahs, type}]  (114 entries)
  quran.tsv    surah<TAB>ayah<TAB>arabic<TAB>indonesian<TAB>english, one line per ayah (6236)
  basmalah.txt the Basmalah line (ayah 1:1), shown above every surah except 1 and 9
"""
import json, sys, xml.etree.ElementTree as ET
from pathlib import Path

src, out = Path(sys.argv[1]), Path(sys.argv[2])
out.mkdir(parents=True, exist_ok=True)


def load(path):
    rows = {}
    for line in path.read_text(encoding="utf-8").splitlines():
        if not line or line.startswith("#"):
            continue
        s, a, text = line.split("|", 2)
        rows[(int(s), int(a))] = text.strip()
    return rows


arabic = load(src / "quran-uthmani.txt")
ind = load(src / "id.indonesian.txt")
en = load(src / "en.pickthall.txt")
assert len(arabic) == len(ind) == len(en) == 6236

# Tanzil prefixes ayah 1 of every surah (except 1 and 9) with the Basmalah, which is not part of
# that ayah. Strip the prefix; the reader shows the Basmalah as a separate header line.
basmalah = arabic[(1, 1)]
for (s, a), text in arabic.items():
    if a == 1 and s not in (1, 9) and text.startswith(basmalah + " "):
        arabic[(s, a)] = text[len(basmalah) + 1:]

surahs = [
    {
        "n": int(e.get("index")),
        "name": e.get("name"),
        "latin": e.get("tname"),
        "en": e.get("ename"),
        "ayahs": int(e.get("ayas")),
        "type": e.get("type"),
    }
    for e in ET.parse(src / "quran-data.xml").getroot().iter("sura")
]
assert len(surahs) == 114 and sum(s["ayahs"] for s in surahs) == 6236

lines = []
for (s, a) in sorted(arabic):
    cells = [str(s), str(a), arabic[(s, a)], ind[(s, a)], en[(s, a)]]
    assert not any("\t" in c or "\n" in c for c in cells), (s, a)
    lines.append("\t".join(cells))

(out / "surahs.json").write_text(json.dumps(surahs, ensure_ascii=False, separators=(",", ":")), encoding="utf-8")
(out / "quran.tsv").write_text("\n".join(lines) + "\n", encoding="utf-8")
(out / "basmalah.txt").write_text(basmalah + "\n", encoding="utf-8")
print(f"{len(surahs)} surahs, {len(lines)} ayahs -> {out}")
