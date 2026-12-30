"""Play Store phone images (1080x1920): SUNNA's screens redrawn in a phone frame, with a short English headline.

Fonts, icons, photos and verse text all come from the app's own files; verse text is never typed here.
Usage: python tools/make_store_screens.py store/screens-en     (needs Google Chrome)
"""
import re, subprocess, sys, tempfile
from concurrent.futures import ThreadPoolExecutor
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
MAIN = ROOT / "app/src/main"
RES = MAIN / "res"
CHROME = r"C:\Program Files\Google\Chrome\Application\chrome.exe"
out = Path(sys.argv[1]).resolve(); out.mkdir(parents=True, exist_ok=True)

QURAN = {}
for line in (MAIN / "assets/quran/quran.tsv").read_text(encoding="utf-8").splitlines():
    s, a, ar, _id, en = line.split("\t")
    QURAN[int(s), int(a)] = (ar, en)
BASMALAH = (MAIN / "assets/quran/basmalah.txt").read_text(encoding="utf-8").strip()
ar = lambda s, a: QURAN[s, a][0]
en = lambda s, a: QURAN[s, a][1]


def icon(name, size, color="currentColor", keep=False):
    """An app vector drawable as inline SVG."""
    xml = (RES / f"drawable/{name}.xml").read_text(encoding="utf-8")
    paths = ""
    for p in re.findall(r"<path(.*?)/>", xml, re.S):
        at = dict(re.findall(r'android:(\w+)="([^"]*)"', p))
        hexa = lambda k: at.get(k, "#00000000")
        fill = "none" if hexa("fillColor").startswith("#00") else ("#" + hexa("fillColor")[3:] if keep else color)
        stroke = f'stroke="{color}" stroke-width="{at.get("strokeWidth", 1.6)}" stroke-linecap="round" stroke-linejoin="round"' if "strokeColor" in at else ""
        paths += f'<path d="{at["pathData"]}" fill="{fill}" {stroke}/>'
    return f'<svg width="{size}" height="{size}" viewBox="0 0 24 24">{paths}</svg>'


