#!/usr/bin/env python3
"""Generate an original demo mod pack (procedural cat sprites + TTS voices).

Usage: python3 tools/make_demo_pack.py packs/demo-neko
Requires Pillow; macOS say/afconvert are used for voice clips when available.
"""
import math
import os
import shutil
import subprocess
import sys
import tempfile
from PIL import Image, ImageDraw

OUT = sys.argv[1] if len(sys.argv) > 1 else "packs/demo-neko"
ASSETS = os.path.join(OUT)
if os.path.isdir(ASSETS):
    shutil.rmtree(ASSETS)
os.makedirs(ASSETS, exist_ok=True)

S = 2
W, H = 256 * S, 366 * S

ROWS = [
    # name, frames, ms, voice, label, cues
    ("rest", 4, 1400, 0, "待机", []),
    ("entry", 6, 1800, 0, "打个招呼", []),
    ("oil", 6, 2200, 1, "吃小鱼干", [(0, "咕噜咕噜，小鱼干真香～")]),
    ("read", 6, 1800, 0, "看窗外", []),
    ("yawn", 6, 1800, 0, "打哈欠", []),
    ("look", 6, 1800, 0, "东张西望", []),
    ("hat", 6, 1800, 0, "晃晃耳朵", []),
    ("sleep", 6, 2200, 0, "打盹", []),
    ("kang", 6, 2000, 1, "跳上桌子", [(0, "喵～跳上来陪你啦。")]),
    ("laugh", 6, 2000, 1, "开心打滚", [(0, "嘿嘿嘿，和你待着真开心。")]),
    ("exit", 6, 1600, 0, "拜拜", []),
    ("talk", 6, 2400, 1, "问候", [(0, "你好呀，今天也辛苦啦。")]),
    ("talk", 6, 2600, 1, "关心", [(0, "记得喝口水，休息一下眼睛。")]),
    ("talk", 6, 2400, 1, "鼓励", [(0, "别着急，慢慢来就会做好。")]),
    ("talk", 6, 2200, 1, "打气", [(0, "摸摸头，给你加个油！")]),
]

MASKED = {"entry", "tea", "oil", "combo", "eat1", "eat6", "eat7", "kang", "exit"}


def ell(d, box, **kw):
    d.ellipse(tuple(int(v * S) for v in box), **kw)


def poly(d, pts, **kw):
    d.polygon([(int(x * S), int(y * S)) for x, y in pts], **kw)


def line(d, pts, width=3, **kw):
    d.line([(int(x * S), int(y * S)) for x, y in pts], width=int(width * S), **kw)


