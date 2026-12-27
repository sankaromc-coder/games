# Bakes Monsoon's art into the APK's assets: one atlas (atlas.png + atlas.txt) and the launcher icons.
# The pixels come from the hand-drawn grids in sprites16.py, tiles16.py and extra.py.
# Run from this folder:  python3 bake.py
import math
import os
import sys

from PIL import Image

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import sprites16 as s
import tiles16 as t
import extra as e
from sprites import DIGITS
from tiles import HILL_HEIGHTS, CROWN_A, CROWN_B

HERE = os.path.dirname(os.path.abspath(__file__))
ASSETS = os.path.join(HERE, "..", "src", "main", "assets")
RES = os.path.join(HERE, "..", "src", "main", "res")

BAYER = [[0, 8, 2, 10], [12, 4, 14, 6], [3, 11, 1, 9], [15, 7, 13, 5]]
c15 = s.c15


def mix(a, b, k):
    return c15(*(int(a[i] + (b[i] - a[i]) * k) for i in range(3)))


def check(name, g):
    w = len(g[0])
    for i, r in enumerate(g):
        if len(r) != w:
            raise SystemExit(f"{name}: row {i} is {len(r)} wide, not {w}: {r!r}")


def grid(g, pal, name="?", flip=False):
    check(name, g)
    im = Image.new("RGBA", (len(g[0]), len(g)), (0, 0, 0, 0))
    px = im.load()
    for y, row in enumerate(g):
        if flip:
            row = row[::-1]
        for x, ch in enumerate(row):
            if ch != ".":
                px[x, y] = pal[ch] + (255,)
    return im


def blit(im, g, pal, x, y, flip=False, wrap=None):
    px = im.load()
    for j, row in enumerate(g):
        if flip:
            row = row[::-1]
        for i, ch in enumerate(row):
            if ch == ".":
                continue
            xx, yy = x + i, y + j
            if wrap:
                xx %= wrap
            if 0 <= xx < im.width and 0 <= yy < im.height:
                px[xx, yy] = pal[ch] + (255,)


frames = {}   # name -> (image, note)


def add(name, im):
    if name in frames:
        raise SystemExit("duplicate " + name)
    frames[name] = im


# ------------------------------------------------------------------ hero
for k, g in list(s.HERO.items()) + list(e.HERO_EXTRA.items()):
    add("hero_" + k, grid(g, s.HERO_PAL, k))
add("seed", grid(s.SEED, s.SEED_PAL, "seed"))
add("seed_trail", grid(s.SEED_TRAIL, s.SEED_PAL, "trail"))

# ------------------------------------------------------------------ enemies and hazards
add("burr_a", grid(s.BURR_A, s.BURR_PAL, "burr_a"))
add("burr_b", grid(s.BURR_B, s.BURR_PAL, "burr_b"))
add("burr_hit", grid(e.BURR_HIT, e.BURR_PAL, "burr_hit"))
add("moth_up", grid(s.MOTH_UP, s.MOTH_PAL, "moth_up"))
add("moth_down", grid(s.MOTH_DOWN, s.MOTH_PAL, "moth_down"))
add("crab_a", grid(s.CRAB, s.CRAB_PAL, "crab"))
add("crab_b", grid(e.CRAB_B, e.CRAB_PAL, "crab_b"))
add("rock", grid(e.ROCK, e.STONE_PAL, "rock"))
add("thorns", grid(e.THORNS, e.THORN_PAL, "thorns"))

# ------------------------------------------------------------------ pickups and props
add("mango", grid(s.MANGO, s.MANGO_PAL, "mango"))
add("mango_gold", grid(s.MANGO, e.GOLD_PAL, "gold"))
add("lychee", grid(s.LYCHEE, s.LYCHEE_PAL, "lychee"))
add("kite", grid(s.KITE, s.KITE_PAL, "kite"))
add("kite_tail", grid(s.KITE_TAIL, s.KITE_PAL, "tail"))
add("spark", grid(s.SPARK, s.SPARK_PAL, "spark"))
add("spark_s", grid(s.SPARK_S, s.SPARK_PAL, "spark_s"))
add("bell", grid(e.BELL, e.BELL_PAL, "bell"))
add("pole_seg", grid(e.POLE_SEG, e.POLE_PAL, "pole"))
add("pole_top", grid(e.POLE_TOP, e.POLE_PAL, "pole_top"))
add("pennant", grid(e.PENNANT, e.POLE_PAL, "pennant"))
add("lintel", grid(e.LINTEL, e.GATE_PAL, "lintel"))
add("lily", grid(t.LILY, t.LILY_PAL, "lily"))

