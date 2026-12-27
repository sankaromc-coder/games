# 16-bit background art, hand-placed on a grid.
from sprites16 import P

def mirror(rows):
    """Left halves written by hand, mirrored to full width."""
    return [r + r[::-1] for r in rows]

# ---------------------------------------------------------------- sky ramp anchors (per scanline, like HDMA)
SKY_ANCHORS = [
    (0, (56, 48, 136)),
    (40, (104, 88, 200)),
    (78, (176, 136, 224)),
    (102, (240, 160, 192)),
    (122, (255, 200, 176)),
    (140, (255, 232, 184)),
]

SUN_PAL = P(a=(255, 216, 160), b=(255, 236, 192), c=(255, 252, 232))
SUN = mirror([
    "..........aaaaaaaa",
    ".......aaabbbbbbbb",
    ".....aabbbbbbbbbbb",
    "....abbbbbcccccccc",
    "...abbbbcccccccccc",
    "..abbbcccccccccccc",
    "..abbccccccccccccc",
    ".abbcccccccccccccc",
    ".abbcccccccccccccc",
    "abbccccccccccccccc",
    "abbccccccccccccccc",
    "abcccccccccccccccc",
    "abcccccccccccccccc",
    "abcccccccccccccccc",
])

CLOUD_PAL = P(w=(255, 248, 240), p=(248, 208, 224), l=(216, 176, 224), d=(176, 144, 208))
CLOUD_A = [
    "...............wwww.....................",
    "...........ww.wwwwwww...................",
    ".........wwwwwwwwwwwwww.....wwww........",
    "......wwwwwwwwwwwwwwwwwww.wwwwwwww......",
    "....wwwwwwwwwwwwwwwwwwwwwwwwwwwwwwww....",
    "..pwwwwwwwwwwwwwwwwwwwwwwwwwwwwwwwwwwp..",
    ".ppwwwwwwwwwwwwwwwwwwwwwwwwwwwwwwwwwwpp.",
    "pppppwwwwwwwwppppwwwwwwwwwpppwwwwwpppppp",
    "lpppppppwwwppppppppwwwwpppppppppppppppl.",
    "..llllppppppppllllpppppppppllllpppplll..",
    "...dllllllllllddlllllllllllddlllllld....",
    "......dddddd......dddddddd....dddd......",
]
CLOUD_B = [
    ".......wwww..........",
    "....wwwwwwwww........",
    "..wwwwwwwwwwwwwww....",
    ".pwwwwwwwwwwwwwwwwp..",
    "ppppwwwwppppwwwwpppp.",
    ".llpppppppllpppppll..",
    "...dllllldddlllldd...",
]

# far range and near range
FAR_PAL = P(r=(240, 208, 248), L=(208, 168, 236), M=(176, 136, 224), D=(152, 116, 208))
NEAR_PAL = P(r=(216, 160, 232), L=(160, 112, 208), M=(128, 88, 192), D=(100, 68, 168))

WATERFALL_PAL = P(w=(255, 255, 255), c=(200, 232, 248), b=(144, 184, 232))
WATERFALL_COLS = ["wcbw", "cwwb", "bwcw", "wbwc", "cwbw", "wwcb"]   # cycles down the fall

MIST_PAL = P(I=(128, 96, 200), R=(184, 144, 228), P=(184, 144, 228))
JUNGLE_PAL = P(I=(56, 44, 120), R=(112, 80, 176), P=(232, 136, 184))

# ---------------------------------------------------------------- banyan
TRUNK_PAL = P(k=(32, 36, 56), D=(64, 68, 92), M=(112, 112, 124), L=(164, 158, 156), H=(212, 204, 188),
              g=(64, 112, 56), G=(112, 168, 72), y=(176, 208, 96))