CSS = "".join(f'@font-face{{font-family:Geist;font-weight:{w};src:url("{(RES / f"font/geist_{w}.ttf").as_uri()}")}}' for w in (200, 300, 400, 500, 600))
CSS += f'@font-face{{font-family:Arab;src:url("{(RES / "font/arabic_scheherazade_new.ttf").as_uri()}")}}'
CSS += """
*{box-sizing:border-box;margin:0;padding:0}
body{width:1080px;height:1920px;overflow:hidden;font-family:Geist;background:#08090B;color:#EDEEF0;position:relative}
.bg{position:absolute;inset:0;background-size:cover;background-position:center top;opacity:.8}
.bg:after{content:"";position:absolute;inset:0;background:radial-gradient(ellipse 75% 42% at 50% 62%,#8CC2AC30,transparent),linear-gradient(#08090Be0,#08090B80 45%,#08090Bf0)}
h1{position:absolute;left:60px;right:60px;top:92px;text-align:center;font-weight:600;font-size:88px;line-height:94px;letter-spacing:-3.2px;white-space:pre-line}
.sub{position:absolute;left:80px;right:80px;top:300px;text-align:center;font-weight:400;font-size:37px;line-height:48px;color:#A9ACB2;letter-spacing:-.3px}
h1 em{font-style:normal;color:#8CC2AC}
.pop{position:absolute;left:-46px;right:-46px;border-radius:26px;background:#15171A;border:1px solid #8CC2AC66;box-shadow:0 18px 44px #000c,0 0 26px #8CC2AC26;padding:20px 24px;font-size:16px;line-height:24px;z-index:20;overflow:hidden}
.pop .photo{margin:-20px -24px;border-radius:0}
.cover{position:absolute;left:0;right:0;text-align:center}
.phone{position:absolute;left:50%;top:408px;width:432px;height:894px;margin-left:-216px;transform:scale(1.63);transform-origin:top center;border-radius:50px;padding:10px;
 background:#050506;box-shadow:0 0 0 2px #2A2C30,0 0 0 4.5px #8E9197,0 0 0 5.5px #3A3C41,0 34px 60px -14px #0008}
.key{position:absolute;right:-8.5px;width:4px;background:#74777D;border-radius:0 2px 2px 0}
.scr{position:relative;width:412px;height:874px;border-radius:40px;overflow:hidden;background:#08090B;color:#EDEEF0;font-size:16px;line-height:24px;letter-spacing:.2px}
.cam{position:absolute;left:50%;top:11px;width:15px;height:15px;margin-left:-7.5px;border-radius:50%;background:#000;box-shadow:inset 0 0 0 3px #0c0d10,inset 0 0 4px 3px #1d2a3a;z-index:9}
.st{position:absolute;left:0;right:0;top:0;height:38px;padding:0 24px;display:flex;align-items:center;justify-content:space-between;font-size:14px;font-weight:600;z-index:8}
.st span{display:flex;gap:6px;align-items:center}
.nav{position:absolute;left:50%;bottom:8px;width:120px;height:4px;margin-left:-60px;border-radius:2px;background:#EDEEF0b0;z-index:9}
.body{position:absolute;inset:38px 0 0;padding:14px 20px}
.lab{font-size:10px;line-height:14px;font-weight:500;letter-spacing:2.5px;text-transform:uppercase;color:#9A9DA3}
.g{color:#8CC2AC}.m{color:#9A9DA3}
.top{font-size:14px;font-weight:500;letter-spacing:6px}
.panel{border:1px solid #1F2023;background:#111214;border-radius:22px;padding:18px 20px}
.photo{position:relative;border-radius:22px;overflow:hidden;background-size:cover;background-position:center top}
.photo:before{content:"";position:absolute;inset:0;background:linear-gradient(transparent 35%,#08090Beb)}
.photo>div{position:absolute;left:22px;right:22px;bottom:20px}
.count{font-size:56px;line-height:60px;font-weight:200;letter-spacing:-1.5px;font-feature-settings:"tnum"}
.big{font-size:30px;line-height:36px;font-weight:300;letter-spacing:-.6px}
.ar{font-family:Arab;direction:rtl;text-align:right;letter-spacing:0}
.tabs{position:absolute;left:0;right:0;bottom:0;height:78px;border-top:1px solid #1F2023;background:#08090B;display:flex;justify-content:space-around;padding:14px 10px 0;font-size:13px;color:#9A9DA3;z-index:5}
.tabs b{font-weight:500;color:#EDEEF0;position:relative}.tabs b:after{content:"";position:absolute;left:50%;top:28px;width:14px;height:3px;margin-left:-7px;border-radius:2px;background:#8CC2AC}
.fab{position:absolute;right:18px;bottom:94px;width:54px;height:54px;border-radius:50%;background:#EDEEF0;color:#08090B;display:grid;place-items:center;z-index:6}
.row{display:flex;align-items:center;justify-content:space-between}
.hr{height:1px;background:#1F2023}
.chip{display:inline-block;border:1px solid #1F2023;border-radius:20px;padding:6px 18px;font-size:14px;color:#9A9DA3;margin-right:8px}
.chip.on{border-color:#EDEEF0;color:#EDEEF0}
.wall{position:absolute;inset:0;background-size:cover;background-position:center top;filter:brightness(.62)}
.wall:after{content:"";position:absolute;inset:0;background:linear-gradient(#08090Bb0,#08090B40 45%,#08090Bd0)}
.w{position:absolute;left:24px;right:24px}
.dock{position:absolute;left:34px;right:34px;bottom:34px;display:flex;justify-content:space-between}
.dock i{width:58px;height:58px;border-radius:19px;background:#EDEEF026;display:grid;place-items:center}
"""