# ------------------------------------------------------------------ tiles (16 x 16)
add("t_grass", grid(t.GRASS, t.GROUND_PAL, "grass"))
add("t_soil", grid(t.SOIL_A, t.GROUND_PAL, "soil"))
add("t_soil_stones", grid(t.SOIL_STONES, t.GROUND_PAL, "stones"))
add("t_soil_low", grid(t.SOIL_LOW, t.GROUND_PAL, "low"))
add("t_soil_deep", grid(t.SOIL_DEEP, t.GROUND_PAL, "deep"))
add("t_water_top", grid(t.WATER_TOP, t.WATER_PAL, "wtop"))
add("t_water", grid(t.WATER, t.WATER_PAL, "water"))
add("t_stone_top", grid(t.STONE_TOP, t.STONE_PAL, "stop"))
add("t_stone", grid(t.STONE, t.STONE_PAL, "stone"))
add("t_stone_glyph", grid(t.STONE_GLYPH, t.STONE_PAL, "glyph"))
add("moss_drip", grid(t.MOSS_DRIP, t.STONE_PAL, "drip"))
add("t_bridge", grid(e.BRIDGE, e.ROOT_PAL, "bridge"))

# cliff edges: the overhanging grass lip and a dark soil wall, left and right
def edge(src, side):
    im = src.copy()
    px = im.load()
    Q, q = t.GROUND_PAL["Q"] + (255,), t.GROUND_PAL["q"] + (255,)
    for y in range(4, 16):
        a, b = (0, 1) if side == "l" else (15, 14)
        if px[a, y][3]:
            px[a, y] = Q
            px[b, y] = q
    return im


for nm in ("t_grass", "t_soil", "t_soil_low", "t_soil_stones", "t_soil_deep"):
    add(nm + "_l", edge(frames[nm], "l"))
    add(nm + "_r", edge(frames[nm], "r"))

# ------------------------------------------------------------------ plants and the near layer
add("fern", grid(t.FERN, t.FERN_PAL, "fern"))
add("flower", grid(t.FLOWER, t.FERN_PAL, "flower"))
add("fg_leaf", grid(t.FG_LEAF, t.FG_PAL, "fg"))
add("moss", grid(t.MOSS, t.TRUNK_PAL, "moss"))
add("knothole", grid(t.KNOTHOLE, t.KNOT_PAL, "knot"))
add("knothole_open", grid([r.replace("y", "k").replace("w", "k") for r in t.KNOTHOLE], t.KNOT_PAL, "knot_o"))
add("flare", grid(t.FLARE, t.TRUNK_PAL, "flare"))
add("root_seg", grid(t.ROOT_SEG, t.ROOT_PAL, "rseg"))
add("root_tip", grid(t.ROOT_TIP, t.ROOT_PAL, "rtip"))
add("swing_loop", grid(t.SWING_LOOP, t.ROOT_PAL, "loop"))
add("swing_tuft", grid(t.SWING_TUFT, t.LEAF_PAL, "tuft"))


def trunk_tile():
    im = Image.new("RGBA", (32, 16), (0, 0, 0, 0))
    px = im.load()
    for y in range(16):
        sh = t.GROOVE_SHIFT[y]
        inner = "".join(t.STRANDS)
        if sh:
            inner = inner[sh:] + inner[:sh]
        row = "k" + inner + "k"
        for x, ch in enumerate(row):
            px[x, y] = t.TRUNK_PAL[ch] + (255,)
    return im


add("trunk", trunk_tile())

