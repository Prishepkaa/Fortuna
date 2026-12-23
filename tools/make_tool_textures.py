import math
import os
import tempfile
from PIL import Image, ImageDraw, ImageFilter

OUT_DIR = "src/main/resources/assets/fortuna/textures/item"
os.makedirs(OUT_DIR, exist_ok=True)

S = 8  # supersampling scale: 32 units -> 256 px
U = 32
PX = U * S


def col(hexstr, a=255):
    h = hexstr.lstrip("#")
    return (int(h[0:2], 16), int(h[2:4], 16), int(h[4:6], 16), a)


def lerp(c1, c2, t):
    t = max(0.0, min(1.0, t))
    return tuple(int(round(c1[i] + (c2[i] - c1[i]) * t)) for i in range(4))


def gradient(c1, c2, axis):
    ax, ay = axis
    w = 96
    g = Image.new("RGBA", (w, w))
    px = g.load()
    vals = [0.0, w * ax, w * ay, w * (ax + ay)]
    lo, hi = min(vals), max(vals)
    rng = (hi - lo) or 1.0
    for y in range(w):
        for x in range(w):
            t = (x * ax + y * ay - lo) / rng
            px[x, y] = lerp(c1, c2, t)
    return g.resize((PX, PX), Image.BILINEAR)


def pts(points):
    return [(x * S, y * S) for x, y in points]


def stroke(draw, points, color, width, joint="curve"):
    draw.line(pts(points), fill=color, width=max(1, int(round(width * S))), joint=joint)


def fill_poly(layer, points, c1, c2, axis):
    mask = Image.new("L", (PX, PX), 0)
    ImageDraw.Draw(mask).polygon(pts(points), fill=255)
    g = gradient(c1, c2, axis)
    g.putalpha(mask)
    layer.alpha_composite(g)


def circle(draw, x, y, r, fill, outline=None, ow=0.0):
    box = [(x - r) * S, (y - r) * S, (x + r) * S, (y + r) * S]
    if outline is not None and ow > 0:
        draw.ellipse(box, fill=outline)
        r2 = r - ow
        box2 = [(x - r2) * S, (y - r2) * S, (x + r2) * S, (y + r2) * S]
        draw.ellipse(box2, fill=fill)
    else:
        draw.ellipse(box, fill=fill)


def norm(v):
    l = math.hypot(v[0], v[1]) or 1.0
    return (v[0] / l, v[1] / l)


def perp(v):
    return (-v[1], v[0])


def add(p, v, k=1.0):
    return (p[0] + v[0] * k, p[1] + v[1] * k)


WOOD_DARK_OUTLINE = col("#22140b")
WOOD = col("#8a5a33")
WOOD_HI = col("#c08c58")
WOOD_LO = col("#55351d")
LEATHER = col("#3f2a18")
GOLD = col("#ffd35c")
GOLD_HI = col("#fff0b8")
GOLD_LO = col("#c48a2c")
GOLD_OUT = col("#4a3208")


def draw_handle(draw, a, b, wrap_start=0.05, wrap_count=3, ferrule_at=0.86):
    d = norm((b[0] - a[0], b[1] - a[1]))
    p = perp(d)
    # outline
    stroke(draw, [a, b], WOOD_DARK_OUTLINE, 4.5)
    stroke(draw, [a, b], WOOD, 3.4)
    n = 40
    hi = [add(add(a, d, (b[0] - a[0]) * 0 + ((b[0] - a[0]) / 1.0) * 0), d, 0)]
    hi = []
    lo = []
    for i in range(n + 1):
        t = i / n
        base = (a[0] + (b[0] - a[0]) * t, a[1] + (b[1] - a[1]) * t)
        hi.append(add(base, p, -0.95))
        lo.append(add(base, p, 0.95))
    stroke(draw, hi, WOOD_HI, 0.8)
    stroke(draw, lo, WOOD_LO, 0.8)
    # leather wraps
    for k in range(wrap_count):
        t = wrap_start + k * 0.11
        base = (a[0] + (b[0] - a[0]) * t, a[1] + (b[1] - a[1]) * t)
        stroke(draw, [add(base, p, -1.6), add(base, p, 1.6)], LEATHER, 1.15)
    # gold ferrule
    base = (a[0] + (b[0] - a[0]) * ferrule_at, a[1] + (b[1] - a[1]) * ferrule_at)
    stroke(draw, [add(base, p, -1.7), add(base, p, 1.7)], GOLD_OUT, 2.2)
    stroke(draw, [add(base, p, -1.55), add(base, p, 1.55)], GOLD, 1.5)
    stroke(draw, [add(base, p, -1.5), add(base, p, 0.0)], GOLD_HI, 0.55)
    return d, p