def draw_cat(style, kind, frame, total):
    img = Image.new("RGBA", (W, H), (0, 0, 0, 0))
    d = ImageDraw.Draw(img)
    t = 2 * math.pi * (frame / max(1, total))
    base = (247, 163, 79, 255) if style < 2 else (150, 163, 186, 255)
    dark = tuple(int(c * 0.62) for c in base[:3]) + (255,)
    light = (255, 236, 210, 255) if style < 2 else (228, 234, 246, 255)
    pink = (250, 150, 160, 255)

    amp = 2.0
    if kind in ("laugh", "kang"):
        amp = 7.0
    elif kind in ("sleep", "rest"):
        amp = 1.2
    if kind == "exit":
        amp = 1.0
    bob = math.sin(t) * amp
    if kind == "kang":
        bob -= 26 - 8 * math.sin(t)
    tail = math.sin(t) * 14

    # ground shadow
    ell(d, (58, 338, 198, 360), fill=(0, 0, 0, 36))

    # tail
    line(d, [(178, 308 + bob * 0.3), (218 + tail * 0.4, 280), (226 + tail, 240 - bob * 0.2)], width=14, fill=base, joint="curve")
    line(d, [(226 + tail, 240 - bob * 0.2), (214 + tail, 214 - bob * 0.3)], width=14, fill=base)

    # body
    ell(d, (66, 206 + bob, 190, 352 + bob), fill=base)
    ell(d, (92, 240 + bob, 164, 336 + bob), fill=light)

    # ears
    twitch = math.sin(t * 2) * 3 if kind == "hat" else 0
    poly(d, [(70, 154 + bob), (76, 102 + bob - twitch), (112, 130 + bob)], fill=base)
    poly(d, [(186, 154 + bob), (180, 102 + bob + twitch), (144, 130 + bob)], fill=base)
    poly(d, [(80, 146 + bob), (84, 114 + bob - twitch), (104, 132 + bob)], fill=pink)
    poly(d, [(176, 146 + bob), (172, 114 + bob + twitch), (152, 132 + bob)], fill=pink)

    # head
    ell(d, (62, 118 + bob, 194, 258 + bob), fill=base)
    ell(d, (96, 196 + bob, 160, 244 + bob), fill=light)

    # stripes
    line(d, [(110, 126 + bob), (118, 142 + bob)], width=4, fill=dark)
    line(d, [(128, 122 + bob), (128, 140 + bob)], width=4, fill=dark)
    line(d, [(146, 126 + bob), (138, 142 + bob)], width=4, fill=dark)

    eye_y = 172 + bob
    if kind in ("sleep",) or (kind == "rest" and frame % 4 == 3) or (kind == "yawn" and frame >= 3):
        line(d, [(94, eye_y), (112, eye_y)], width=4, fill=dark)
        line(d, [(144, eye_y), (162, eye_y)], width=4, fill=dark)
    else:
        ell(d, (94, eye_y - 9, 114, eye_y + 9), fill=(255, 255, 255, 255))
        ell(d, (142, eye_y - 9, 162, eye_y + 9), fill=(255, 255, 255, 255))
        px = 2 if kind == "look" else 0
        if kind == "look":
            px = 4 * math.sin(t)
        ell(d, (102 + px, eye_y - 5, 111 + px, eye_y + 5), fill=(40, 34, 30, 255))
        ell(d, (150 + px, eye_y - 5, 159 + px, eye_y + 5), fill=(40, 34, 30, 255))

    # glasses for odd styles
    if style % 2 == 1:
        for cx in (104, 152):
            ell(d, (cx - 20, eye_y - 18, cx + 20, eye_y + 18), outline=(50, 50, 60, 255), width=3 * S)
        line(d, [(124, eye_y), (132, eye_y)], width=3, fill=(50, 50, 60, 255))

    # nose + mouth
    poly(d, [(123, 196 + bob), (133, 196 + bob), (128, 203 + bob)], fill=pink)
    if kind == "yawn" and 2 <= frame <= 5:
        ell(d, (114, 204 + bob, 142, 226 + bob), fill=(120, 60, 70, 255))
    elif kind == "laugh":
        d.arc((108 * S, (200 + bob) * S, 148 * S, (232 + bob) * S), 0, 180, fill=dark, width=3 * S)
    else:
        d.arc((114 * S, (198 + bob) * S, 128 * S, (214 + bob) * S), 0, 180, fill=dark, width=3 * S)
        d.arc((128 * S, (198 + bob) * S, 142 * S, (214 + bob) * S), 0, 180, fill=dark, width=3 * S)

    # whiskers
    for dy in (-4, 4):
        line(d, [(78, 196 + bob + dy), (100, 200 + bob + dy)], width=2, fill=(90, 80, 75, 255))
        line(d, [(178, 196 + bob + dy), (156, 200 + bob + dy)], width=2, fill=(90, 80, 75, 255))

    # blush
    ell(d, (82, 184 + bob, 104, 198 + bob), fill=(255, 170, 170, 120))
    ell(d, (152, 184 + bob, 174, 198 + bob), fill=(255, 170, 170, 120))

    # pose accents
    if kind == "oil":
        ell(d, (104, 250 + bob, 152, 276 + bob), fill=(190, 210, 235, 255))
        poly(d, [(104, 262 + bob), (86, 276 + bob), (104, 282 + bob)], fill=(190, 210, 235, 255))
        ell(d, (124, 256 + bob, 130, 262 + bob), fill=(40, 40, 50, 255))
    if kind == "sleep":
        for i in range(3):
            x = 176 + i * 16
            y = 90 - i * 16 - (frame % 3) * 8
            line(d, [(x, y), (x + 10, y), (x, y + 12), (x + 10, y + 12)], width=2, fill=(110, 110, 140, 255))
    if kind == "laugh":
        for i in range(4):
            ang = t + i * math.pi / 2
            cx, cy = 128 + 92 * math.cos(ang), 160 + 70 * math.sin(ang)
            line(d, [(cx - 5, cy - 5), (cx + 5, cy + 5)], width=3, fill=(255, 205, 80, 255))
            line(d, [(cx - 5, cy + 5), (cx + 5, cy - 5)], width=3, fill=(255, 205, 80, 255))
    if kind == "entry":
        wave = math.sin(t) * 10
        line(d, [(182, 236 + bob), (204 + wave, 204 + bob)], width=10, fill=base)
    if kind == "read":
        ell(d, (84, 248 + bob, 100, 264 + bob), fill=base)
        ell(d, (156, 248 + bob, 172, 264 + bob), fill=base)

    return img.resize((256, 366), Image.LANCZOS)