# ------------------------------------------------------------------ HUD
add("frame", grid(t.PORTRAIT_FRAME, t.HUD_PAL, "frame"))
face = [r[6:22] for r in s.HEAD[0:13]] + ["." * 16]
add("face", grid(face, s.HERO_PAL, "face"))
add("leaf_on", grid(t.LEAF_ON, t.HUD_PAL, "lon"))
add("leaf_off", grid(t.LEAF_OFF, t.HUD_PAL, "loff"))
add("hud_mango", grid([r[2:12] for r in s.MANGO[3:15]], s.MANGO_PAL, "hmango"))
for ch, g in DIGITS.items():
    nm = {"x": "x"}.get(ch, ch)
    add("digit_" + nm, grid([r.replace("W", "w") for r in g], t.HUD_PAL, "d" + ch))

# ------------------------------------------------------------------ effects
def pop(r, n=10):
    size = 21
    im = Image.new("RGBA", (size, size), (0, 0, 0, 0))
    px = im.load()
    cols = [s.SPARK_PAL["w"], s.SPARK_PAL["b"], s.SPARK_PAL["a"]]
    c = size // 2
    for i in range(n):
        a = i * 2 * math.pi / n + r * 0.3
        x, y = int(round(c + math.cos(a) * r)), int(round(c + math.sin(a) * r))
        col = cols[min(2, int(r / 3))] + (255,)
        px[x, y] = col
        if r < 6:
            for dx, dy in ((1, 0), (0, 1), (-1, 0), (0, -1)):
                if 0 <= x + dx < size and 0 <= y + dy < size:
                    px[x + dx, y + dy] = cols[min(2, int(r / 3) + 1)] + (255,)
    return im


for i, r in enumerate((2, 4, 6, 8, 9)):
    add("pop_%d" % i, pop(r))


def splash(k):
    im = Image.new("RGBA", (16, 12), (0, 0, 0, 0))
    px = im.load()
    W, C = t.WATER_PAL["w"] + (255,), t.WATER_PAL["c"] + (255,)
    for (x, y0, h) in ((3, 6, 4), (7, 2, 7), (8, 1, 8), (12, 5, 5), (5, 4, 5), (10, 3, 6)):
        y = y0 + k * 3
        for j in range(max(0, h - k * 2)):
            if 0 <= y + j < 12:
                px[x, y + j] = W if j < 2 else C
    return im


for k in range(3):
    add("splash_%d" % k, splash(k))


def dust(k):
    im = Image.new("RGBA", (8, 6), (0, 0, 0, 0))
    px = im.load()
    a, b = (240, 216, 176, 255), (208, 176, 136, 255)
    pts = [(1, 3), (2, 2), (3, 3), (2, 4), (5, 3), (6, 2)] if k == 0 else [(0, 2), (1, 1), (6, 1), (7, 2), (3, 0)]
    for i, (x, y) in enumerate(pts):
        px[x, y] = a if i % 2 else b
    return im


add("dust_0", dust(0))
add("dust_1", dust(1))

# ------------------------------------------------------------------ backgrounds (tileable at 512)
BW = 512


def sky():
    im = Image.new("RGBA", (BW, 176), (0, 0, 0, 255))
    px = im.load()
    A = t.SKY_ANCHORS
    for y in range(176):
        c0, c1, k = A[-1][1], A[-1][1], 0.0
        for (y0, a), (y1, b) in zip(A, A[1:]):
            if y0 <= y <= y1:
                c0, c1, k = a, b, (y - y0) / (y1 - y0)
        steps = 6
        kk = k * steps
        lo, fr = int(kk), kk - int(kk)
        ca, cb = mix(c0, c1, lo / steps), mix(c0, c1, min(lo + 1, steps) / steps)
        for x in range(BW):
            px[x, y] = (cb if fr * 16 > BAYER[y % 4][x % 4] else ca) + (255,)
    return im


add("bg_sky", sky())
add("sun", grid(t.SUN, t.SUN_PAL, "sun"))
add("cloud_a", grid(t.CLOUD_A, t.CLOUD_PAL, "ca"))
add("cloud_b", grid(t.CLOUD_B, t.CLOUD_PAL, "cb"))


