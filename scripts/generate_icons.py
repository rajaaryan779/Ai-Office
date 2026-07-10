#!/usr/bin/env python3
"""generate_icons.py — Ai प्रशासन Android launcher icons"""
import sys, os, math
sys.stdout.reconfigure(encoding="utf-8")

from PIL import Image, ImageDraw, ImageFont

try:
    import numpy as np
    def gradient_bg(size):
        x = np.linspace(0, 1, size, dtype=np.float32)
        y = np.linspace(0, 1, size, dtype=np.float32)
        xx, yy = np.meshgrid(x, y)
        t = (xx + yy) / 2
        r = np.full((size, size), 255, dtype=np.uint8)
        g = (0x8C * (1 - t) + 0x55 * t).astype(np.uint8)
        b = np.zeros((size, size), dtype=np.uint8)
        a = np.full((size, size), 255, dtype=np.uint8)
        return Image.fromarray(np.stack([r, g, b, a], axis=-1), 'RGBA')
except ImportError:
    def gradient_bg(size):
        img = Image.new("RGBA", (size, size))
        data = []
        for y in range(size):
            for x in range(size):
                t = (x + y) / max(1, 2*(size-1))
                data.append((255, int(0x8C + (0x55-0x8C)*t), 0, 255))
        img.putdata(data)
        return img

SCRIPT_DIR  = os.path.dirname(os.path.abspath(__file__))
PROJECT_DIR = os.path.dirname(SCRIPT_DIR)
RES_DIR     = os.path.join(PROJECT_DIR, "app", "src", "main", "res")

MIPMAP_SIZES = {
    "mipmap-mdpi":    48,
    "mipmap-hdpi":    72,
    "mipmap-xhdpi":   96,
    "mipmap-xxhdpi":  144,
    "mipmap-xxxhdpi": 192,
}

FONT_BOLD  = r"C:\Windows\Fonts\arialbd.ttf"
FONT_HINDI = r"C:\Windows\Fonts\Nirmala.ttc"
DESIGN = 180


def dashed_circle(draw, cx, cy, r, color, lw=1, n_dashes=20):
    arc = 2 * math.pi / n_dashes
    on  = arc * 0.55
    for i in range(n_dashes):
        a0 = i * arc - math.pi / 2
        steps = max(3, int(r * on / 4))
        pts = [(cx + r * math.cos(a0 + on*j/steps),
                cy + r * math.sin(a0 + on*j/steps)) for j in range(steps+1)]
        if len(pts) >= 2:
            draw.line(pts, fill=color, width=lw)


def draw_design(draw, s, cx, cy):
    """Draw all design elements. s = px/DESIGN scale factor."""

    # Orbit ring 1 (r=72)
    dashed_circle(draw, cx, cy, int(72*s), (255,255,255,46), max(1,int(1.2*s)), n_dashes=24)
    d = max(2, int(4*s))
    draw.ellipse([cx-d, cy-int(72*s)-d, cx+d, cy-int(72*s)+d], fill=(255,255,255,230))

    # Orbit ring 2 (r=56)
    dashed_circle(draw, cx, cy, int(56*s), (255,255,255,64), 1, n_dashes=12)
    d2 = max(2, int(3*s))
    draw.ellipse([cx+int(56*s)-d2, cy-d2, cx+int(56*s)+d2, cy+d2], fill=(255,255,255,217))
    d3 = max(1, int(2*s))
    draw.ellipse([cx-int(56*s)-d3, cy-d3, cx-int(56*s)+d3, cy+d3], fill=(255,255,255,153))

    # Neural lines + corner nodes
    lw = max(1, int(s))
    for (nx,ny),(tx,ty) in [
        ((56,52),(90,82)), ((124,52),(90,82)),
        ((52,128),(90,108)), ((128,128),(90,108)),
    ]:
        draw.line([(int(nx*s),int(ny*s)),(int(tx*s),int(ty*s))], fill=(255,255,255,89), width=lw)
        nr = max(2, int(3*s))
        draw.ellipse([int(nx*s)-nr,int(ny*s)-nr,int(nx*s)+nr,int(ny*s)+nr],
                     fill=(255,255,255,179))

    # "Ai" — A large, i small, same baseline, centred
    sz_A = max(8, int(38*s))
    sz_i = max(5, int(22*s))
    try:
        fA = ImageFont.truetype(FONT_BOLD, sz_A)
        fi = ImageFont.truetype(FONT_BOLD, sz_i)
    except:
        fA = fi = ImageFont.load_default()

    wA = fA.getlength("A") if hasattr(fA, 'getlength') else sz_A * 0.72
    wi = fi.getlength("i") if hasattr(fi, 'getlength') else sz_i * 0.30
    start_x    = cx - (wA + wi) / 2
    baseline_y = int(83 * s)
    draw.text((start_x,      baseline_y), "A", fill=(255,255,255,255), font=fA, anchor="ls")
    draw.text((start_x + wA, baseline_y), "i", fill=(255,255,255,255), font=fi, anchor="ls")

    # Divider line
    ly = int(100 * s)
    draw.line([(int(64*s), ly), (int(116*s), ly)], fill=(255,255,255,115), width=max(1,int(s)))

    # प्रशासन
    sz_mr = max(5, int(13.5*s))
    fmr = None
    for fp in [FONT_HINDI, r"C:\Windows\Fonts\mangal.ttf"]:
        try:
            fmr = ImageFont.truetype(fp, sz_mr); break
        except:
            pass
    if fmr is None:
        fmr = ImageFont.load_default()

    wmr = fmr.getlength("प्रशासन") if hasattr(fmr, 'getlength') else sz_mr * 4
    draw.text((cx - wmr/2, int(115*s)), "प्रशासन",
              fill=(255,255,255,255), font=fmr, anchor="ls")

    # Three pulsing dots
    dy_pos = int(130 * s)
    dr = max(1, int(3*s))
    for dx in [int(78*s), int(90*s), int(102*s)]:
        draw.ellipse([dx-dr, dy_pos-dr, dx+dr, dy_pos+dr], fill=(255,255,255,255))


def make_icon(size):
    """Full icon — orange gradient + rounded corners."""
    s  = size / DESIGN
    cx = cy = size // 2
    img  = gradient_bg(size)
    draw = ImageDraw.Draw(img)
    draw_design(draw, s, cx, cy)
    mask = Image.new("L", (size, size), 0)
    ImageDraw.Draw(mask).rounded_rectangle([0, 0, size-1, size-1],
                                           radius=int(40*s), fill=255)
    img.putalpha(mask)
    return img


def make_round_icon(img, size):
    ri = img.copy()
    mask = Image.new("L", (size, size), 0)
    ImageDraw.Draw(mask).ellipse([0, 0, size-1, size-1], fill=255)
    ri.putalpha(mask)
    return ri


def main():
    print("🎨  Generating Ai प्रशासन launcher icons …\n")

    for density, px in MIPMAP_SIZES.items():
        out = os.path.join(RES_DIR, density)
        os.makedirs(out, exist_ok=True)

        img = make_icon(px)
        img.save(os.path.join(out, "ic_launcher.png"))
        make_round_icon(img, px).save(os.path.join(out, "ic_launcher_round.png"))
        print(f"   ✓  {density}  ({px}×{px})")

    # High-res Play Store icon
    ps_path = os.path.join(PROJECT_DIR, "playstore_icon.png")
    make_icon(512).save(ps_path)
    print(f"   ✓  playstore_icon.png  (512×512)  →  {ps_path}")

    print("\n✅  Icons generated! Rebuild in Android Studio.")


if __name__ == "__main__":
    main()