def make_voice(text, path):
    if not shutil.which("say") or not shutil.which("afconvert"):
        return False
    with tempfile.TemporaryDirectory() as td:
        aiff = os.path.join(td, "v.aiff")
        try:
            subprocess.run(["say", "-v", "Tingting", "-o", aiff, text], check=True, capture_output=True)
            subprocess.run(["afconvert", "-f", "WAVE", "-d", "LEI16@24000", "-c", "1", aiff, path], check=True, capture_output=True)
            return True
        except Exception:
            return False


styles = 4
with open(os.path.join(ASSETS, "index"), "w", encoding="utf-8") as fh:
    for idx, (name, frames, ms, voice, label, cues) in enumerate(ROWS):
        variants = styles if name not in MASKED else 2
        for style in range(variants):
            for fr in range(frames):
                key = f"s{style}{name}_{fr}"
                draw_cat(style, name, fr, frames).save(os.path.join(ASSETS, key), format="PNG")
        cols = [name, str(frames), str(ms), str(voice), label]
        for t, text in cues:
            cols.append(f"{t}:{text}")
        fh.write("\t".join(cols) + "\n")
        if voice == 1 and cues:
            ok = make_voice(cues[0][1], os.path.join(ASSETS, f"v{idx}"))
            if not ok:
                print(f"warning: TTS unavailable for row {idx}", file=sys.stderr)

with open(os.path.join(ASSETS, "mod.properties"), "w", encoding="utf-8") as fh:
    fh.write("""# 示例换皮包：原创"小橘猫"立绘 + 新台词 + macOS TTS 语音
app.title=小橘桌宠
app.version=1.0.0
app.site=https://github.com/JokerAlger/LiuShi-Pet
app.about=原创示例换皮包：小橘猫陪你摸鱼。\\n\\n素材由 tools/make_demo_pack.py 程序绘制，可自由替换修改。\\n原版柳师桌宠：作者 Sovane，形象来源 柳老丝。
app.authorName=原作者 @Sovane
app.characterName=原形象 柳老丝
app.prefsNode=com.example.xiaoju
skins.names=小橘 · 原版,小橘 · 眼镜,灰灰 · 原版,灰灰 · 眼镜
menu.groups=2-9:动作;11-14:语录
idle.sequence=2,3,4,5,6,7
tap.kang.chance=0.18
tap.kang.id=8
tap.short.pool=11-14
tap.belly.sequence=2,2,2
tap.triple.id=9
tts.enabled=true
""")

print(f"demo pack generated at {OUT}: {len(os.listdir(ASSETS))} files")
