"""生成 house_mag 的启动图标（自适应图标前景 / 背景 / 传统 mipmap / 商店大图）。

用法：
    python tools/generate_icon.py preview   # 生成候选方案对比图 tools/preview.png
    python tools/generate_icon.py final     # 写入 app/src/main/res 与 dist 资源

设计说明：teal 渐变底色 + 房屋剪影 + 「¥」符号；房屋 = 房产与房间管理，
¥ = 收租与账单，两笔形状，48px 下仍然可辨。
"""

import os
import sys

import numpy as np
from PIL import Image, ImageDraw, ImageFilter, ImageFont

BASE = 108          # 自适应图标逻辑尺寸（dp）
SS = 8              # 超采样倍数
CANVAS = BASE * SS

WHITE = (255, 255, 255)
TEAL_LIGHT = (18, 160, 150)
TEAL_DEEP = (8, 82, 78)
AMBER = (245, 158, 11)
AMBER_DEEP = (176, 78, 9)

FONT_BOLD = r"C:\Windows\Fonts\segoeuib.ttf"
FONT_UI = r"C:\Windows\Fonts\msyh.ttc"

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
RES = os.path.join(ROOT, "app", "src", "main", "res")


# --------------------------------------------------------------------------- 基础工具
def u(v):
    """把 108 空间的坐标换算成超采样像素。"""
    return v * SS


def linear_gradient(size, c1, c2):
    """左上到右下的线性渐变。"""
    t = np.linspace(0, 1, size)[:, None]
    t = (t + np.linspace(0, 1, size)[None, :]) / 2
    t = t[..., None]
    arr = np.array(c1, float) * (1 - t) + np.array(c2, float) * t
    return Image.fromarray(arr.astype(np.uint8), "RGB")


def round_corners(mask, radius_dp):
    """用高斯模糊 + 阈值把直角统一磨成圆角。"""
    r = u(radius_dp)
    blurred = mask.filter(ImageFilter.GaussianBlur(r))
    return blurred.point(lambda v: 255 if v > 128 else 0)


def blank():
    return Image.new("L", (CANVAS, CANVAS), 0)


def at(x, y, scale=1.0):
    """108 空间坐标 -> 超采样像素坐标。"""
    return (CANVAS / 2 + (x - 54) * SS * scale,
            CANVAS / 2 + (y - 54) * SS * scale)


# --------------------------------------------------------------------------- 图形
ROOF_LINE = 54.5        # 屋顶与房体的分界线
# 整个图形必须落在自适应图标 72dp 视口的安全圆（半径约 34dp）内，
# 否则圆形遮罩的启动器会把房屋下方的两个角切掉。
PENTAGON = [(29.5, 81.5), (29.5, 53.5), (54, 22.5), (78.5, 53.5), (78.5, 81.5)]


def roof_mask(scale=1.0):
    m = blank()
    d = ImageDraw.Draw(m)
    d.polygon([at(x, y, scale) for x, y in PENTAGON], fill=255)
    return round_corners(m, 3.4 * scale)


def body_mask(scale=1.0):
    m = blank()
    d = ImageDraw.Draw(m)
    d.rounded_rectangle(list(at(31, 48, scale)) + list(at(77, 82, scale)),
                        radius=int(u(8) * scale), fill=255)
    return m


def house_mask(scale=1.0):
    """房屋剪影：五边形（屋顶 + 房体），四角统一磨圆。"""
    return roof_mask(scale)


def halves(scale=1.0):
    """把房屋按 ROOF_LINE 切成屋顶 / 房体两块，保证拼缝严丝合缝。"""
    full = house_mask(scale)
    cut = blank()
    ImageDraw.Draw(cut).rectangle(
        [0, at(0, ROOF_LINE, scale)[1], CANVAS, CANVAS], fill=255)
    roof = knockout(full, cut)     # 分界线上方 = 屋顶
    body = knockout(full, roof)    # 分界线下方 = 房体
    return roof, body


def yuan_mask(scale=1.0, height_dp=19.0, center=(54, 67.5)):
    """用字体渲染「¥」，返回 L 蒙版。"""
    m = blank()
    d = ImageDraw.Draw(m)
    px = int(u(height_dp) * scale)
    font = ImageFont.truetype(FONT_BOLD, px)
    cx, cy = at(center[0], center[1], scale)
    d.text((cx, cy), "¥", font=font, fill=255, anchor="mm")
    return m