STATUS = """<div class="cam"></div><div class="st"><span>17:12</span><span>
<svg width="17" height="13" viewBox="0 0 17 13" fill="none" stroke="#EDEEF0" stroke-width="1.7" stroke-linecap="round"><path d="M1 4.6a11 11 0 0 1 15 0M3.6 7.5a7.2 7.2 0 0 1 9.8 0M6.2 10.2a3.4 3.4 0 0 1 4.6 0"/></svg>
<svg width="14" height="13" viewBox="0 0 14 13" fill="#EDEEF0"><rect y="8" width="2.4" height="5" rx="1"/><rect x="3.8" y="5.4" width="2.4" height="7.6" rx="1"/><rect x="7.6" y="2.8" width="2.4" height="10.2" rx="1"/><rect x="11.4" width="2.4" height="13" rx="1"/></svg>
<svg width="25" height="13" viewBox="0 0 25 13"><rect x=".6" y=".6" width="21" height="11.8" rx="3.6" fill="none" stroke="#EDEEF0" stroke-width="1.2"/><rect x="2.4" y="2.4" width="15" height="8.2" rx="2" fill="#EDEEF0"/><rect x="22.8" y="4.2" width="1.8" height="4.6" rx=".9" fill="#EDEEF0"/></svg></span></div><div class="nav"></div>"""
photo = lambda n: f'background-image:url("{(RES / f"drawable-nodpi/{n}.webp").as_uri()}")'.replace('"', "'")


def tabs(on):
    return '<div class="tabs">' + "".join(f"<b>{t}</b>" if t == on else f"<span>{t}</span>" for t in ("Home", "Quran", "Prayer", "Tasbih")) + "</div>"


FAB = f'<div class="fab">{icon("ic_chat", 25)}</div>'
dock_svg = lambda d: f'<i><svg width="27" height="27" viewBox="0 0 24 24" fill="none" stroke="#EDEEF0" stroke-width="1.8" stroke-linecap="round" stroke-linejoin="round">{d}</svg></i>'
DOCK = '<div class="dock">' + "".join(map(dock_svg, (
    '<path d="M7 4H4.5A1.5 1.5 0 0 0 3 5.6C3.6 13.6 10.4 20.4 18.4 21a1.5 1.5 0 0 0 1.6-1.5V17l-4-1.7-1.9 1.9a13 13 0 0 1-7.3-7.3L8.7 8z"/>',
    '<path d="M4 5h16v11H11l-5 4v-4H4z"/>',
    '<rect x="4" y="4" width="16" height="16" rx="3"/><path d="M4 16l5-5 4 4 2.5-2.5L20 17"/>',
    '<path d="M4 8h4l1.5-2.5h5L16 8h4v11H4z"/><circle cx="12" cy="13" r="3.2"/>'))) + "</div>"
TIMES = [("Imsak", "03.54"), ("Fajr", "04.04"), ("Sunrise", "05.26"), ("Dhuhr", "11.45"), ("Asr", "15.12"), ("Maghrib", "18.00"), ("Isha", "19.17")]
SALAT = [t for t in TIMES if t[0] not in ("Imsak", "Sunrise")]
strip = '<div style="display:flex;justify-content:space-between">' + "".join(
    f'<div style="flex:1;text-align:center;padding:11px 0;border-radius:18px;{"background:#8CC2AC38" if n == "Maghrib" else ""}"><div style="font-size:12.5px;line-height:17px;color:#C9CBCF">{n}</div><div style="font-size:15px;line-height:20px;font-weight:500">{t}</div></div>'
    for n, t in SALAT) + "</div>"

