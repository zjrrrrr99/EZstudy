"""生成传统启动图标（mdpi~xxxhdpi，方形 + 圆形），与自适应图标的矢量设计保持一致。

自适应图标（Android 8+）读 mipmap-anydpi-v26 的 XML，不走这里；
这里只给 Android 7 及以下用。

坐标约定：设计稿 108×108，前景整体以 (54,54) 为中心缩放到 0.92，
给系统"中心 66dp 安全圆"留余量——位置要平移缩放，线宽/圆角只缩放不平移。
"""
import os
from PIL import Image, ImageDraw

SIZES = {
    "mdpi": 48,
    "hdpi": 72,
    "xhdpi": 96,
    "xxhdpi": 144,
    "xxxhdpi": 192,
}
RES = os.path.join(os.path.dirname(os.path.abspath(__file__)), "..", "app", "src", "main", "res")

BASE = 108
K = 0.92
SS = 4

TOP = (0x3A, 0x5F, 0x97)
BOTTOM = (0x20, 0x3A, 0x63)
WHITE = (255, 255, 255)
FOLD = (0xD7, 0xE2, 0xF2)
LINE = (0xC3, 0xCF, 0xDF)
CHECK = (0x1F, 0x8A, 0x5B)


def vertical_gradient(size, top, bottom):
    img = Image.new("RGB", (size, size), top)
    d = ImageDraw.Draw(img)
    for y in range(size):
        t = y / max(1, size - 1)
        color = tuple(int(top[i] + (bottom[i] - top[i]) * t) for i in range(3))
        d.line([(0, y), (size, y)], fill=color)
    return img


def draw_icon(px, round_shape):
    size = px * SS
    scale = size / BASE

    bg = vertical_gradient(size, TOP, BOTTOM)
    mask = Image.new("L", (size, size), 0)
    md = ImageDraw.Draw(mask)
    if round_shape:
        md.ellipse([0, 0, size - 1, size - 1], fill=255)
    else:
        md.rounded_rectangle([0, 0, size - 1, size - 1], radius=int(size * 0.22), fill=255)

    img = Image.new("RGBA", (size, size), (0, 0, 0, 0))
    img.paste(bg, (0, 0), mask)
    d = ImageDraw.Draw(img)

    def p(v):
        """位置坐标：以中心缩放"""
        return (54 + (v - 54) * K) * scale

    def m(v):
        """尺寸/线宽/圆角：只缩放"""
        return v * K * scale

    # 卷子
    d.rounded_rectangle([p(34), p(28), p(74), p(80)], radius=m(5), fill=WHITE)
    # 折角
    d.polygon([(p(66), p(28)), (p(74), p(36)), (p(66), p(36))], fill=FOLD)
    # 两行字
    d.line([(p(40), p(38)), (p(62), p(38))], fill=LINE, width=max(1, int(m(3))))
    d.line([(p(40), p(45)), (p(56), p(45))], fill=LINE, width=max(1, int(m(3))))
    # 对勾
    w = max(2, int(m(9)))
    d.line([(p(41), p(58)), (p(49), p(66))], fill=CHECK, width=w)
    d.line([(p(49), p(66)), (p(67), p(42))], fill=CHECK, width=w)
    r = w / 2
    for cx, cy in [(41, 58), (49, 66), (67, 42)]:
        d.ellipse([p(cx) - r, p(cy) - r, p(cx) + r, p(cy) + r], fill=CHECK)

    return img.resize((px, px), Image.LANCZOS)


def main():
    for density, px in SIZES.items():
        folder = os.path.join(RES, f"mipmap-{density}")
        os.makedirs(folder, exist_ok=True)
        draw_icon(px, False).save(os.path.join(folder, "ic_launcher.webp"), "WEBP", quality=92, method=6)
        draw_icon(px, True).save(os.path.join(folder, "ic_launcher_round.webp"), "WEBP", quality=92, method=6)
        print(f"{density}: {px}x{px} ok")


if __name__ == "__main__":
    main()