def knockout(base, cut):
    return Image.composite(blank(), base, cut)


def filled(mask, color):
    img = Image.new("RGBA", (CANVAS, CANVAS), color + (255,))
    img.putalpha(mask)
    return img


# --------------------------------------------------------------------------- 合成
def radial_glow(size, center=(54, 50), radius_dp=58, alpha=26):
    """中心柔光，给纯色底加一点层次。"""
    yy, xx = np.mgrid[0:size, 0:size]
    cx, cy = center[0] * SS, center[1] * SS
    dist = np.sqrt((xx - cx) ** 2 + (yy - cy) ** 2) / (radius_dp * SS)
    a = np.clip(1 - dist, 0, 1) ** 1.6 * alpha
    layer = np.zeros((size, size, 4), np.uint8)
    layer[..., :3] = 255
    layer[..., 3] = a.astype(np.uint8)
    return Image.fromarray(layer, "RGBA")


def compose(variant, scale=1.0, bg_radius=None, glow=False):
    """返回 RGBA 图（CANVAS 大小）。bg_radius 为 None 时背景满幅。"""
    bg = linear_gradient(CANVAS, TEAL_LIGHT, TEAL_DEEP).convert("RGBA")
    if glow:
        bg = Image.alpha_composite(bg, radial_glow(CANVAS))
    if bg_radius is not None:
        shape = blank()
        ImageDraw.Draw(shape).rounded_rectangle(
            [0, 0, CANVAS - 1, CANVAS - 1], radius=int(u(bg_radius)), fill=255)
        bg.putalpha(shape)

    yuan = yuan_mask(scale=scale)

    if variant == "hole":
        fg = filled(knockout(house_mask(scale), yuan), WHITE)
    elif variant == "amber":
        fg = Image.alpha_composite(filled(house_mask(scale), WHITE),
                                   filled(yuan, AMBER))
    elif variant == "gold_roof":
        roof, body = halves(scale)
        fg = Image.alpha_composite(filled(roof, AMBER),
                                   filled(knockout(body, yuan), WHITE))
    else:
        raise ValueError(variant)

    return Image.alpha_composite(bg, fg)


def circle_mask_img(size):
    m = Image.new("L", (size, size), 0)
    ImageDraw.Draw(m).ellipse([0, 0, size - 1, size - 1], fill=255)
    return m


def squircle_mask_img(size, radius_ratio=0.23):
    m = Image.new("L", (size, size), 0)
    ImageDraw.Draw(m).rounded_rectangle(
        [0, 0, size - 1, size - 1], radius=int(size * radius_ratio), fill=255)
    return m


def _clip(img, mask):
    img = img.copy()
    img.putalpha(Image.composite(img.getchannel("A"),
                                 Image.new("L", img.size, 0), mask))
    return img


def adaptive_tile(img, size, shape="squircle"):
    """模拟真机：只显示 108dp 中间 72dp 的范围并按遮罩裁形。"""
    big = img.resize((int(size * 108 / 72), int(size * 108 / 72)), Image.LANCZOS)
    off = (big.width - size) // 2
    tile = big.crop((off, off, off + size, off + size))
    mask = squircle_mask_img(size) if shape == "squircle" else circle_mask_img(size)
    return _clip(tile, mask)


def legacy_tile(img, size):
    return _clip(img.resize((size, size), Image.LANCZOS), squircle_mask_img(size))


# --------------------------------------------------------------------------- 预览
def preview():
    variants = ["hole", "amber", "gold_roof"]
    tile = 260
    pad = 30
    sheet = Image.new("RGB", (len(variants) * (tile + pad) + pad, 1080),
                      (240, 243, 245))
    d = ImageDraw.Draw(sheet)
    try:
        label = ImageFont.truetype(FONT_UI, 22)
        tiny = ImageFont.truetype(FONT_UI, 14)
    except OSError:
        label = tiny = ImageFont.load_default()

    for i, v in enumerate(variants):
        master = compose(v)
        x = pad + i * (tile + pad)

        def put(img, px, py):
            sheet.paste(img, (px, py), img)

        put(adaptive_tile(master, tile, "squircle"), x, pad)
        d.text((x + tile / 2, pad + tile + 8), v + " · 圆角遮罩", fill=(35, 45, 55),
               font=label, anchor="ma")
        put(adaptive_tile(master, tile, "circle"), x, pad + tile + 40)
        d.text((x + tile / 2, pad + tile + 40 + tile + 8), "圆形遮罩", fill=(35, 45, 55),
               font=label, anchor="ma")

        put(legacy_tile(compose(v, scale=1.16, bg_radius=24), 96), x, pad + 2 * (tile + 40))
        put(legacy_tile(compose(v, scale=1.16, bg_radius=24), 48),
            x + 110, pad + 2 * (tile + 40) + 48)
        d.text((x, pad + 2 * (tile + 40) + 104), "96px / 48px 旧版图标",
               fill=(35, 45, 55), font=tiny, anchor="la")

    os.makedirs(os.path.join(ROOT, "tools"), exist_ok=True)
    out = os.path.join(ROOT, "tools", "preview.png")
    sheet.save(out)
    print("preview ->", out)