verse_widget = f"""<div class="wall" style="{photo('hero_nabawi_dome')}"></div>
<div class="w" style="top:92px;text-align:center"><div style="font-size:68px;line-height:74px;font-weight:200;letter-spacing:-2px">17:12</div><div style="color:#C9CBCF;font-size:15px;margin-top:4px">Sat, 12 December</div></div>
<div class="w" style="top:262px;background:#08090Bb8;border-radius:26px;padding:22px">
 <div class="lab g">Today's verse</div>
 <div class="ar" style="font-size:27px;line-height:55px;margin-top:8px">{ar(2,153)}</div>
 <div style="font-size:18px;line-height:27px;margin-top:12px">{en(2,153)}</div>
 <div class="m" style="font-size:13.5px;margin-top:10px">QS. Al-Baqara 2:153</div></div>
<div class="w" style="bottom:122px">{strip}</div>{DOCK}"""

quote_widget = f"""<div class="wall" style="{photo('hero_haram_night')}"></div>
<div class="w" style="top:130px;text-align:center;font:700 34px/46px 'Noto Serif',Georgia,serif;letter-spacing:0">Be patient. Seeds grow in the dark.</div>
<div class="w" style="top:318px;background:#08090Bb8;border-radius:26px;padding:22px;display:flex;gap:16px">
 <div style="flex:1"><div class="row g" style="justify-content:flex-start;gap:7px">{icon('ic_prayer_maghrib', 19)}<span class="m" style="font-size:12px;font-weight:500">NEXT</span></div>
  <div class="g" style="font-size:31px;line-height:40px;font-weight:500;margin-top:8px">Maghrib</div>
  <div style="font-size:45px;line-height:56px;font-weight:300;letter-spacing:-1px;margin-top:6px">47:26</div><div class="m" style="font-size:13px;margin-top:8px">18.00 · Bandung</div></div>
 <div style="width:158px">{"".join(f'<div class="row" style="padding:5px 9px;border-radius:10px;font-size:13px;{"background:#8CC2AC38" if n=="Maghrib" else "color:#9A9DA3"}"><span>{n}</span><span>{t}</span></div>' for n,t in SALAT)}</div></div>
<div class="w" style="top:530px;display:flex;gap:14px">
 <div style="width:128px;background:#08090Bb8;border-radius:26px;padding:20px 18px"><div class="lab m">Tasbih</div><div style="font-size:52px;line-height:62px;font-weight:200;margin-top:10px">21</div><div class="m" style="font-size:10.5px;letter-spacing:-.1px;white-space:nowrap;margin:0 -6px 0 0">round 1 · target 33</div></div>
 <div style="flex:1;background:#08090Bb8;border-radius:26px;padding:20px 18px"><div class="lab g">Today's goals</div>{"".join(f'<div class="row" style="font-size:12.5px;line-height:30px"><span>{a}</span><span>{b}</span></div>' for a,b in (("Read 10 verses of Quran","7/10"),("Five daily prayers","3/5"),("Dhikr 100×","21/100")))}</div></div>{DOCK}"""


def card(s, a, b):
    name = {94: "Ash-Sharh", 2: "Al-Baqara"}[s]
    body = "".join(f'<div class="ar" style="font-size:22px;line-height:40px">{ar(s,i)}</div><div class="m" style="font-size:14px;line-height:20px">{en(s,i)}</div>' for i in range(a, b + 1))
    return f'<div style="border:1px solid #1F2023;border-radius:16px;padding:13px 16px;margin-top:10px"><div class="lab g">QS. {name} {s}:{a}{f"-{b}" if b > a else ""}</div>{body}<div class="m" style="font-size:12px;margin-top:5px">Open in Quran →</div></div>'