def hills(x, scale, shift, wobble):
    h = int(HILL_HEIGHTS[(x + shift) % 128], 36)
    return int(h * scale + wobble * math.sin(2 * math.pi * x / BW) + wobble * 0.5 * math.sin(6 * math.pi * x / BW + 1))


def range_layer(top, baseline, scale, shift, pal, bottom, wobble):
    im = Image.new("RGBA", (BW, bottom - top), (0, 0, 0, 0))
    px = im.load()
    hs = [hills(x, scale, shift, wobble) for x in range(BW + 8)]
    for x in range(BW):
        ht = baseline - hs[x]
        face = hs[(x + 3) % BW] - hs[(x - 3) % BW]
        lit = face >= 0
        body = pal["L"] if lit else pal["M"]
        for y in range(ht, bottom):
            c = body
            d = y - ht
            if d > 10:
                c = pal["M"] if (d > 16 or BAYER[y % 4][x % 4] < (d - 10) * 2) else body
            px[x, y - top] = c + (255,)
        px[x, ht - top] = pal["r"] + (255,)
        if not lit:
            px[x, ht + 1 - top] = pal["L"] + (255,)
    return im, hs


far, _ = range_layer(80, 126, 1.3, 40, t.FAR_PAL, 160, 4)
near, near_h = range_layer(104, 146, 1.0, 95, t.NEAR_PAL, 170, 3)
add("bg_far", far)       # drawn at y 80
add("bg_near", near)     # drawn at y 104
# the waterfall comes off a shoulder of the near range: a low, gently falling stretch, not a peak
WATERFALL_X = min(range(40, 480), key=lambda x: abs(near_h[x] - 13) + 3 * abs(near_h[x + 2] - near_h[x - 2] + 2))
WATERFALL_TOP = 146 - near_h[WATERFALL_X] + 1


