"""Build assets/ayat_harian.json from Tanzil Uthmani text + Kemenag and Pickthall translations.

Arabic and translation text are copied verbatim from the downloaded files;
only the reference list (surah:ayah -> theme) is curated by hand.
"""
import json, re, sys, xml.etree.ElementTree as ET
from pathlib import Path

src = Path(sys.argv[1])
out = Path(sys.argv[2])
MAX_LEN = 200  # translation chars, keeps the 4x2 widget readable

PICKS = {
    "sabar": "2:153 2:45 2:286 3:200 16:127 39:10 94:5 94:6 65:7 12:87 11:115 70:5 52:48 40:55",
    "syukur": "14:7 2:152 31:12 16:18 55:13 2:172 16:114 34:13 39:66",
    "tawakal": "65:3 3:159 9:51 3:173 33:3 11:88 25:58 64:13",
    "doa": "2:186 40:60 7:55 2:201 20:114 25:74 14:40 14:41 3:8 17:24 21:87 21:89 23:118 28:24 71:28 7:23 26:83",
    "ampunan": "39:53 7:156 6:54 4:110 15:49 3:135 11:90 85:14 2:222 40:3",
    "dzikir": "13:28 33:41 33:42 3:191 62:10 20:14 7:205 63:9",
    "ibadah": "2:43 2:238 20:132 29:45 51:56 98:5 17:78 2:110 11:114",
    "akhlak": "49:11 49:12 49:13 17:23 17:37 31:18 31:19 2:263 41:34 3:134 16:90 25:63 24:22 5:8 2:83 17:53 60:8 23:3",
    "ilmu": "96:1 96:5 39:9 58:11 35:28 3:190 17:36 16:43 55:2",
    "harapan": "93:3 93:4 93:5 93:11 94:7 94:8 3:139 9:40 13:11 2:216 87:17 3:185 29:64 21:35 67:2 6:32",
    "takwa": "2:197 59:18 99:7 99:8 3:133 65:2 65:4 2:281",
    "keluarga": "30:21 66:6",
    "rezeki": "11:6 51:22 29:60 34:39",
    "taubat": "66:8 25:70 4:17 110:3",
    "tauhid": "112:1 112:2 112:3 112:4 57:4 50:16 2:115 42:11 59:22 59:23 59:24 20:8 7:180 1:2 6:162 6:163 55:26 55:27 67:1 113:1 114:1",
    "doa2": "20:25 20:26 20:27 20:28 37:100 3:38 2:250 18:10 7:126 26:85 1:5 1:6",
    "amal": "3:92 3:104 22:77 29:69 33:21 33:70 47:7 49:10 61:2 61:3 64:16 87:14 87:15 95:4 103:1 103:2 55:60 9:119 10:62 16:128 17:9 18:46",
    "jiwa": "89:27 89:28 89:29 73:8 7:199 3:31 102:1 108:1 108:2 109:6 97:3 4:28",
}
PICKS["doa"] += " " + PICKS.pop("doa2")


def load(path):
    rows = {}
    for line in path.read_text(encoding="utf-8").splitlines():
        if not line or line.startswith("#"):
            continue
        s, a, text = line.split("|", 2)
        rows[(int(s), int(a))] = text.strip()
    return rows


arabic = load(src / "quran-uthmani.txt")
# Tanzil prefixes ayah 1 of every surah (except 1 and 9) with the Basmalah.
# It is not part of that ayah, so strip the prefix; the ayah text itself stays verbatim.
BASMALAH = arabic[(1, 1)] + " "
for (s, a), text in arabic.items():
    if a == 1 and s not in (1, 9) and text.startswith(BASMALAH):
        arabic[(s, a)] = text[len(BASMALAH):]
trans = load(src / "id.indonesian.txt")
trans_en = load(src / "en.pickthall.txt")  # Pickthall (1930), public domain; used in the English UI
names = {int(e.get("index")): e.get("tname")
         for e in ET.parse(src / "quran-data.xml").getroot().iter("sura")}

items, seen, dropped = [], set(), []
for theme, refs in PICKS.items():
    for ref in refs.split():
        s, a = map(int, ref.split(":"))
        if (s, a) in seen:
            continue
        seen.add((s, a))
        t = trans[(s, a)]
        # skip fragments that only make sense with the previous verse
        if len(t) > MAX_LEN or re.match(r"^(\(yaitu\)|yaitu|kecuali|dan |maka |lalu |agar |supaya |hingga )", t):
            dropped.append(f"{ref} ({len(t)})")
            continue
        items.append({
            "id": len(items) + 1,
            "surah": s,
            "surahName": names[s],
            "ayah": a,
            "arabic": arabic[(s, a)],
            "translationId": t,
            "translationEn": trans_en[(s, a)],
            "theme": theme,
        })

out.write_text(json.dumps(items, ensure_ascii=False, indent=1), encoding="utf-8")
print(f"kept {len(items)}, dropped {len(dropped)}: {' '.join(dropped)}")

