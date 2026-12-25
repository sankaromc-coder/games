"""Tonic's high-detail pixel art, built here and written out as Kotlin (ArtHD.kt).

Shapes (capsules, germ bodies) are lit from the top left and shaded in hard bands, the way pixel artists
shade by hand; faces, crowns, feelers and feet are placed pixel by pixel. Run:
    python3 tonic/tools/art.py <out.kt> [preview.png]
"""
import math, sys

W = 18  # one board cell, in art pixels

def grid(w, h): return [['.'] * w for _ in range(h)]

def shade_mask(mask, light=(-0.55, -0.75), bands=(0.62, 0.25, -0.35), spec=None):
    """mask: set of (x,y). Returns grid with o/d/c/l/h by a fake normal from distance to the edge."""
    xs = [p[0] for p in mask]; ys = [p[1] for p in mask]
    w = max(xs) + 2; h = max(ys) + 2
    g = grid(w, h)
    cx = (min(xs) + max(xs)) / 2; cy = (min(ys) + max(ys)) / 2
    rx = (max(xs) - min(xs)) / 2 + 0.5; ry = (max(ys) - min(ys)) / 2 + 0.5
    for (x, y) in mask:
        edge = any((x + dx, y + dy) not in mask for dx, dy in ((1, 0), (-1, 0), (0, 1), (0, -1)))
        if edge: g[y][x] = 'o'; continue
        nx = (x - cx) / rx; ny = (y - cy) / ry
        d = nx * light[0] + ny * light[1]
        t = 'h' if d > bands[0] else 'l' if d > bands[1] else 'c' if d > bands[2] else 'd'
        g[y][x] = t
    return g

def blit(dst, src, ox, oy, keep_transparent=True):
    for y, row in enumerate(src):
        for x, ch in enumerate(row):
            if ch == '.' and keep_transparent: continue
            yy, xx = oy + y, ox + x
            if 0 <= yy < len(dst) and 0 <= xx < len(dst[0]): dst[yy][xx] = ch

def put(dst, rows, ox, oy):
    blit(dst, [list(r) for r in rows], ox, oy)

def fit(g, w, h):
    out = grid(w, h)
    for y in range(min(h, len(g))):
        for x in range(min(w, len(g[0]))): out[y][x] = g[y][x]
    return out

# ------------------------------------------------------------------ capsules
def capsule_half(side):
    """side 'L': round end on the left, joined on the right."""
    g = grid(W, W)
    top, bot = 2, 15          # 14 rows thick
    r = 7.0
    cy = (top + bot) / 2
    for y in range(top, bot + 1):
        for x in range(W):
            # distance from the round end's centre
            ex = x - (r - 0.5) if side == 'L' else (W - 1 - x) - (r - 0.5)
            inside = True
            if ex < 0:
                inside = (ex * ex + (y - cy) ** 2) <= (r + 0.15) ** 2
            if not inside: continue
            g[y][x] = '?'
    mask = {(x, y) for y in range(W) for x in range(W) if g[y][x] == '?'}
    out = grid(W, W)
    for (x, y) in mask:
        open_side = (side == 'L' and x == W - 1) or (side == 'R' and x == 0)
        edge = any((x + dx, y + dy) not in mask for dx, dy in ((1, 0), (-1, 0), (0, 1), (0, -1)) if not ((side == 'L' and x + dx == W) or (side == 'R' and x + dx == -1)))
        if edge and not open_side:
            out[y][x] = 'o'; continue
        # cylinder shading by height, plus the round end
        ny = (y - cy) / 7.0
        ex = x - (r - 0.5) if side == 'L' else (W - 1 - x) - (r - 0.5)
        nx = min(0, ex) / r
        d = -0.85 * ny - 0.45 * nx * (1 if side == 'L' else -1) * -1
        d = -0.85 * ny + (0.4 * -nx if side == 'L' else -0.25 * -nx)
        t = 'h' if d > 0.62 else 'l' if d > 0.22 else 'c' if d > -0.45 else 'd'
        out[y][x] = t
        if open_side: out[y][x] = 'o' if side == 'R' else out[y][x]
    # specular glint on the upper part
    if side == 'L':
        for (x, y) in ((4, 5), (5, 5), (6, 5), (4, 6)):
            if out[y][x] not in '.o': out[y][x] = 'w'
    else:
        for (x, y) in ((3, 5), (4, 5)):
            if out[y][x] not in '.o': out[y][x] = 'w'
    return out