def crowns(top, bottom, pal, order, base, xoff, yjit, fill_from, mist=False):
    im = Image.new("RGBA", (BW, bottom - top), (0, 0, 0, 0))
    for i in range(BW // 32 + 1):
        g = order[i % len(order)]
        blit(im, g, pal, i * 32 + xoff + (i % 3) * 4, base - len(g) - (i % 2) * yjit - top, wrap=BW)
    px = im.load()
    for y in range(fill_from, bottom):
        for x in range(BW):
            px[x, y - top] = pal["I"] + (255,)
    if mist:
        cream = (255, 232, 216)
        for y in range(150, 162):
            for x in range(BW):
                if BAYER[y % 4][x % 4] < (162 - y) and not px[x, y - top][3]:
                    px[x, y - top] = mix(t.NEAR_PAL["M"], cream, 0.35) + (255,)
                elif BAYER[y % 4][x % 4] < (162 - y):
                    px[x, y - top] = mix(px[x, y - top][:3], cream, 0.35) + (255,)
    return im


ORDER_A = [CROWN_B, CROWN_A, CROWN_A, CROWN_B, CROWN_A, CROWN_B, CROWN_A, CROWN_A]
ORDER_B = [CROWN_A, CROWN_B, CROWN_A, CROWN_A, CROWN_B, CROWN_A, CROWN_B, CROWN_A]
add("bg_mist", crowns(140, 186, t.MIST_PAL, ORDER_A, 158, -22, 3, 158, mist=True))   # drawn at y 140
add("bg_jungle", crowns(152, 224, t.JUNGLE_PAL, ORDER_B, 170, -10, 0, 170))           # drawn at y 152


def canopy():
    im = Image.new("RGBA", (BW, 52), (0, 0, 0, 0))
    px = im.load()
    gap = range(92, 168)
    for y in range(26):
        for x in range(BW):
            if x not in gap:
                px[x, y] = t.LEAF_PAL["A"] + (255,)
    L, M, S = t.CLUMP_L, t.CLUMP_M, t.CLUMP_S
    first = [
        (L, -8, -6), (L, 10, -4), (L, 28, -7), (L, 46, -4), (L, 64, -6), (M, 82, -2),
        (M, 160, -2), (L, 172, -6), (L, 190, -4), (L, 208, -7), (L, 226, -4), (L, 244, -6),
        (M, 0, 8), (L, 12, 6), (M, 30, 10), (L, 42, 7), (M, 60, 9), (L, 72, 6), (M, 88, 10),
        (M, 156, 9), (L, 166, 6), (M, 184, 10), (L, 196, 7), (M, 214, 9), (L, 226, 6), (M, 244, 10),
        (L, -4, 18), (M, 14, 22), (L, 26, 19), (S, 44, 26), (L, 52, 19), (M, 70, 22), (S, 86, 24), (M, 94, 14),
        (M, 150, 14), (S, 164, 24), (L, 172, 19), (M, 190, 22), (L, 204, 18), (S, 222, 26), (L, 230, 19), (M, 246, 22),
        (S, 6, 32), (S, 36, 34), (S, 62, 33), (S, 102, 24), (S, 180, 33), (S, 212, 34), (S, 240, 32), (S, 148, 26),
    ]
    second = []
    for (g, x, y) in first:
        second.append((g, x + 256, y + (3 if g is L else 1)))
    for (g, x) in ((L, 344), (L, 362), (M, 380), (M, 400), (L, 386), (S, 356), (M, 404)):
        second.append((g, x, -5 if g is L else 6))
    for (g, x, y) in first + second:
        blit(im, g, t.LEAF_PAL, x, y + 6, wrap=BW)
    return im


add("bg_canopy", canopy())   # drawn at y -6; the sky gap sits at x 92..168 of each 512

# ------------------------------------------------------------------ pack the atlas
def pack(items, width=1024):
    order = sorted(items.items(), key=lambda kv: (-kv[1].height, -kv[1].width, kv[0]))
    x = y = row_h = 0
    places = {}
    for name, im in order:
        w, h = im.width, im.height
        if x + w > width:
            x, y, row_h = 0, y + row_h + 1, 0
        places[name] = (x, y, w, h)
        x += w + 1
        row_h = max(row_h, h)
    height = y + row_h
    atlas = Image.new("RGBA", (width, height), (0, 0, 0, 0))
    for name, im in items.items():
        px, py, _, _ = places[name]
        atlas.paste(im, (px, py))
    return atlas, places


atlas, places = pack(frames)
os.makedirs(ASSETS, exist_ok=True)
atlas.save(os.path.join(ASSETS, "atlas.png"), optimize=True)
with open(os.path.join(ASSETS, "atlas.txt"), "w") as f:
    f.write("# name x y w h   (made by art/bake.py; do not edit)\n")
    for name in sorted(places):
        x, y, w, h = places[name]
        f.write(f"{name} {x} {y} {w} {h}\n")
    f.write(f"@waterfall {WATERFALL_X} {WATERFALL_TOP}\n")

# ------------------------------------------------------------------ launcher icon (adaptive foreground)
def icon():
    head = s.HEAD + s.SCARF
    g = grid(head, s.HERO_PAL, "icon")
    # 108 x 108 canvas, the face inside the 66 safe circle
    base = Image.new("RGBA", (36, 36), (0, 0, 0, 0))
    base.paste(g, (6, 10), g)
    leaf = grid(t.CLUMP_S, t.LEAF_PAL, "leaf")
    out = Image.new("RGBA", (36, 36), (0, 0, 0, 0))
    out.paste(leaf, (2, 3), leaf)
    out.paste(leaf, (24, 4), leaf)
    out.paste(base, (0, 0), base)
    return out


ic = icon()
for d, px_ in (("mdpi", 108), ("hdpi", 162), ("xhdpi", 216), ("xxhdpi", 324), ("xxxhdpi", 432)):
    p = os.path.join(RES, "mipmap-" + d)
    os.makedirs(p, exist_ok=True)
    ic.resize((px_, px_), Image.NEAREST).save(os.path.join(p, "ic_launcher_fg.png"), optimize=True)

print("atlas", atlas.size, len(places), "frames; waterfall top", WATERFALL_TOP)