def draw_gem(draw, x, y, r, hi, lo, outline, glint=True):
    diamond = [(x, y - r * 1.25), (x + r, y), (x, y + r * 1.25), (x - r, y)]
    draw.polygon(pts(diamond), fill=outline)
    r2 = r - 0.62
    diamond2 = [(x, y - r2 * 1.25), (x + r2, y), (x, y + r2 * 1.25), (x - r2, y)]
    draw.polygon(pts(diamond2), fill=lo)
    inner = [(x, y - r2 * 1.1), (x + r2 * 0.55, y - 0.1), (x, y + r2 * 0.25), (x - r2 * 0.55, y - 0.1)]
    draw.polygon(pts(inner), fill=hi)
    if glint:
        stroke(draw, [(x - 0.35, y - r2 * 0.55), (x + 0.15, y - r2 * 0.85)], col("#ffffff"), 0.45)


PICKAXES = {
    "mint_pickaxe": {
        "hi": "#d6fff6", "mid": "#55e0c6", "lo": "#1f9c8c", "deep": "#0d5a52", "out": "#062b27",
        "gem_hi": "#fff6c8", "gem_lo": "#ffc23d", "gem_out": "#4a3208",
    },
    "emerald_pickaxe": {
        "hi": "#d8ffe4", "mid": "#38d873", "lo": "#128a47", "deep": "#0a5530", "out": "#04240f",
        "gem_hi": "#fff6c8", "gem_lo": "#ffc23d", "gem_out": "#4a3208",
    },
    "amethyst_pickaxe": {
        "hi": "#f1ddff", "mid": "#b071f7", "lo": "#6a35bd", "deep": "#3d1a75", "out": "#1e0d38",
        "gem_hi": "#fff6c8", "gem_lo": "#ffc23d", "gem_out": "#4a3208",
    },
    "solar_pickaxe": {
        "hi": "#fff7c9", "mid": "#ffc23d", "lo": "#cc8516", "deep": "#8a530b", "out": "#3f2405",
        "gem_hi": "#ffd0c4", "gem_lo": "#e83a4a", "gem_out": "#4a0d14",
    },
    "fortuna_pickaxe": {
        "hi": "#e6fff9", "mid": "#1b948a", "lo": "#0b5a54", "deep": "#073a36", "out": "#021716",
        "gem_hi": "#fffbe6", "gem_lo": "#ffc94a", "gem_out": "#5a3c08",
    },
}