chat = f"""<div class="body" style="padding:6px 0 0"><div class="row" style="padding:6px 20px 10px;justify-content:flex-start;gap:16px"><span style="font-size:24px">←</span><div style="flex:1"><div style="font-size:24px;line-height:30px;font-weight:300">SUNNA AI</div><div class="m" style="font-size:12px;line-height:16px">Your study buddy for Islam. AI, not a scholar.</div></div><span class="m" style="font-size:14px">New</span></div><div class="hr"></div>
<div style="padding:16px 20px"><div style="display:flex;justify-content:flex-end"><div style="border:1px solid #1F2023;background:#111214;border-radius:16px;padding:10px 14px">Which verses talk about patience?</div></div>
<div style="margin-top:14px">The Quran speaks about patience in many places. Here are two to start with.</div>{card(2,153,153)}<div style="height:48px"></div>{card(94,5,6)}
<div class="m" style="font-size:10px;letter-spacing:.4px;margin-top:10px">AI-generated · may be wrong</div></div></div>
<div style="position:absolute;left:0;right:0;bottom:0;background:#08090B;border-top:1px solid #1F2023;padding:8px 12px 26px"><div class="m" style="font-size:12px;padding-left:8px">3 questions left today</div><div class="row" style="gap:10px;margin-top:6px"><div class="m" style="flex:1;border:1px solid #3a3c41;border-radius:14px;padding:13px 16px">Ask a question…</div><div style="border:1px solid #1F2023;border-radius:22px;padding:8px 22px;font-size:14px;font-weight:500">Send</div></div></div>"""

prayer = f"""<div class="body" style="padding:14px 24px"><div class="top">PRAYER</div><div class="big" style="margin-top:22px">3 Rajab 1448 AH</div><div class="m" style="font-size:14px;margin-top:2px">Saturday, 12 December 2026</div>
<div style="font-size:14px;font-weight:500;margin:10px 0 16px">Bandung <span class="m" style="font-weight:400;margin-left:14px">Change</span></div>
<div class="photo" style="height:250px;{photo('hero_nabawi_dome')};background-position:center 40%"><div><div class="lab" style="color:#F2F3F5b3">Next Maghrib · 18.00</div><div class="count" style="margin-top:6px">00:47:26</div></div></div>
<div style="margin-top:10px">{"".join(f'<div class="row" style="padding:10px 0;border-bottom:1px solid #1F2023;{"color:#8CC2AC;font-weight:600" if n=="Asr" else "color:#9A9DA3" if n in ("Imsak","Sunrise") else ""}"><span><i style="display:inline-block;width:6px;height:6px;border-radius:3px;margin-right:12px;vertical-align:3px;background:{"#8CC2AC" if n=="Asr" else "none"}"></i>{n}</span><span>{t}</span></div>' for n,t in TIMES)}</div></div>{tabs("Prayer")}"""


def ayah(n, now=False):
    c = "#8CC2AC" if now else "#9A9DA3"
    return f"""<div style="padding:13px 0;min-height:{176 if now else 0}px;border-bottom:1px solid #1F2023"><div class="row"><span style="width:32px;height:32px;border-radius:50%;border:1px solid {'#8CC2AC' if now else '#1F2023'};background:#111214;display:grid;place-items:center;font-size:12px;color:{'#8CC2AC' if now else '#EDEEF0'}">{n}</span><span style="color:{c};display:flex">{icon('ic_pause' if now else 'ic_play', 20)}</span></div>
<div class="ar" style="font-size:26px;line-height:50px">{ar(94,n)}</div><div class="m">{en(94,n)}</div></div>"""


reader = f"""<div class="body" style="padding:0"><div class="row" style="padding:8px 20px 12px;font-size:14px;font-weight:500"><span>←&nbsp; Surahs</span><span>94. Ash-Sharh</span></div><div class="hr"></div>
<div style="padding:16px 20px"><div style="text-align:center"><div style="font-size:22px;line-height:28px">Ash-Sharh</div><div class="lab" style="margin-top:5px">Meccan · 8 verses</div>
<div class="ar" style="font-size:24px;line-height:44px;text-align:center;margin-top:12px">{BASMALAH}</div></div><div class="hr" style="margin-top:10px"></div>{ayah(1)}{ayah(2, True)}{ayah(3)}{ayah(4)}</div></div>
<div style="position:absolute;left:0;right:0;bottom:0;background:#08090B;border-top:1px solid #1F2023;padding:12px 20px 30px" class="row"><div><div style="font-size:14px;font-weight:500;line-height:20px">Ash-Sharh · verse 2</div><div class="m" style="font-size:12px;line-height:16px">Mishary Alafasy</div></div><div style="display:flex;gap:20px">{icon('ic_pause',24)}{icon('ic_stop',24)}</div></div>"""