def single():
    g = grid(W, W)
    cx, cy, r = 8.5, 8.5, 7.1
    mask = {(x, y) for y in range(W) for x in range(W) if (x - cx) ** 2 + (y - cy) ** 2 <= r * r}
    s = shade_mask(mask)
    out = fit(s, W, W)
    for (x, y) in ((5, 5), (6, 5), (5, 6)):
        if out[y][x] not in '.o': out[y][x] = 'w'
    return out

# Shape marks (in the dark tone) for colour-blind players: round, pointy, square.
MARKS = [
    ["..mm..", ".mmmm.", "mmmmmm", "mmmmmm", ".mmmm.", "..mm.."],
    ["...m...", "..mmm..", "..mmm..", ".mmmmm.", ".mmmmm.", "mmmmmmm"],
    ["mmmmm", "mmmmm", "mmmmm", "mmmmm", "mmmmm"],
]

# ------------------------------------------------------------------ germs
def circle_mask(cx, cy, r, w=17, h=17):
    return {(x, y) for y in range(h) for x in range(w) if (x - cx) ** 2 + (y - cy) ** 2 <= r * r}

EYE_OPEN = ["kk", "wk", "kk", "kk"]        # tall oval with a shine
EYE_LOOK = ["kk", "kw", "kk", "kk"]
EYE_SHUT = ["..", "..", "kk", ".."]

def germ_red(frame, done=False):
    g = grid(17, 17)
    body = circle_mask(8, 10, 6.6)
    blit(g, shade_mask(body), 0, 0)
    # crown of three flames
    flames = [
        ["..o..", ".olo.", ".oco.", "ocdco"],
        [".o.", "olo", "oco"],
    ]
    f0 = frame == 0
    put(g, ["..o..", ".oho.", ".olo.", "olcco"] if f0 else [".o...", ".oho.", ".olo.", "olcco"], 6, 0)
    put(g, [".o.", "olo", "oco"] if f0 else ["o..", "olo", "oco"], 2, 2)
    put(g, [".o.", "olo", "oco"] if f0 else ["..o", "olo", "oco"], 12, 2)
    if done:
        put(g, ["k..k", ".kk.", ".kk.", "k..k"], 4, 8); put(g, ["k..k", ".kk.", ".kk.", "k..k"], 9, 8)
    else:
        e = EYE_OPEN if f0 else EYE_LOOK
        put(g, e, 5, 8); put(g, e, 10, 8)
        put(g, [".mm.", "mrrm", ".mm."] if f0 else ["mmmm", ".mm."], 7, 13)
    # feet
    put(g, ["oo.", "ooo"] if f0 else [".oo", "ooo"], 3, 15) if False else None
    for x in (4, 5, 11, 12): g[16][x] = 'o'
    if not f0: g[16][4] = '.'; g[16][12] = '.'; g[16][3] = 'o'; g[16][13] = 'o'
    return g