def make_pickaxe(name, pal):
    img = Image.new("RGBA", (PX, PX), (0, 0, 0, 0))
    layer = Image.new("RGBA", (PX, PX), (0, 0, 0, 0))
    draw = ImageDraw.Draw(layer)

    a = (5.3, 27.2)
    b = (19.4, 12.1)
    d, p = draw_handle(draw, a, b)
    u = (-d[1], d[0]) if False else (d[0], d[1])
    # handle direction points up-right; use u = d as the "up" of the head bow
    v = perp(u)  # down-right
    T = (b[0], b[1])
    half = 11.6
    n = 28
    center = []
    for i in range(n + 1):
        t = -half + 2.0 * half * i / n
        bow = 2.7 * (1.0 - (t / half) ** 2) - 0.5
        pt = add(add(T, v, t), u, bow)
        w = 4.0 - 2.6 * (abs(t) / half) ** 1.6
        center.append((t, pt, w))
    outer = [add(pt, u, w) for _, pt, w in center]
    inner = [add(pt, u, -w) for _, pt, w in center]
    head_poly = outer + inner[::-1]

    # soft glow behind the head for the top pickaxe and a light rim for all
    glow_layer = Image.new("RGBA", (PX, PX), (0, 0, 0, 0))
    gd = ImageDraw.Draw(glow_layer)
    gd.polygon(pts(head_poly), fill=col(pal["hi"], 190 if name == "fortuna_pickaxe" else 120))
    glow_layer = glow_layer.filter(ImageFilter.GaussianBlur(radius=(2.4 if name == "fortuna_pickaxe" else 1.1) * S))
    img.alpha_composite(glow_layer)

    fill_poly(layer, head_poly, col(pal["deep"]), col(pal["hi"]), (u[0], u[1]))
    # shade the inner third of the head for volume
    mid_inner = [add(pt, u, -w * 0.25) for _, pt, w in center]
    shade_poly = inner + mid_inner[::-1]
    mask = Image.new("L", (PX, PX), 0)
    ImageDraw.Draw(mask).polygon(pts(shade_poly), fill=95)
    shade = Image.new("RGBA", (PX, PX), col(pal["deep"]))
    shade.putalpha(mask)
    layer.alpha_composite(shade)

    stroke(draw, head_poly + [head_poly[0]], col(pal["out"]), 0.95)
    # bright outer cutting edge
    edge = [add(pt, u, w - 0.85) for _, pt, w in center[1:-1]]
    stroke(draw, edge, col(pal["hi"]), 0.7)
    # dark inner edge
    inner_line = [add(pt, u, -w + 0.75) for _, pt, w in center[1:-1]]
    stroke(draw, inner_line, col(pal["out"], 200), 0.6)
    # small highlights near both tips
    for t, pt, w in center[:4]:
        h = add(pt, u, w - 1.6)
        circle(draw, h[0], h[1], 0.45, col(pal["hi"]))
    for t, pt, w in center[-4:]:
        h = add(pt, u, w - 1.6)
        circle(draw, h[0], h[1], 0.45, col(pal["hi"]))

    # gem in the middle of the head
    gx, gy = add(add(T, u, 1.6), v, 0.0)
    draw_gem(draw, gx, gy, 2.3, col(pal["gem_hi"]), col(pal["gem_lo"]), col(pal["gem_out"]))

    img.alpha_composite(layer)
    out = img.resize((U, U), Image.LANCZOS)
    out.save(os.path.join(OUT_DIR, name + ".png"))
    return out


