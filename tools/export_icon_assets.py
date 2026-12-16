"""导出图标资产：商店用 512×512 + 一张安全区检查图。

安全区检查图用来确认"中心 66dp 圆"之外的图形会不会被启动器裁掉。
"""
import os
from PIL import Image, ImageDraw

OUT = os.path.join(os.path.dirname(os.path.abspath(__file__)), "..", "..", "交付物", "P6.1-应用图标")
os.makedirs(OUT, exist_ok=True)

BASE = 108
K = 0.92
TOP = (0x3A, 0x5F, 0x97)
BOTTOM = (0x20, 0x3A, 0x63)
WHITE = (255, 255, 255)
FOLD = (0xD7, 0xE2, 0xF2)
LINE = (0xC3, 0xCF, 0xDF)
CHECK = (0x1F, 0x8A, 0x5B)


def vertical_gradient(size):
    img = Image.new("RGB", (size, size), TOP)
    d = ImageDraw.Draw(img)
    for y in range(size):
        t = y / max(1, size - 1)
        color = tuple(int(TOP[i] + (BOTTOM[i] - TOP[i]) * t) for i in range(3))
        d.line([(0, y), (size, y)], fill=color)
    return img


def draw_art(size, rounded=None):
    """rounded: None=方形满铺, 0.22=圆角, -1=圆形"""
    ss = 4
    big = size * ss
    scale = big / BASE
    img = Image.new("RGBA", (big, big), (0, 0, 0, 0))

    bg = vertical_gradient(big)
    mask = Image.new("L", (big, big), 0)
    md = ImageDraw.Draw(mask)
    if rounded == -1:
        md.ellipse([0, 0, big - 1, big - 1], fill=255)
    elif rounded:
        md.rounded_rectangle([0, 0, big - 1, big - 1], radius=int(big * rounded), fill=255)
    else:
        md.rectangle([0, 0, big, big], fill=255)
    img.paste(bg, (0, 0), mask)

    d = ImageDraw.Draw(img)

    def p(v):
        return (54 + (v - 54) * K) * scale

    def m(v):
        return v * K * scale

    d.rounded_rectangle([p(34), p(28), p(74), p(80)], radius=m(5), fill=WHITE)
    d.polygon([(p(66), p(28)), (p(74), p(36)), (p(66), p(36))], fill=FOLD)
    d.line([(p(40), p(38)), (p(62), p(38))], fill=LINE, width=max(1, int(m(3))))
    d.line([(p(40), p(45)), (p(56), p(45))], fill=LINE, width=max(1, int(m(3))))
    w = max(2, int(m(9)))
    d.line([(p(41), p(58)), (p(49), p(66))], fill=CHECK, width=w)
    d.line([(p(49), p(66)), (p(67), p(42))], fill=CHECK, width=w)
    r = w / 2
    for cx, cy in [(41, 58), (49, 66), (67, 42)]:
        d.ellipse([p(cx) - r, p(cy) - r, p(cx) + r, p(cy) + r], fill=CHECK)

    return img.resize((size, size), Image.LANCZOS)


def main():
    store = draw_art(512, rounded=None).convert("RGB")
    store.save(os.path.join(OUT, "商店图标-512.png"), "PNG")

    cell = 360
    canvas = Image.new("RGB", (cell * 2 + 60, cell + 90), (245, 246, 249))
    d = ImageDraw.Draw(canvas)

    art = draw_art(cell, rounded=None)
    canvas.paste(art, (20, 50), art)
    cx = 20 + cell / 2
    cy = 50 + cell / 2
    r = cell * (33 / 108)
    d.ellipse([cx - r, cy - r, cx + r, cy + r], outline=(220, 50, 50), width=3)

    masked = draw_art(cell, rounded=-1)
    canvas.paste(masked, (cell + 40, 50), masked)

    d.text((20, 18), "108x108 + 66dp safe circle (red)", fill=(60, 60, 60))
    d.text((cell + 40, 18), "circle mask preview", fill=(60, 60, 60))
    canvas.save(os.path.join(OUT, "安全区检查.png"), "PNG")
    print("done")


if __name__ == "__main__":
    main()