def germ_yellow(frame, done=False):
    g = grid(17, 17)
    # rounded triangle: apex at top, wide base
    mask = set()
    for y in range(2, 16):
        t = (y - 2) / 13.0
        half = 1.0 + t * 7.2
        for x in range(17):
            if abs(x - 8) <= half: mask.add((x, y))
    # round the bottom corners
    for (x, y) in list(mask):
        if y >= 14 and abs(x - 8) >= 7: mask.discard((x, y))
        if y == 15 and abs(x - 8) >= 6: mask.discard((x, y))
    blit(g, shade_mask(mask, light=(-0.5, -0.9), bands=(0.55, 0.15, -0.4)), 0, 0)
    g[1][8] = 'o'; g[0][8] = 'o' if frame == 0 else '.'
    if frame == 1: g[0][9] = 'o'
    if done:
        put(g, ["kkkkk"], 6, 9)
        put(g, [".k.k."], 6, 10)
    else:
        put(g, [".www.", "wwwww", "wwkkw", "wwkkw", ".www."] if frame == 0 else [".www.", "wwwww", "wkkww", "wkkww", ".www."], 6, 6)
        put(g, ["m...m", ".mmm."], 6, 12)
    for x in (4, 5, 11, 12): g[16][x] = 'o'
    if frame == 1: g[16][4] = '.'; g[16][12] = '.'; g[16][3] = 'o'; g[16][13] = 'o'
    return g

def germ_blue(frame, done=False):
    g = grid(17, 17)
    mask = set()
    for y in range(4, 16):
        for x in range(1, 16):
            cut = 2.5
            dx = max(0, max(1 + cut - x, x - (15 - cut)))
            dy = max(0, max(4 + cut - y, y - (15 - cut)))
            if dx * dx + dy * dy <= cut * cut + 0.6: mask.add((x, y))
    blit(g, shade_mask(mask, light=(-0.6, -0.7), bands=(0.6, 0.2, -0.38)), 0, 0)
    # feelers with round tips
    if frame == 0:
        put(g, ["ol", "oo", ".o", ".o"], 3, 0); put(g, ["lo", "oo", "o.", "o."], 12, 0)
    else:
        put(g, ["ol.", "oo.", ".o.", "..o"], 2, 0); put(g, [".lo", ".oo", ".o.", "o.."], 12, 0)
    if done:
        put(g, ["kkk"], 4, 9); put(g, ["kkk"], 10, 9)
        put(g, ["mmmmm"], 6, 12)
    else:
        e = EYE_OPEN if frame == 0 else EYE_LOOK
        put(g, e, 4, 7); put(g, e, 11, 7)
        put(g, ["m.....m", ".mmmmm.", "..rrr.."] if frame == 0 else ["m.....m", ".mmmmm."], 5, 11)
    for x in (3, 4, 12, 13): g[16][x] = 'o'
    if frame == 1: g[16][3] = '.'; g[16][13] = '.'; g[16][2] = 'o'; g[16][14] = 'o'
    return g

def pop(frame):
    g = grid(W, W)
    if frame == 0:
        pts = [(8, 3), (9, 3), (8, 14), (9, 14), (3, 8), (3, 9), (14, 8), (14, 9), (5, 5), (12, 5), (5, 12), (12, 12)]
        for x, y in pts: g[y][x] = 'l'
        for y in range(6, 12):
            for x in range(6, 12):
                if (x - 8.5) ** 2 + (y - 8.5) ** 2 <= 8: g[y][x] = 'h' if (x - 8.5) ** 2 + (y - 8.5) ** 2 <= 2.5 else 'l'
    else:
        for a in range(8):
            ang = a * math.pi / 4
            for rr in (6, 7, 8):
                x = int(round(8.5 + math.cos(ang) * rr)); y = int(round(8.5 + math.sin(ang) * rr))
                if 0 <= x < W and 0 <= y < W: g[y][x] = 'l' if rr < 8 else 'c'
        g[8][8] = g[9][9] = g[8][9] = g[9][8] = 'w'
    return g

# ------------------------------------------------------------------ output
def rows(g): return [''.join(r) for r in g]

def kt_sprite(g, indent="        "):
    return "Sprite(\n" + ",\n".join(f'{indent}    "{r}"' for r in rows(g)) + f",\n{indent})"