# --------------------------------------------------------------------------- 输出
DENSITIES = {"mdpi": 1.0, "hdpi": 1.5, "xhdpi": 2.0, "xxhdpi": 3.0, "xxxhdpi": 4.0}

BACKGROUND_XML = """<?xml version="1.0" encoding="utf-8"?>
<!-- 由 tools/generate_icon.py 生成，请勿手改 -->
<vector xmlns:android="http://schemas.android.com/apk/res/android"
    xmlns:aapt="http://schemas.android.com/aapt"
    android:width="108dp"
    android:height="108dp"
    android:viewportWidth="108"
    android:viewportHeight="108">

    <!-- 主底色：左上亮 teal -> 右下深 teal -->
    <path android:pathData="M0,0h108v108H0z">
        <aapt:attr name="android:fillColor">
            <gradient
                android:type="linear"
                android:startX="0"
                android:startY="0"
                android:endX="108"
                android:endY="108">
                <item android:color="#FF12A096" android:offset="0" />
                <item android:color="#FF08524E" android:offset="1" />
            </gradient>
        </aapt:attr>
    </path>

    <!-- 中心柔光 -->
    <path android:pathData="M0,0h108v108H0z">
        <aapt:attr name="android:fillColor">
            <gradient
                android:type="radial"
                android:centerX="54"
                android:centerY="50"
                android:gradientRadius="58">
                <item android:color="#1AFFFFFF" android:offset="0" />
                <item android:color="#00FFFFFF" android:offset="1" />
            </gradient>
        </aapt:attr>
    </path>
</vector>
"""


def write(path, img):
    os.makedirs(os.path.dirname(path), exist_ok=True)
    img.save(path)


def final():
    # 1. 背景（矢量渐变）
    with open(os.path.join(RES, "drawable", "ic_launcher_background.xml"), "w",
              encoding="utf-8", newline="\n") as f:
        f.write(BACKGROUND_XML)

    # 2. 自适应图标前景：只导出白色房屋 + ¥ 挖空，透明底
    yuan = yuan_mask()
    fg = filled(knockout(house_mask(), yuan), WHITE)

    for dpi, factor in DENSITIES.items():
        folder = os.path.join(RES, "mipmap-" + dpi)
        # 旧的 webp 图标先删掉，避免同名资源冲突
        for old in ("ic_launcher.webp", "ic_launcher_round.webp"):
            p = os.path.join(folder, old)
            if os.path.exists(p):
                os.remove(p)

        side = int(round(108 * factor))
        write(os.path.join(folder, "ic_launcher_foreground.png"),
              fg.resize((side, side), Image.LANCZOS))

        legacy = int(round(48 * factor))
        square = legacy_tile(compose("hole", scale=1.16, bg_radius=24, glow=True),
                             legacy)
        write(os.path.join(folder, "ic_launcher.png"), square)

        rounded = compose("hole", scale=1.06, glow=True)
        rounded = rounded.resize((legacy, legacy), Image.LANCZOS)
        write(os.path.join(folder, "ic_launcher_round.png"),
              _clip(rounded, circle_mask_img(legacy)))

    # 3. 商店大图
    store = to_store(compose("hole", scale=1.06, bg_radius=24, glow=True), 512)
    write(os.path.join(ROOT, "dist", "ic_launcher-512.png"), store)

    print("icons written to", RES)


def to_store(img, size):
    return _clip(img.resize((size, size), Image.LANCZOS), squircle_mask_img(size))


if __name__ == "__main__":
    cmd = sys.argv[1] if len(sys.argv) > 1 else "preview"
    if cmd == "preview":
        preview()
    elif cmd == "final":
        final()
    else:
        raise SystemExit("unknown command: " + cmd)