home = f"""<div class="body"><div class="row" style="padding:2px 4px"><span class="top">SUNNA</span>{icon('ic_settings', 24)}</div>
<div class="photo" style="height:350px;margin-top:14px;{photo('hero_haram_night')}"><div><div class="lab" style="color:#F2F3F5b3">3 Rajab 1448 AH</div><div class="big" style="margin-top:6px">Saturday, 12 December 2026</div><div style="height:1px;background:#F2F3F52e;margin:18px 0 14px"></div><div class="lab" style="color:#F2F3F5b3">Next Maghrib · 18.00</div><div class="count" style="margin-top:6px">00:47:26</div></div></div>
<div class="panel row" style="margin-top:12px;justify-content:flex-start;gap:16px">{icon('ic_flame', 46, keep=True)}<div><div style="font-size:19px;font-weight:300;line-height:27px">12-day streak</div><div class="m" style="font-size:14px;line-height:20px">Quran read today</div></div></div>
<div class="panel" style="margin-top:12px"><div class="row"><span class="lab g">Today's verse</span><span class="m" style="font-size:10px">Patience</span></div><div class="ar" style="font-size:25px;line-height:50px;margin-top:6px">{ar(2,153)}</div></div></div>{FAB}{tabs("Home")}"""

tasbih = f"""<div class="body" style="padding:14px 24px"><div class="top">TASBIH</div><div style="margin-top:20px"><span class="chip on">33</span><span class="chip">99</span><span class="chip">Other</span></div></div>
<div style="position:absolute;left:0;right:0;top:285px;text-align:center"><div style="font-size:150px;line-height:160px;font-weight:200;letter-spacing:-4px">21</div><div class="lab g" style="margin-top:12px">Round 1 · 21/33</div><div class="m" style="font-size:14px;margin-top:26px">Tap anywhere to count</div></div>
<div class="row m" style="position:absolute;left:24px;right:24px;bottom:96px;font-size:14px"><span>Today: 21</span><span style="color:#EDEEF0">Reset</span></div>{tabs("Tasbih")}"""

q = "Be patient. Seeds grow in the dark."
P_VERSE = f"""<div class="pop" style="top:262px"><div class="lab g">Today's verse</div><div class="ar" style="font-size:34px;line-height:66px;margin-top:6px">{ar(2,153)}</div><div style="font-size:20px;line-height:29px;margin-top:10px">{en(2,153)}</div><div class="m" style="font-size:14px;margin-top:8px">QS. Al-Baqara 2:153</div></div>"""
P_QUOTE = f"""<div class="pop" style="top:118px;padding:30px 30px;text-align:center;font:700 38px/50px 'Noto Serif',Georgia,serif;letter-spacing:0">{q}</div>"""
P_CHAT = f"""<div class="pop" style="top:236px"><div class="lab g">QS. Al-Baqara 2:153</div><div class="ar" style="font-size:29px;line-height:54px;margin-top:4px">{ar(2,153)}</div><div class="m" style="font-size:16.5px;line-height:24px;margin-top:6px">{en(2,153)}</div><div class="m" style="font-size:13px;margin-top:8px">Open in Quran →</div></div>"""
P_PRAYER = f"""<div class="pop" style="top:204px"><div class="photo" style="height:266px;{photo('hero_nabawi_dome')};background-position:center 38%"><div><div class="lab" style="color:#F2F3F5c0;font-size:12px">Next Maghrib · 18.00</div><div class="count" style="margin-top:8px;font-size:74px;line-height:78px">00:47:26</div></div></div></div>"""
P_QURAN = f"""<div class="pop" style="top:366px"><div class="row"><span style="width:34px;height:34px;border-radius:50%;border:1px solid #8CC2AC;display:grid;place-items:center;font-size:13px" class="g">2</span><span class="g" style="display:flex">{icon('ic_pause', 24)}</span></div><div class="ar" style="font-size:36px;line-height:62px">{ar(94,2)}</div><div style="font-size:18px">{en(94,2)}</div></div>"""
P_STREAK = f"""<div class="pop row" style="top:456px;justify-content:flex-start;gap:20px;padding:24px 28px">{icon('ic_flame', 66, keep=True)}<div><div style="font-size:29px;font-weight:400;line-height:38px">12-day streak</div><div class="m" style="font-size:17px">Quran read today</div></div></div>"""