def main():
    out = sys.argv[1]
    parts = []
    L = capsule_half('L'); R = capsule_half('R')
    sprites = {
        'HALF_L': L, 'HALF_R': R, 'SINGLE': single(),
    }
    germs = [[germ_red(0), germ_red(1)], [germ_yellow(0), germ_yellow(1)], [germ_blue(0), germ_blue(1)]]
    done = [germ_red(0, True), germ_yellow(0, True), germ_blue(0, True)]
    pops = [pop(0), pop(1)]
    s = ["package com.umasankar.tonic.core", "",
         "// Written by tonic/tools/art.py: Tonic's high-detail pixel art. Change the script, not this file.", "",
         "object ArtHD {"]
    for k, g in sprites.items(): s.append(f"    val {k} = " + kt_sprite(g, "    "))
    s.append("    val GERM = arrayOf(")
    for c in germs: s.append("        arrayOf(" + ", ".join(kt_sprite(f, "            ") for f in c) + "),")
    s.append("    )")
    s.append("    val GERM_DONE = arrayOf(" + ", ".join(kt_sprite(f, "        ") for f in done) + ")")
    s.append("    val POP = arrayOf(" + ", ".join(kt_sprite(f, "        ") for f in pops) + ")")
    s.append("    val MARK = arrayOf(" + ", ".join("Sprite(" + ", ".join(f'"{r}"' for r in m) + ")" for m in MARKS) + ")")
    s.append("}")
    open(out, 'w').write("\n".join(s) + "\n")
    if len(sys.argv) > 2:
        preview(sys.argv[2], sprites, germs, done, pops)

PAL = [
    dict(o=(0x6E, 0x10, 0x1E), d=(0xB5, 0x22, 0x2E), c=(0xE8, 0x3A, 0x3E), l=(0xFF, 0x7A, 0x6E), h=(0xFF, 0xB8, 0xA8), m=(0x6E, 0x10, 0x1E), r=(0xFF, 0x7A, 0x6E)),
    dict(o=(0x7E, 0x4A, 0x00), d=(0xDA, 0x8E, 0x00), c=(0xFF, 0xBE, 0x10), l=(0xFF, 0xDD, 0x55), h=(0xFF, 0xF3, 0xB0), m=(0x7E, 0x4A, 0x00), r=(0xDA, 0x8E, 0x00)),
    dict(o=(0x10, 0x26, 0x6E), d=(0x1E, 0x4C, 0xC8), c=(0x30, 0x6E, 0xFF), l=(0x6E, 0x9E, 0xFF), h=(0xB4, 0xCE, 0xFF), m=(0x10, 0x26, 0x6E), r=(0xFF, 0x7A, 0x9E)),
]

def preview(path, sprites, germs, done, pops):
    from PIL import Image
    S = 10
    img = Image.new('RGB', (18 * 9 * S, 18 * 3 * S + 30), (0x17, 0x17, 0x1B))
    def draw(g, ox, oy, pal):
        for y, r in enumerate(g):
            for x, ch in enumerate(r):
                if ch == '.': continue
                col = pal.get(ch, (0xF3, 0xEF, 0xE6) if ch == 'w' else (0x0C, 0x0C, 0x0E))
                for yy in range(S):
                    for xx in range(S): img.putpixel(((ox + x) * S + xx, (oy + y) * S + yy), col)
    for c in range(3):
        oy = c * 18
        draw(sprites['HALF_L'], 0, oy, PAL[c]); draw(sprites['HALF_R'], 18, oy, PAL[c])
        m = MARKS[c]
        draw([list(r) for r in m], 9 - len(m[0]) // 2 - 1, oy + 9 - len(m) // 2, {'m': PAL[c]['o']})
        draw([list(r) for r in m], 27 - len(m[0]) // 2 + 1, oy + 9 - len(m) // 2, {'m': PAL[c]['o']})
        draw(sprites['SINGLE'], 38, oy, PAL[c])
        draw(germs[c][0], 58, oy, PAL[c]); draw(germs[c][1], 77, oy, PAL[c]); draw(done[c], 96, oy, PAL[c])
        draw(pops[0], 116, oy, PAL[c]); draw(pops[1], 136, oy, PAL[c])
    img.save(path)

main()
