# Builds level 1 ("Banyan dawn") as a text map: 14 rows, one character per 16-pixel column.
# Run:  python3 level1.py   (writes ../src/main/assets/levels/1.txt)
#
# Tiles:    # ground   = stone   g carved glyph stone (hit from below)   - root bridge (stand on top)   ~ water
# Things:   @ start   b burr   B hopping burr   m moth   c crab (in water)   r mossy stone (trips you)   n thorns
#           o mango   l lychee   K kite   S swing root (the grab point)   T banyan trunk (left column)
#           H knothole in the trunk above (hit it with a seed)   P checkpoint pole   G gate (the end)
#           L lily pad (on water)   f fern   * flower   v near leaves (in front of everything)
import os

W = 236
ROWS = 14
GROUND = 11
m = [["."] * W for _ in range(ROWS)]


def put(c, r, ch):
    m[r][c] = ch


def ground(c0, c1, top=GROUND):
    for c in range(c0, c1 + 1):
        for r in range(top, ROWS):
            m[r][c] = "#"


def water(c0, c1, top=GROUND):
    for c in range(c0, c1 + 1):
        for r in range(top, ROWS):
            m[r][c] = "~"


def stones(c0, c1, r):
    for c in range(c0, c1 + 1):
        m[r][c] = "="


def column(c, r_top, r_bottom, ch="="):
    for r in range(r_top, r_bottom + 1):
        m[r][c] = ch


def bridge(c0, c1, r):
    for c in range(c0, c1 + 1):
        m[r][c] = "-"


def fruit_arc(c0, r, kinds):
    for i, k in enumerate(kinds):
        put(c0 + i, r, k)


# ---- 1. first steps: flat ground, a trunk, fruit, one burr, a mossy stone
ground(0, 33)
put(3, 10, "@")
put(1, 10, "f")
put(6, 10, "*")
put(5, 10, "T")
fruit_arc(9, 9, "ooo")
put(14, 10, "*")
put(17, 10, "f")
put(20, 10, "b")
put(25, 10, "r")
put(28, 10, "T")
put(29, 8, "l")
put(31, 10, "*")

# ---- 2. a small gap, a step up, the first moth
ground(36, 52, 10)          # pit at 34-35, then a step up
put(37, 9, "f")
put(39, 6, "o")
put(40, 6, "o")
put(42, 6, "m")
put(45, 9, "b")
stones(47, 49, 7)            # a stone ledge with fruit on top
put(48, 6, "l")
put(51, 9, "*")
ground(53, 62)               # step back down
put(55, 10, "r")
put(58, 10, "b")
put(60, 10, "T")
put(61, 7, "H")              # knothole: a golden mango inside
put(62, 10, "f")

# ---- 3. the first river, with a crab
water(63, 65)
put(64, 12, "c")
put(64, 8, "l")
ground(66, 80)
put(67, 10, "*")
put(70, 10, "b")
put(73, 10, "b")
put(75, 8, "o")
put(76, 7, "o")
put(77, 8, "o")
put(79, 10, "r")

# ---- 4. the kite on a stone shelf, thorns, a bridge over a pit
stones(82, 84, 9)            # a stone step with the kite on top
ground(81, 87)
put(83, 8, "K")
put(86, 10, "n")
put(88, 9, "m")
put(83, 10, "f")
# pit 88-92 with a root bridge in the middle
bridge(89, 91, 9)
put(90, 8, "o")
ground(93, 108)
put(95, 10, "b")
put(97, 6, "m")
put(99, 10, "n")
put(100, 10, "n")
put(102, 8, "l")
put(103, 7, "l")
put(104, 10, "T")
put(107, 10, "B")

# ---- 5. checkpoint
put(110, 10, "P")
ground(109, 116)
put(113, 10, "f")
put(115, 10, "*")

# ---- 6. the wide river: swing roots and lily pads, crabs below
water(117, 130)
put(119, 7, "S")
put(123, 11, "L")
put(124, 11, "L")
put(126, 7, "S")
put(129, 11, "L")
put(130, 11, "L")
put(121, 12, "c")
put(127, 12, "c")
put(122, 5, "o")
put(125, 5, "l")
ground(131, 150)
put(132, 10, "f")
put(135, 10, "r")
put(138, 10, "b")
put(140, 10, "T")
put(144, 7, "g")             # carved glyph stone: hit it from below
put(143, 7, "=")
put(145, 7, "=")
put(147, 10, "B")
put(149, 10, "*")

# ---- 7. stone stairs, thorns between, moths overhead
ground(151, 170, 10)
column(154, 9, 9)
put(157, 9, "n")
stones(160, 162, 7)
put(161, 6, "o")
put(158, 5, "m")
put(163, 9, "b")
put(165, 9, "r")
put(167, 4, "m")
put(169, 9, "f")

# ---- 8. pits and bridges, a last river
ground(171, 176)
put(174, 10, "B")
bridge(178, 180, 9)          # pit 177-181
put(179, 8, "l")
ground(182, 190)
put(184, 10, "n")
put(187, 10, "b")
put(189, 7, "m")
water(191, 193)
put(192, 12, "c")
put(192, 8, "o")
ground(194, 205)
put(197, 10, "T")
put(200, 10, "r")
put(203, 10, "b")
bridge(207, 209, 9)          # pit 206-210
put(208, 8, "o")

# ---- 9. the gate
ground(211, W - 1)
put(213, 10, "*")
put(216, 10, "f")
put(220, 10, "G")            # left pillar; the gate is 4 columns wide
put(227, 10, "f")
put(230, 10, "*")

# near leaves in a few places
for c in (12, 46, 74, 101, 137, 166, 199, 225):
    put(c, 13, "v")

rows = ["".join(r) for r in m]
for r in rows:
    assert len(r) == W
out = os.path.join(os.path.dirname(os.path.abspath(__file__)), "..", "src", "main", "assets", "levels")
os.makedirs(out, exist_ok=True)
with open(os.path.join(out, "1.txt"), "w") as f:
    f.write("name Banyan Dawn\n")
    f.write("\n".join(rows) + "\n")
print("\n".join(r[:120] for r in rows))
print()
print("\n".join(r[120:] for r in rows))