STRANDS = ["kDDMMD", "kDMMLD", "kDMMLL", "kDMLLH", "kMLLHD"]   # five braided strands, lit from the right
GROOVE_SHIFT = [0, 0, 1, 1, 1, 0, 0, -1, -1, -1, 0, 0, 1, 1, 0, 0]  # wobble per row
MOSS = [
    "..gG....",
    ".gGyGg..",
    "gGGGyGg.",
    ".gGGGg..",
    "..gg.g..",
    "...g....",
]
KNOT_PAL = P(D=(64, 68, 92), k=(16, 16, 24), y=(255, 232, 120), w=(255, 255, 255))
KNOTHOLE = [
    "..DDDD..",
    ".DkkkkD.",
    "DkkkkkkD",
    "Dkkkykkk",
    "Dkkywykk",
    "Dkkkykkk",
    ".DkkkkD.",
    "..DDDD..",
]
FLARE = [   # root flare, 48 wide: strands fanning into the ground
    "........kDDMMDkDMMLDkDMMLLkDMLLHkMLLHDk.........",
    ".......kDDMMDkDMMLDkkDMMLLkDMLLHkkMLLHDk........",
    "......kDDMMDk.kDMMLDkDMMLLkDMLLHk.kMLLHDk.......",
    ".....kDDMMDk..kDMMLDkDMMLLkDMLLHk..kMLLHDk......",
    "....kDDMMDk..kDMMLDk.kDMMLLkDMLLHk..kMLLHDk.....",
    "...kDDMMDk...kDMMLDk.kDMMLLkkDMLLHk..kMLLHDk....",
    "..kDDMMDk...kDMMLDk..kDMMLLk.kDMLLHk..kMLLHDk...",
    ".kDDMMDk....kDMMLDk..kDMMLLk..kDMLLHk..kMLLHDk..",
    "kDDMMDk....kDMMLDk...kDMMLLk...kDMLLHk..kMLLHDk.",
    "kDMMDk....kDMMLDk....kDMMLLk....kDMLLHk..kMLLHDk",
]
ROOT_PAL = P(k=(48, 48, 64), M=(120, 116, 124), L=(176, 168, 160))
ROOT_SEG = [
    ".kML",
    ".kML",
    "kML.",
    "kML.",
    "kML.",
    ".kML",
    ".kML",
    ".kML",
]
ROOT_TIP = [
    ".kML",
    "kMkL",
    "kM.L",
    "k..L",
    "k...",
]
SWING_LOOP = [
    "..kML.",
    ".kM.LL",
    "kM...L",
    "kM...L",
    "kM..LL",
    ".kMML.",
]
SWING_TUFT = [   # leaves where the swing root can be grabbed
    ".EC..CE.",
    "ECCBBCCE",
    ".CBAABC.",
    "..B..B..",
]

# ---------------------------------------------------------------- canopy
LEAF_PAL = P(D=(16, 56, 48), A=(24, 88, 56), B=(40, 128, 64), C=(80, 176, 72), E=(152, 216, 88), F=(216, 240, 136))
CLUMP_L = [
    ".......FEE.EF.......",
    "....EFEECCECCEE.....",
    "...ECCCCCCCCCCCE....",
    "..ECCEECCCCCCCCBE...",
    ".ECCEFECCCCCCCBBBE..",
    ".CCEEECCCCCCCBBBBC..",
    "ECCCECCCCCCCBBBBBBC.",
    "CCCCCCCCCCBBBBBBBBBC",
    "BCCCCCCCBBBBBBBBBBAB",
    "BBCCCCBBBBBBBBBBBAAB",
    ".BBBBBBBBBBBBBAAAAA.",
    "..ABBBBBBBBBAAAADA..",
    "...AABABBAAAADDDA...",
    ".....AADAADDDA......",
]
CLUMP_M = [
    "....FE.EF.....",
    "..EFECCECE....",
    ".ECCECCCCCE...",
    "ECCEFCCCCBBE..",
    "CCCECCCCBBBBC.",
    "BCCCCCCBBBBBBC",
    "BBCCCBBBBBBBAB",
    ".ABBBBBBBBAAA.",
    "..AABBBAAADA..",
    "....AADDDA....",
]
CLUMP_S = [
    "...FE.E...",
    ".EECCECE..",
    "ECEFCCCBE.",
    "CCECCCBBBC",
    "BCCCCBBBAB",
    ".ABBBBAAA.",
    "..AADDA...",
]

