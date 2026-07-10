#!/usr/bin/env python3
"""generate_logo.py — Maharashtra-map "Ai प्रशासन" launcher icons + splash.

Design: white Maharashtra map on an orange gradient, with "Ai" (small, bold,
orange) centered on the map and "प्रशासन" (Marathi) just below it.

Map source: scripts/maharashtra.svg  (Wikimedia "Maharashtra outline shape.svg",
CC BY-SA 4.0, by Planemad / Datameet Maps), detailed outline filled white.

Outputs:
  res/mipmap-*/ic_launcher.png + ic_launcher_round.png   (all densities)
  res/drawable-nodpi/splash_logo.png                     (map+text, transparent bg)
  playstore_icon.png                                     (512x512, project root)
"""
import os, re, sys, math
sys.stdout.reconfigure(encoding="utf-8")
import numpy as np
from PIL import Image, ImageDraw, ImageFont

SCRIPT_DIR  = os.path.dirname(os.path.abspath(__file__))
PROJECT_DIR = os.path.dirname(SCRIPT_DIR)
RES_DIR     = os.path.join(PROJECT_DIR, "app", "src", "main", "res")
SVG_PATH    = os.path.join(SCRIPT_DIR, "maharashtra.svg")

FONT_BOLD  = r"C:\Windows\Fonts\arialbd.ttf"
FONT_HINDI = r"C:\Windows\Fonts\Nirmala.ttc"

ORANGE_TEXT = (255, 106, 0, 255)
G_TOP, G_BOT = 0x8C, 0x55          # gradient green channel (R=255, B=0)
PAD          = 0.80                # map fraction of canvas
AI_BASE_F    = 0.48                # "Ai" baseline as fraction of map height
MR_BASE_F    = 0.62                # "प्रशासन" baseline fraction

MIPMAP_SIZES = {
    "mipmap-mdpi": 48, "mipmap-hdpi": 72, "mipmap-xhdpi": 96,
    "mipmap-xxhdpi": 144, "mipmap-xxxhdpi": 192,
}


def load_map_points():
    svg = open(SVG_PATH, "r", encoding="utf-8").read()
    d = re.findall(r'<path[^>]*\bd="([^"]+)"', svg)[1]   # detailed outline
    nums = re.findall(r'(-?\d+\.?\d*)[, ](-?\d+\.?\d*)', d)
    return [(float(x), float(y)) for x, y in nums]

PTS = load_map_points()

# Correctly-shaped "प्रशासन" — rendered by Windows/.NET (PIL cannot shape
# Devanagari conjuncts). White text on transparent; tinted per use below.
_PRASHASAN_PATH = os.path.join(SCRIPT_DIR, "prashasan_text.png")


def _load_prashasan():
    im = Image.open(_PRASHASAN_PATH).convert("RGBA")
    bbox = im.getbbox()
    return im.crop(bbox) if bbox else im


PRASHASAN = _load_prashasan()


def tinted(src, color):
    """Recolor the white text image to `color`, keeping its alpha."""
    solid = Image.new("RGBA", src.size, color)
    solid.putalpha(src.split()[3])
    return solid


def gradient_bg(S):
    x = np.linspace(0, 1, S, dtype=np.float32)
    y = np.linspace(0, 1, S, dtype=np.float32)
    xx, yy = np.meshgrid(x, y)
    t = (xx + yy) / 2
    r = np.full((S, S), 255, np.uint8)
    g = (G_TOP * (1 - t) + G_BOT * t).astype(np.uint8)
    b = np.zeros((S, S), np.uint8)
    a = np.full((S, S), 255, np.uint8)
    return Image.fromarray(np.stack([r, g, b, a], -1))


def scaled_poly(S):
    xs = [p[0] for p in PTS]; ys = [p[1] for p in PTS]
    minx, maxx, miny, maxy = min(xs), max(xs), min(ys), max(ys)
    sc = min(S * PAD / (maxx - minx), S * PAD / (maxy - miny))
    ox = (S - (maxx - minx) * sc) / 2 - minx * sc
    oy = (S - (maxy - miny) * sc) / 2 - miny * sc
    poly = [(px * sc + ox, py * sc + oy) for px, py in PTS]
    return poly, (oy + miny * sc, oy + maxy * sc)


def span(mask, y):
    if y < 0 or y >= mask.shape[0]:
        return None
    cols = np.where(mask[y] > 128)[0]
    return None if len(cols) == 0 else (int(cols.min()), int(cols.max()))


