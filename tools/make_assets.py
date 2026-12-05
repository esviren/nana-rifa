"""Genera el ícono y las pantallas de inicio de NANA RIFA.
Uso: python3 tools/make_assets.py  (necesita Pillow y /tmp/orbitron900.ttf)"""
from PIL import Image, ImageDraw, ImageFont, ImageFilter
import math, glob, os

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
R = os.path.join(ROOT, 'android/app/src/main/res/')
FONT = '/tmp/orbitron900.ttf'


def gold_grad(w, h):
    g = Image.new('RGB', (w, h)); px = g.load()
    stops = [(0, (255, 241, 184)), (.35, (232, 195, 90)), (.7, (184, 137, 43)), (1, (246, 220, 138))]
    for x in range(w):
        for y in range(h):
            t = (x + y) / (w + h)
            for i in range(len(stops) - 1):
                a, ca = stops[i]; b, cb = stops[i + 1]
                if a <= t <= b:
                    k = (t - a) / (b - a)
                    px[x, y] = tuple(int(ca[j] + (cb[j] - ca[j]) * k) for j in range(3)); break
    return g


def ticket(S):
    W = int(S * .78); H = int(S * .50)
    m = Image.new('L', (W, H), 0); d = ImageDraw.Draw(m)
    d.rounded_rectangle([0, 0, W - 1, H - 1], radius=int(H * .16), fill=255)
    r = int(H * .17)
    d.ellipse([-r, H / 2 - r, r, H / 2 + r], fill=0); d.ellipse([W - r, H / 2 - r, W + r, H / 2 + r], fill=0)
    g = gold_grad(W, H).convert('RGBA'); g.putalpha(m)
    dd = ImageDraw.Draw(g)
    px = int(W * .70)
    for y in range(int(H * .1), int(H * .9), int(H * .11)):
        dd.rounded_rectangle([px - int(W * .008), y, px + int(W * .008), y + int(H * .06)], radius=3, fill=(26, 18, 5, 200))
    f = ImageFont.truetype(FONT, int(H * .46))
    dd.text((int(W * .36), int(H * .5)), "NR", font=f, fill=(26, 18, 5, 255), anchor='mm')
    cx, cy, rr = int(W * .85), int(H * .5), int(H * .17)
    pts = []
    for i in range(10):
        a = -math.pi / 2 + i * math.pi / 5; rad = rr if i % 2 == 0 else rr * .45
        pts.append((cx + rad * math.cos(a), cy + rad * math.sin(a)))
    dd.polygon(pts, fill=(26, 18, 5, 255))
    return g


def compose(size, bg=True, scale=1.0):
    S = size * 4
    im = Image.new('RGBA', (S, S), (11, 10, 8, 255) if bg else (0, 0, 0, 0))
    if bg:
        glow = Image.new('RGBA', (S, S), (0, 0, 0, 0)); gd = ImageDraw.Draw(glow)
        gd.ellipse([S * .15, S * .15, S * .85, S * .85], fill=(232, 195, 90, 80))
        im.alpha_composite(glow.filter(ImageFilter.GaussianBlur(S * .12)))
    t = ticket(int(S * scale)).rotate(-12, resample=Image.BICUBIC, expand=True)
    pad = int(S * .12)
    big = Image.new('RGBA', (t.width + pad * 2, t.height + pad * 2), (0, 0, 0, 0)); big.alpha_composite(t, (pad, pad))
    a = big.split()[3]
    glw = Image.new('RGBA', big.size, (255, 215, 120, 0)); glw.putalpha(a.point(lambda v: int(v * .55)))
    glw = glw.filter(ImageFilter.GaussianBlur(S * .03))
    x = (S - big.width) // 2; y = (S - big.height) // 2
    layer = Image.new('RGBA', (S, S), (0, 0, 0, 0))
    both = glw.copy(); both.alpha_composite(big)
    layer.paste(both, (x, y), both)
    im.alpha_composite(layer)
    return im.resize((size, size), Image.LANCZOS)


def splash(w, h, path):
    im = Image.new('RGBA', (w, h), (6, 6, 8, 255)); s = min(w, h)
    glow = Image.new('RGBA', (w, h), (0, 0, 0, 0))
    ImageDraw.Draw(glow).ellipse([w / 2 - s * .45, h / 2 - s * .45, w / 2 + s * .45, h / 2 + s * .45], fill=(232, 195, 90, 60))
    im.alpha_composite(glow.filter(ImageFilter.GaussianBlur(s * .15)))
    ic = compose(int(s * .5), False, .95); im.alpha_composite(ic, ((w - ic.width) // 2, int(h / 2 - ic.height * .62)))
    fs = int(s * .085); ft = ImageFont.truetype(FONT, fs)
    txt = Image.new('RGBA', (w, int(fs * 1.6)), (0, 0, 0, 0))
    ImageDraw.Draw(txt).text((w // 2, int(fs * .8)), "NANA RIFA", font=ft, fill=(255, 255, 255, 255), anchor='mm')
    gg = gold_grad(w, txt.height).convert('RGBA'); gg.putalpha(txt.split()[3])
    im.alpha_composite(gg, (0, int(h / 2 + ic.height * .28)))
    im.convert('RGB').save(path)


if __name__ == '__main__':
    dens = {'mdpi': 1, 'hdpi': 1.5, 'xhdpi': 2, 'xxhdpi': 3, 'xxxhdpi': 4}
    for k, v in dens.items():
        leg = int(48 * v); fg = int(108 * v)
        icon = compose(leg, True, 1.0)
        mask = Image.new('L', (leg * 4, leg * 4), 0)
        ImageDraw.Draw(mask).rounded_rectangle([0, 0, leg * 4 - 1, leg * 4 - 1], radius=leg * 4 * .22, fill=255)
        icon.putalpha(mask.resize((leg, leg), Image.LANCZOS)); icon.save(R + f'mipmap-{k}/ic_launcher.png')
        rnd = compose(leg, True, .95)
        m2 = Image.new('L', (leg * 4, leg * 4), 0); ImageDraw.Draw(m2).ellipse([0, 0, leg * 4 - 1, leg * 4 - 1], fill=255)
        rnd.putalpha(m2.resize((leg, leg), Image.LANCZOS)); rnd.save(R + f'mipmap-{k}/ic_launcher_round.png')
        compose(fg, False, .6).save(R + f'mipmap-{k}/ic_launcher_foreground.png')
    for p in glob.glob(R + 'drawable*/splash.png'):
        w, h = Image.open(p).size; splash(w, h, p)
    compose(512, True, 1.0).save(os.path.join(ROOT, 'www/icon-512.png'))
    print('ok')
