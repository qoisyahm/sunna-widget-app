"""Build assets/tema_ayat.json: verses per focus theme, same shape as ayat_harian.json.

Only the references (surah:ayah -> theme) are curated by hand. Arabic text and both
translations are copied verbatim from assets/quran/quran.tsv (Tanzil).

Run from the repo root:  python tools/build_themes.py
"""
import json, re
from pathlib import Path

TSV = Path("app/src/main/assets/quran/quran.tsv")
OUT = Path("app/src/main/assets/tema_ayat.json")
MAX_LEN = 230  # Indonesian translation chars, keeps the 4x2 widget readable

# Theme keys must match FocusTheme in the app.
PICKS = {
    "salat": "2:43 2:45 2:153 2:238 14:40 17:78 17:79 20:14 24:56 30:31 70:34 2:110 20:132 62:9",
    "sabar": "2:153 2:155 2:45 2:286 3:200 16:127 39:10 94:5 94:6 65:7 12:87 11:115 70:5 52:48 40:55 8:46 3:186",
    "syukur": "14:7 2:152 31:12 16:18 55:13 2:172 16:114 34:13 39:66 27:40 16:78 76:3",
    "taubat": "66:8 25:70 4:17 110:3 39:53 3:135 4:110 2:222 11:3 24:31 7:23 11:90 40:3 20:82 5:39 9:104 42:25 5:74 39:54 7:153 25:71",
    "rezeki": "11:6 51:22 29:60 34:39 65:2 65:3 71:10 71:11 71:12 2:261 62:10 67:15 17:30 35:29 29:62 42:12 34:36 42:19 13:26",
    "keluarga": "17:23 17:24 31:14 46:15 30:21 66:6 25:74 4:36 29:8 2:83 14:41 71:28 31:15 14:39 3:38 21:89 19:47",
    "ilmu": "96:1 96:5 39:9 58:11 35:28 3:190 17:36 16:43 55:2 20:114 2:269",
    "dzikir": "13:28 33:41 33:42 3:191 62:10 20:14 7:205 63:9 2:152 18:24 73:8",
    "akhlak": "49:11 49:12 49:13 17:37 31:18 31:19 2:263 41:34 3:134 16:90 25:63 24:22 5:8 17:53 60:8 68:4 7:199 42:43 25:63",
    "tawakal": "65:3 3:159 9:51 3:173 33:3 11:88 25:58 64:13 8:2 14:12 12:67 9:129 67:29 26:217 4:132 33:48",
}

FRAGMENT = re.compile(r"^(\(yaitu\)|yaitu|kecuali|dan |maka |lalu |agar |supaya |hingga |[a-z])")

rows, full = {}, {}
for line in TSV.read_text(encoding="utf-8").splitlines():
    c = line.split("\t")
    if len(c) >= 5:
        rows[(int(c[0]), int(c[1]))] = c[3]
        full[(int(c[0]), int(c[1]))] = c
names = {s["n"]: s["latin"] for s in json.loads(Path("app/src/main/assets/quran/surahs.json").read_text(encoding="utf-8"))}

out, dropped = {}, []
for theme, refs in PICKS.items():
    keep = []
    for ref in refs.split():
        s, a = map(int, ref.split(":"))
        t = rows[(s, a)]  # KeyError = typo in a reference
        # skip long verses and fragments that only make sense after the previous verse
        if len(t) > MAX_LEN or FRAGMENT.match(t):
            dropped.append(f"{theme} {ref} ({len(t)})")
            continue
        if ref not in keep:
            keep.append(ref)
    out[theme] = keep

items = []
for theme, refs in out.items():
    for ref in refs:
        s, a = map(int, ref.split(":"))
        c = full[(s, a)]
        items.append({
            "id": s * 1000 + a,
            "surah": s,
            "surahName": names[s],
            "ayah": a,
            "arabic": c[2],
            "translationId": c[3],
            "translationEn": c[4],
            "theme": theme,
        })
OUT.write_text(json.dumps(items, ensure_ascii=False, indent=1) + "\n", encoding="utf-8")
for theme, refs in out.items():
    print(f"{theme:9} {len(refs)}")
print("dropped:", ", ".join(dropped))