SLIDES = [  # file, photo behind, headline, second line in emerald, small line, screen, card lifted out of the phone
    ("1-cover", "hero_haram_night", "", "", "", "", ""),
    ("2-verse", "hero_nabawi_umbrella", "One verse every time", "you open your phone", "Right on your home screen.", verse_widget, P_VERSE),
    ("3-reminder", "hero_kaaba_arch", "For the days", "that feel heavy", "Gentle reminders, right when you need them.", quote_widget, P_QUOTE),
    ("4-ai", "hero_nabawi_umbrella", "Got a question?", "Just ask", "SUNNA AI points you to the verse.", chat, P_CHAT),
    ("5-prayer", "hero_kaaba_arch", "Never lose track", "of prayer", "Times, countdown and a gentle alert.", prayer, P_PRAYER),
    ("6-quran", "hero_nabawi_umbrella", "Read it.", "Hear it", "All 114 surahs, with recitation.", reader, P_QURAN),
    ("7-streak", "hero_kaaba_arch", "Small steps,", "every day", "Read daily and keep your flame alive.", home, P_STREAK),
    ("8-tasbih", "hero_nabawi_umbrella", "Dhikr,", "one tap away", "No beads needed.", tasbih, ""),
]
COVER = f"""<div class="cover" style="top:600px"><img src="{(ROOT / 'store/graphics/icon-512.png').as_uri()}" style="width:330px;height:330px;border-radius:78px;box-shadow:0 0 0 2px #EDEEF026,0 30px 80px #000c"></div>
<div class="cover" style="top:990px;font-size:118px;line-height:130px;font-weight:500;letter-spacing:30px;padding-left:30px">SUNNA</div>
<div class="cover g" style="top:1140px;font-size:46px;line-height:60px">Your day, a little closer to Allah</div>
<div class="cover" style="top:1240px;font-size:42px;line-height:56px;font-weight:500">Verse <span class="g">·</span> Prayer <span class="g">·</span> Quran <span class="g">·</span> Tasbih</div>"""


def render(slide):
    name, bg, title, accent, sub, screen, pop = slide
    html = f'<!doctype html><meta charset="utf-8"><style>{CSS}</style><body><div class="bg" style="{photo(bg)}"></div>'
    html += f'<h1>{title}\n<em>{accent}</em></h1><div class="sub">{sub}</div><div class="phone"><div class="key" style="top:170px;height:84px"></div><div class="key" style="top:282px;height:50px"></div><div class="scr">{screen}{STATUS}</div>{pop}</div>' if screen else COVER
    with tempfile.TemporaryDirectory(ignore_cleanup_errors=True) as t:
        page = Path(t) / "p.html"; page.write_text(html, encoding="utf-8")
        subprocess.run([CHROME, "--headless=new", "--disable-gpu", "--hide-scrollbars", "--allow-file-access-from-files", f"--user-data-dir={t}/c", "--window-size=1080,1920",
                        "--virtual-time-budget=3000", f"--screenshot={out / (name + '.png')}", page.as_uri()], check=True, capture_output=True, timeout=50)


if __name__ == "__main__":
    with ThreadPoolExecutor(3) as ex:
        list(ex.map(render, SLIDES))