def make_sword():
    pal = {
        "hi": "#e6fffb", "mid": "#52e6d1", "lo": "#1fa190", "deep": "#0d6259", "out": "#04211f",
    }
    img = Image.new("RGBA", (PX, PX), (0, 0, 0, 0))
    layer = Image.new("RGBA", (PX, PX), (0, 0, 0, 0))
    draw = ImageDraw.Draw(layer)

    d = norm((1.0, -1.0))
    p = perp(d)  # down-right
    G = (12.6, 19.4)
    tip = add(G, d, 19.4)

    # --- handle (opposite direction) ---
    h_end = add(G, d, -10.6)
    d_h, p_h = draw_handle(draw, h_end, add(G, d, -2.4), wrap_start=0.05, wrap_count=3, ferrule_at=0.84)
    circle(draw, h_end[0], h_end[1], 2.25, GOLD, outline=GOLD_OUT, ow=0.8)
    circle(draw, h_end[0] - 0.5, h_end[1] - 0.6, 0.75, GOLD_HI)

    # --- blade ---
    base_l = add(G, p, -3.8)
    base_r = add(G, p, 3.8)
    # tip tapers to a point; keep a tiny flat end for a crisp pixel tip
    tip_l = add(tip, p, -0.12)
    tip_r = add(tip, p, 0.12)
    blade = [base_l, tip_l, tip_r, base_r]
    # glow behind blade
    glow = Image.new("RGBA", (PX, PX), (0, 0, 0, 0))
    ImageDraw.Draw(glow).polygon(pts(blade), fill=col("#8ffff0", 150))
    glow = glow.filter(ImageFilter.GaussianBlur(radius=1.7 * S))
    img.alpha_composite(glow)

    fill_poly(layer, blade, col(pal["deep"]), col(pal["hi"]), (-p[0], -p[1]))

    # dark lower-right bevel
    bevel = [add(G, p, 3.8), tip_r, add(add(G, d, 19.4), p, 1.0), add(G, p, 1.9)]
    bm = Image.new("L", (PX, PX), 0)
    ImageDraw.Draw(bm).polygon(pts(bevel), fill=115)
    bl = Image.new("RGBA", (PX, PX), col(pal["deep"]))
    bl.putalpha(bm)
    layer.alpha_composite(bl)

    stroke(draw, blade + [blade[0]], col(pal["out"]), 0.9)
    # bright upper-left cutting edge
    stroke(draw, [add(G, p, -3.15), add(add(G, d, 18.2), p, -0.45)], col("#ffffff", 235), 0.6)
    # fuller line down the center
    stroke(draw, [add(add(G, d, 2.4), p, -0.1), add(add(G, d, 15.6), p, -0.1)], col(pal["hi"], 215), 1.0)
    stroke(draw, [add(add(G, d, 2.4), p, 1.0), add(add(G, d, 15.6), p, 1.0)], col(pal["lo"], 200), 0.55)

    # runes near the guard
    for k, r in ((3.8, 0.8), (6.0, 0.55)):
        rx, ry = add(G, d, k)
        draw_gem(draw, rx, ry, r, col("#fffbe6"), col("#ffc23d"), col("#5a3c08"), glint=False)

    # one crisp sparkle floating above the blade tip and a tiny dot beside the blade
    for sx, sy, sr in ((25.6, 4.3, 1.35), (17.6, 10.4, 0.65)):
        stroke(draw, [(sx - sr, sy), (sx + sr, sy)], col("#ffffff", 240), 0.5)
        stroke(draw, [(sx, sy - sr), (sx, sy + sr)], col("#ffffff", 240), 0.5)
        circle(draw, sx, sy, 0.45, col("#ffffff"))

    # --- crossguard ---
    g1 = add(G, p, -7.0)
    g2 = add(G, p, 7.0)
    stroke(draw, [g1, g2], GOLD_OUT, 3.6)
    stroke(draw, [g1, g2], GOLD_LO, 2.7)
    stroke(draw, [add(g1, d, -0.35), add(g2, d, -0.35)], GOLD, 1.5)
    stroke(draw, [add(g1, d, -0.95), add(g2, d, -0.95)], GOLD_HI, 0.5)
    # wing tips curl toward the blade
    for gp, sign in ((g1, -1), (g2, 1)):
        tipc = add(add(gp, p, 0.7 * sign), d, 1.9)
        stroke(draw, [gp, tipc], GOLD_OUT, 3.1)
        stroke(draw, [gp, tipc], GOLD, 2.0)
        stroke(draw, [add(gp, d, -0.75), add(tipc, d, -0.55)], GOLD_HI, 0.5)
        circle(draw, gp[0], gp[1], 1.65, GOLD, outline=GOLD_OUT, ow=0.6)
        circle(draw, tipc[0], tipc[1], 0.95, GOLD_HI, outline=GOLD_OUT, ow=0.45)
    # center gem
    circle(draw, G[0], G[1], 2.55, col("#eafffb"), outline=GOLD_OUT, ow=0.75)
    circle(draw, G[0], G[1], 1.65, col("#7ff2e2"))
    circle(draw, G[0] - 0.5, G[1] - 0.55, 0.62, col("#ffffff"))

    img.alpha_composite(layer)
    out = img.resize((U, U), Image.LANCZOS)
    out.save(os.path.join(OUT_DIR, "fortuna_sword.png"))
    return out


images = []
for n, pal in PICKAXES.items():
    images.append(make_pickaxe(n, pal))
images.append(make_sword())

sheet = Image.new("RGBA", (U * len(images), U), (30, 30, 34, 255))
for i, im in enumerate(images):
    sheet.paste(im, (i * U, 0), im)
preview = os.path.join(tempfile.gettempdir(), "fortuna_tools_preview2.png")
sheet.resize((sheet.width * 6, sheet.height * 6), Image.NEAREST).save(preview)
print("saved", preview)