# ---------------------------------------------------------------- ground
GROUND_PAL = P(
    t=(224, 248, 120), G=(144, 216, 64), g=(72, 168, 56), j=(40, 112, 48), J=(24, 72, 40),
    H=(248, 160, 96), R=(216, 100, 52), r=(168, 68, 40), q=(116, 44, 32), Q=(72, 28, 28),
    S=(192, 184, 176), s=(136, 128, 128), x=(84, 76, 84), Y=(255, 216, 120),
)
GRASS = [   # 16 x 16: blades over the lip, then laterite
    "..t.......t.....",
    "..G..t...tG..t..",
    ".tGG.G.t.GGt.Gt.",
    "tGGGtGtGtGGGGGGt",
    "GGgGGGGGGGgGGGGG",
    "gGggGgGGgGggGgGg",
    "ggjgggggjgggjggg",
    "jgjjgjgjjgjjgjjg",
    "JjJJjJJjJJjJJjJJ",
    "qJqJqqJqqJqJqqJq",
    "RRRqRRRRqRRRRRqR",
    "RHRRRRRRRRHRRRRR",
    "RRRRRRrRRRRRRrRR",
    "RRRrRRRRRRRRRRRR",
    "RRRRRRRRRRRrRRRR",
    "RrRRRRRRRRRRRRRR",
]
SOIL_A = [
    "RRRRRRRRRRRRRRRR",
    "RRRrRRRRRHRRRRRR",
    "RRRRRRRRRRRRRrRR",
    "RHHRRRRRRRRRRRRR",
    "HYHrRRRRRrRRRRRR",
    "RrrRRRRRRRRRRRHR",
    "RRRRRRRRRRRRRRRR",
    "RRRRRRrRRRRRRRRR",
    "rRRRRRRRRRRRHHRR",
    "RRrRRRRRRRRHYHrR",
    "RRRRRRRrRRRRrrRR",
    "RRRRRHRRRRRRRRRR",
    "RRRRRRRRRRRRRRRr",
    "rRRRRRRRRrRRRRRR",
    "RRRRRRRRRRRRRRrR",
    "RRRRrRRRRRRRRRRR",
]
SOIL_STONES = [   # lower band: darker laterite with a few buried stones
    "rRRrRRRRrRRRRrRR",
    "RrRRRrRRRRrRRRRR",
    "rRSSrRRRrRRRrRRr",
    "RSSssrRRRRrRRRRr",
    "rSsssrrRRrRRRRrr",
    "rrssxrrrRRrrrRrr",
    "rrrxxrrrrrrrrrrq",
    "qrrrrrqrrrqqrrqq",
    "qqrrqqqrrqqqqqqq",
    "qqqqqqqqqqqqqsSq",
    "qqqqqqqqqqqqsSSs",
    "qqqrqqqqqqqqxssx",
    "qqqqqqqqqqqqqxxq",
    "qqqqqqqqrqqqqqqq",
    "qqqqqqqqqqqqqqrq",
    "qQqqqqqQqqqqqqqq",
]
SOIL_LOW = [
    "rRRrRRRRrRRRRrRR",
    "RrRRRrRRRRrRRRRR",
    "rRRRrRRRrRRRrRRr",
    "RRRrrRRRRRrRRRRr",
    "rRrrrrrRRrRRRRrr",
    "rrrrrrrrRRrrrRrr",
    "rrrrrrrrrrrrrrrq",
    "qrrrrrqrrrqqrrqq",
    "qqrrqqqrrqqqqqqq",
    "qqqqqqqqqqqqqqqq",
    "qqqqrqqqqqqqqqqq",
    "qqqqqqqqqqqqqqqq",
    "qqqqqqqqqqqqqqqq",
    "qqqqqqqqrqqqqqqq",
    "qqqqqqqqqqqqqqrq",
    "qQqqqqqQqqqqqqqq",
]
SOIL_DEEP = [
    "qQqQqqQqqQqQqqQq",
    "QqQQqQQqQQqQQqQQ",
    "QQQQQQQQQQQQQQQQ",
    "QQqQQQQQQQQQqQQQ",
    "QQQQQQQQQQQQQQQQ",
    "QQQQQQqQQQQQQQQQ",
    "QQQQQQQQQQQQQQQQ",
    "QQQQQQQQQQQQQQQQ",
    "QQQQQQQQQQQQQQQQ",
    "QQQQQQQQQQQQQQQQ",
    "QQQQQQQQQQQQQQQQ",
    "QQQQQQQQQQQQQQQQ",
    "QQQQQQQQQQQQQQQQ",
    "QQQQQQQQQQQQQQQQ",
    "QQQQQQQQQQQQQQQQ",
    "QQQQQQQQQQQQQQQQ",
]

# ---------------------------------------------------------------- water
WATER_PAL = P(w=(255, 255, 255), p=(255, 208, 216), c=(176, 240, 232), C=(96, 204, 212),
              B=(48, 152, 184), b=(32, 104, 152), d=(24, 64, 112), e=(16, 40, 80))