def draw_text_on_map(img, mask, S, ytop, ybot):
    dr = ImageDraw.Draw(img)
    H = ybot - ytop

    # center axis from the प्रशासन row (more constrained)
    mr_base = int(ytop + H * MR_BASE_F)
    s1 = span(mask, mr_base); s2 = span(mask, int(mr_base - H * 0.06))
    if not (s1 and s2):
        return
    L = max(s1[0], s2[0]); R = min(s1[1], s2[1])
    CX = (L + R) / 2; availW = R - L

    # "Ai" — small, centered
    ai_base = int(ytop + H * AI_BASE_F)
    sizeA = max(6, int(H * 0.20))
    sizei = max(4, int(sizeA * 0.60))
    fA = ImageFont.truetype(FONT_BOLD, sizeA)
    fi = ImageFont.truetype(FONT_BOLD, sizei)
    wA = fA.getlength("A"); wi = fi.getlength("i")
    sx = CX - (wA + wi) / 2
    dr.text((sx, ai_base), "A", fill=ORANGE_TEXT, font=fA, anchor="ls")
    dr.text((sx + wA, ai_base), "i", fill=ORANGE_TEXT, font=fi, anchor="ls")

    # "प्रशासन" — pre-shaped image (PIL can't render Devanagari conjuncts),
    # tinted orange, scaled to fit the white map width, centered.
    ratio = PRASHASAN.height / PRASHASAN.width
    max_h = int(H * 0.16)
    tw = int(availW * 0.90)
    th = int(tw * ratio)
    if th > max_h:
        th = max_h
        tw = int(max_h / ratio)
    txt = tinted(PRASHASAN, ORANGE_TEXT).resize((max(1, tw), max(1, th)), Image.LANCZOS)
    cy = int(ytop + H * 0.63)
    img.paste(txt, (int(CX - tw / 2), int(cy - th / 2)), txt)


def compose(S, with_bg=True, rounded=True):
    """Return RGBA logo at size S. with_bg=False → transparent (map+text only)."""
    poly, (ytop, ybot) = scaled_poly(S)
    mimg = Image.new("L", (S, S), 0)
    ImageDraw.Draw(mimg).polygon(poly, fill=255)
    mask = np.array(mimg)

    if with_bg:
        img = gradient_bg(S)
    else:
        img = Image.new("RGBA", (S, S), (0, 0, 0, 0))

    sil = Image.new("RGBA", (S, S), (0, 0, 0, 0))
    ImageDraw.Draw(sil).polygon(poly, fill=(255, 255, 255, 255))
    img = Image.alpha_composite(img, sil)

    draw_text_on_map(img, mask, S, ytop, ybot)

    if with_bg and rounded:
        m = Image.new("L", (S, S), 0)
        ImageDraw.Draw(m).rounded_rectangle([0, 0, S - 1, S - 1],
                                            radius=int(S * 0.16), fill=255)
        img.putalpha(m)
    return img


def circular(img, S):
    out = img.copy()
    m = Image.new("L", (S, S), 0)
    ImageDraw.Draw(m).ellipse([0, 0, S - 1, S - 1], fill=255)
    out.putalpha(m)
    return out


def main():
    print("🗺️  Generating Maharashtra-map Ai प्रशासन logo …\n")

    for density, px in MIPMAP_SIZES.items():
        out = os.path.join(RES_DIR, density)
        os.makedirs(out, exist_ok=True)
        icon = compose(px, with_bg=True, rounded=True)
        icon.save(os.path.join(out, "ic_launcher.png"))
        circular(compose(px, with_bg=True, rounded=False), px).save(
            os.path.join(out, "ic_launcher_round.png"))
        print(f"   ✓  {density}  ({px}×{px})")

    # Splash: map + text on transparent (sits on splash's orange background)
    nodpi = os.path.join(RES_DIR, "drawable-nodpi")
    os.makedirs(nodpi, exist_ok=True)
    compose(512, with_bg=False).save(os.path.join(nodpi, "splash_logo.png"))
    print("   ✓  drawable-nodpi/splash_logo.png  (transparent)")

    # Play Store icon
    ps = os.path.join(PROJECT_DIR, "playstore_icon.png")
    compose(512, with_bg=True, rounded=True).save(ps)
    print(f"   ✓  playstore_icon.png  (512×512)")

    print("\n✅  Done.")


if __name__ == "__main__":
    main()