WATER_TOP = [
    "................",
    "....ww......ww..",
    "..wwccww..wwccww",
    "wwccCCccwwccCCcc",
    "cCCCCCCCCCCCCCCC",
    "CCpCCCCCCpCCCCCC",
    "CCCCCCBCCCCCCBCC",
    "BCCBBCCCBBCCCCBB",
]
WATER = [
    "BBBBBBBBBBBBBBBB",
    "BBBpBBBBBBBBBBBB",
    "BBBBBBBBBBBpBBBB",
    "BbBBBBBBBBBBBBbB",
    "bBBBBbBBBbBBBBBB",
    "bbbBbbbbBbbbBbbb",
    "bbbbbbcbbbbbbbbb",
    "bbbbbbbbbbbbbbbb",
    "bdbbbbbbbdbbbbbb",
    "dbdbbdbdbbdbdbbd",
    "ddddbddddddddbdd",
    "dddddddddddddddd",
    "deddddddedddddde",
    "edededdeedededed",
    "eeeeeeeeeeeeeeee",
    "eeeeeeeeeeeeeeee",
]
LILY_PAL = P(A=(24, 88, 56), B=(40, 128, 64), C=(80, 176, 72), E=(152, 216, 88),
             p=(255, 176, 208), P=(240, 112, 168), w=(255, 240, 248), y=(255, 216, 96))
LILY = [
    "......pwp.......",
    ".....pPyPp......",
    "...CCCPpPCCC.CC.",
    ".CEECCCCCCCCCBBC",
    "CEECCCCCCCCCCBBB",
    "BCCCCCCCCCCCBBBB",
    ".BBBBBBBBBBBBBA.",
    "...AAAAAAAAAA...",
]

# ---------------------------------------------------------------- carved stone platform
STONE_PAL = P(h=(232, 228, 216), L=(192, 186, 176), M=(150, 144, 140), D=(104, 98, 104), k=(56, 52, 64),
              g=(72, 168, 56), G=(144, 216, 64), t=(224, 248, 120), j=(40, 112, 48))
STONE_TOP = [
    "..t.....t..t....",
    ".tG.t..tGt.Gt.t.",
    "tGGtGttGGGtGGtGt",
    "GgGGgGGgGgGGgGGg",
    "gjggjgjgjggjgjgj",
    "hLjLLhLjLLLLjLLD",
    "hLLjLLLLLjLLLLMD",
    "hLLLLLjLLLLLLLMD",
    "hLLLLLLLLLLjLLMD",
    "hLLLLLLLLLLLLLMD",
    "hLLMLLLLLLLLLLMD",
    "hLLLLLLLLLMLLLMD",
    "hLLLLLLLLLLLLLMD",
    "hMLLLLLLLLLLLMMD",
    "DMMMMMMMMMMMMMMD",
    "kDDDDDDDDDDDDDDk",
]
STONE_GLYPH = [  # carved spiral, an old marker of a hidden spot
    "hhhhhhhhhhhhhhhD",
    "hLLLLLLLLLLLLLMD",
    "hLLLDDDDDDLLLLMD",
    "hLLDhhhhhhDLLLMD",
    "hLDhLLLLLLhDLLMD",
    "hLDhLDDDDLhDLLMD",
    "hLDhLDhhDLhDLLMD",
    "hLDhLDhLLLhDLLMD",
    "hLDhLLDDDDhDLLMD",
    "hLDhLLLLLLLDLLMD",
    "hLLDhhhhhhDLLLMD",
    "hLLLDDDDDDLLLLMD",
    "hLLLLLLLLLLLLLMD",
    "hMLLLLLLLLLLLMMD",
    "DMMMMMMMMMMMMMMD",
    "kDDDDDDDDDDDDDDk",
]
STONE = [
    "hhhhhhhhhhhhhhhD",
    "hLLLLLLLLLLLLLMD",
    "hLLLLLLLLLLLLLMD",
    "hLLLLLMLLLLLLLMD",
    "hLLLLLLLLLLLLLMD",
    "hLLLLLLLLLLLLLMD",
    "hLLLLLLLLLLMLLMD",
    "hLLLLLLLLLLLLLMD",
    "hLLMLLLLLLLLLLMD",
    "hLLLLLLLLLLLLLMD",
    "hLLLLLLLLLLLLLMD",
    "hLLLLLLMLLLLLLMD",
    "hLLLLLLLLLLLLLMD",
    "hMLLLLLLLLLLLMMD",
    "DMMMMMMMMMMMMMMD",
    "kDDDDDDDDDDDDDDk",
]
MOSS_DRIP = [
    "gGGgGGg",
    ".gjgjg.",
    ".j.g.j.",
    "...j...",
]

# ---------------------------------------------------------------- plants
FERN_PAL = P(A=(24, 88, 56), B=(40, 128, 64), C=(80, 176, 72), E=(152, 216, 88),
             p=(255, 176, 208), P=(232, 96, 152), y=(255, 216, 96))
FERN = [
    "........E...........",
    "...E...ECE.....E....",
    "..ECE..ECE....ECE..E",
    "...ECE.ECE...ECE..EC",
    "E...ECECEC..ECE..ECE",
    "EE...ECCEC.ECE..ECE.",
    ".ECE..ECCECCEC.ECE..",
    "..ECEE.CCBCCECECE...",
    "...ECCEBCBBCCCCE....",
    "....ECCBBABBCCE.....",
    ".....CBBAAABBC......",
    "......BAAAAAB.......",
]
FLOWER = [
    ".pPp.",
    "pPyPp",
    ".pPp.",
    "..C..",
    ".CBC.",
]
# dark foreground leaves, the nearest layer
FG_PAL = P(k=(10, 24, 22), K=(20, 44, 38), m=(36, 72, 52))
FG_LEAF = [
    "......................kkkk....",
    "..................kkkkKKKk....",
    "...............kkkKKKKKKKk....",
    ".............kkKKKKKKKKKmk....",
    "...........kkKKKKKKKKKKmKk....",
    "..........kKKKKKKKKKKKmKKk....",
    ".........kKKKKKKKKKKKmKKKk....",
    "........kKKKKKKKKKKmmKKKk.....",
    ".......kKKKKKKKKKKmKKKKKk.....",
    "......kKKKKKKKKKmmKKKKKk......",
    "......kKKKKKKKKmKKKKKKKk......",
    ".....kKKKKKKKmmKKKKKKKk.......",
    ".....kKKKKKKmKKKKKKKKk........",
    ".....kKKKKKmKKKKKKKKk.........",
    "....kKKKKmmKKKKKKKkk..........",
    "....kKKKmKKKKKKKkk............",
    "....kKKmKKKKKkkk..............",
    "....kKmKKKkkk.................",
    "...kkmkkkk....................",
    "..kmk.........................",
    ".kmk..........................",
    "kmk...........................",
    "mk............................",
    "k.............................",
]

# ---------------------------------------------------------------- HUD
HUD_PAL = P(w=(255, 255, 255), k=(24, 20, 32), y=(255, 216, 96), Y=(248, 176, 40),
            G=(152, 224, 88), g=(56, 152, 56), j=(24, 88, 48), d=(96, 104, 96), D=(56, 60, 64),
            f=(200, 192, 176), F=(120, 112, 104))
PORTRAIT_FRAME = [   # 20 x 20 frame around the hero's face
    ".kkkkkkkkkkkkkkkkkk.",
    "kffffffffffffffffffk",
    "kfFFFFFFFFFFFFFFFFfk",
    "kfF..............Ffk",
    "kfF..............Ffk",
    "kfF..............Ffk",
    "kfF..............Ffk",
    "kfF..............Ffk",
    "kfF..............Ffk",
    "kfF..............Ffk",
    "kfF..............Ffk",
    "kfF..............Ffk",
    "kfF..............Ffk",
    "kfF..............Ffk",
    "kfF..............Ffk",
    "kfF..............Ffk",
    "kfF..............Ffk",
    "kfFFFFFFFFFFFFFFFFfk",
    "kffffffffffffffffffk",
    ".kkkkkkkkkkkkkkkkkk.",
]
LEAF_ON = [
    ".....kk.",
    "....kGGk",
    "...kGGgk",
    "..kGGgjk",
    ".kGGgjk.",
    "kGgjjk..",
    "kgjkk...",
    ".kk.....",
]
LEAF_OFF = [
    ".....kk.",
    "....kddk",
    "...kddDk",
    "..kddDDk",
    ".kdDDDk.",
    "kdDDDk..",
    "kDDkk...",
    ".kk.....",
]
