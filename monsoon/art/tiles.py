# Hand-authored background tiles for the jungle runner mockup.
from sprites import NES, pal

# ---------------------------------------------------------------- sky
SKY_BANDS = [0x22, 0x23, 0x33, 0x35, 0x37]   # dawn, top to bottom

SUN_PAL = pal(A=0x38, B=0x37, C=0x30)
SUN = [   # top half of a low sun; the hills cover the rest
    "........AAAAAAAA........",
    ".....AAABBBBBBBBAAA.....",
    "....ABBBBBCCCCBBBBBA....",
    "...ABBBBCCCCCCCCBBBBA...",
    "..ABBBBCCCCCCCCCCBBBBA..",
    ".ABBBBCCCCCCCCCCCCBBBBA.",
    ".ABBBCCCCCCCCCCCCCCBBBA.",
    "ABBBBCCCCCCCCCCCCCCBBBBA",
    "ABBBCCCCCCCCCCCCCCCCBBBA",
    "ABBBCCCCCCCCCCCCCCCCBBBA",
    "ABBBBCCCCCCCCCCCCCCBBBBA",
    "ABBBBBCCCCCCCCCCCCBBBBBA",
]
CLOUD_PAL = pal(W=0x30, P=0x34, L=0x33)
CLOUD = [
    "..........WWWW..........",
    "....WWW..WWWWWWW........",
    "..WWWWWWWWWWWWWWWWW.....",
    ".WWWWWWWWWWWWWWWWWWWWW..",
    "PPWWWWWWWWWWWWWWWWWWWWWP",
    ".PPPPWWWWPPPPPWWWWPPPPP.",
    "...LPPPPPPLLLPPPPPPLL...",
    "......LLLL....LLLL......",
]
CLOUD_SMALL = [
    "....WWW.......",
    "..WWWWWWWW....",
    ".WWWWWWWWWWW..",
    "PPWWWPPPWWWWPP",
    ".LPPPLLLPPPPL.",
]

# ---------------------------------------------------------------- far hills
# Column heights (base36) above the hill baseline, hand set, 128 wide.
HILL_HEIGHTS = (
    "66778899aa" "bccdeeffgg" "ghhiijjjkk"   # 0-29
    "kkjjihhgfe" "deedcbba99" "998889 9abc"  # 30-59 (space removed below)
    "defghijklm" "nnooppqqqr" "rrrqqqppon"   # 60-89
    "mlkjihgffe" "ddcbbaa998" "8877776666"   # 90-119
    "66555566"                               # 120-127
).replace(" ", "")
HILL_PAL = pal(H=0x23, h=0x33, s=0x13)

# ---------------------------------------------------------------- jungle silhouette
# Distant tree crowns in deep indigo with a pink rim of dawn light (R).
CROWN_PAL = pal(I=0x03, R=0x13, P=0x24)
CROWN_A = [
    "...........RR...................",
    ".........RRIIR..................",
    "........RIIIIIR.........R.......",
    ".......RIIIIIIIR.......RIR......",
    ".....RRIIIIIIIIIR.....RIIIR.....",
    "....RIIIIIIIIIIIIR...RIIIIIR....",
    "...RIIIIIIIIIIIIIIRRRIIIIIIIR...",
    "..RIIIIIIIIIIIIIIIIIIIIIIIIIIR..",
    ".RIIIIIIIIIIIIIIIIIIIIIIIIIIIIR.",
    "RIIIIIIIIIIIIIIIIIIIIIIIIIIIIIIR",
    "IIIIIIIIIIIIIIIIIIIIIIIIIIIIIIII",
]
CROWN_B = [   # a palm and a low bush
    "......R.R.......................",
    "...RRRIRIRRR....................",
    "..RIIIIIIIIIR...................",
    ".RI..RIIIR..IR..................",
    "RI..RI.I.IR..IR.........RRRR....",
    "I..RI..I..IR..I.......RRIIIIRR..",
    "..RI...I...IR........RIIIIIIIIR.",
    "..I....I....I.......RIIIIIIIIIIR",
    "......RI...........RIIIIIIIIIIII",
    "......II..........RIIIIIIIIIIIII",
    "RRRRRRIIRRRRRRRRRRIIIIIIIIIIIIII",
]

# ---------------------------------------------------------------- banyan
# Pale grey banyan trunk, a braid of aerial roots grown together.
TRUNK_PAL = pal(L=0x10, M=0x00, D=0x0C, K=0x0F, G=0x1B)
TRUNK = [   # 24 wide, tiles vertically; braided strands, lit on the right
    "DDMMMDDMMMLDMMLLLDMLLLLD",
    "DDMMMDDMMMLDMMLLLDMLLLLD",
    "DDMMMMDMMMLDMMLLLLDMLLLD",
    "DDMMMMDMMMLLDMLLLLDMLLLD",
    "DDMMMMDDMMLLDMMLLLDMLLLD",
    "DDMMMDDMMMLLDMMLLLDMLLLD",
    "DDMMMDMMMMLDMMLLLLDMLLLD",
    "DDMMDDMMMLLDMMLLLDDMLLLD",
    "DDMMDMMMMLLDMLLLLDMLLLLD",
    "DDMMDMMMMLDDMLLLLDMLLLLD",
    "DDMMDDMMMLDMMLLLLDMLLLLD",
    "DDMMMDMMMLDMMLLLDDMLLLLD",
    "DDMMMDMMMLDMMLLLDMMLLLLD",
    "DDMMMDDMMLLDMLLLDMLLLLLD",
    "DDMMMMDMMLLDMLLLDMLLLLDD",
    "DDMMMDDMMMLDMMLLLDMLLLLD",
]
KNOTHOLE = [   # hollow in the trunk with a glint: a hidden bonus spot
    ".DDDD.",
    "DKKKKD",
    "KKKWKK",
    "KKWWWK",
    "DKKWKD",
    ".DDDD.",
]
KNOT_PAL = pal(D=0x2D, K=0x0F, W=0x38)
FLARE = [   # root flare at the base, 40 wide
    "........DMMLLMDMLLLMDDMLLMMDMLMD........",
    ".......DMMLLMDMLLLMDDMLLMMDMLMMD........",
    "......DMMLLMDDMLLMDKDMLLMMDMLLMMD.......",
    ".....DMMLLMD.DMLLMDKDMLLMDDMLLMMD.......",
    "....DMMLLMD..DMLLMDDMMLLMDDDMLLMMD......",
    "...DMMLLMD...DMLLMMDMLLLMD.DDMLLMMD.....",
    "..DMMLLMD...DMMLLMDDMLLMMD..DDMLLMMD....",
    ".DMMLLMD....DMLLMD.DMLLMD....DDMLLMMD...",
    "DMMLLMD....DMMLLMD.DMMLLMD....DDMLLMMD..",
    "DMLLMD....DMMLLMD...DMLLMMD....DDMLLMMD.",
    "DMLMD....DMMLLMD....DMMLLMD.....DDMLLMMD",
    "DMMD....DMMLLMD......DMLLMMD.....DDMLLMD",
]
ROOT_PAL = pal(D=0x2D, M=0x00, L=0x10)
ROOT_SEG = [   # aerial root, 3 wide, 8 tall, wiggles
    ".DM",
    ".DM",
    "DM.",
    "DM.",
    "DM.",
    ".DM",
    ".DM",
    ".DM",
]
ROOT_TIP = [
    ".DM",
    "DMD",
    "D.M",
    "D.M",
    "..D",
]

# Banyan canopy: big leaf clumps.
LEAF_PAL = pal(A=0x0A, D=0x0C, B=0x1A, C=0x2A, E=0x39)
CLUMP_L = [
    ".....CCCCC......",
    "...CCEECCCCC....",
    "..CEEEECCCCCC...",
    ".CEEECCCCCCBBC..",
    ".CEECCCCCCCBBBC.",
    "CCECCCCCCCBBBBBC",
    "CCCCCCCCCBBBBBBB",
    "BCCCCCCCBBBBBBBA",
    "BBCCCCBBBBBBBBAA",
    ".BBBBBBBBBBBAAA.",
    "..ABBBBBBBAAAA..",
    "....AAADDAAA....",
]
CLUMP_M = [
    "...CCCC.....",
    ".CCEECCCC...",
    "CEECCCCCBC..",
    "CECCCCCBBBC.",
    "CCCCCCBBBBBB",
    "BCCCCBBBBBBA",
    ".BBBBBBBBBAA",
    "..ABBBBBAAA.",
    "....ADDA....",
]
CLUMP_S = [
    "..CCC...",
    ".CEECC..",
    "CECCCBB.",
    "CCCCBBBB",
    ".BBBBBAA",
    "..ADDA..",
]

# ---------------------------------------------------------------- ground
GROUND_PAL = pal(G=0x29, g=0x1A, d=0x0A, R=0x17, r=0x07, L=0x27, P=0x37, K=0x08, S=0x10, s=0x00)
GRASS = [
    "...G......G.....",
    ".G.GG..G..GG..G.",
    "GGgGGG.GG.GgGGG.",
    "GgggGGGGgGGggGGG",
    "ggdgggGggggdgggg",
    "dgddgdgdgdgddgdd",
    "rdrdrrdrrdrdrrdr",
    "RRrRRRRrRRRRRrRR",
    "RRRRLRRRRRRRLRRR",
    "RRRRRRRrRRRRRRRR",
    "RRRRRRRRRRLLRRRR",
    "RrRRRRRRRLPLrRRR",
    "RRRRRRRRRRrrRRRR",
    "RRLRRRRRRRRRRRRr",
    "RRRRRRrRRRRRRRRR",
    "RRRRRRRRRRRRRRRR",
]
SOIL = [
    "RRRRRRRRRRRRRRRR",
    "RRRrRRRRRLRRRRRR",
    "RRRRRRRRRRRRRrRR",
    "RLLRRRRRRRRRRRRR",
    "LPLrRRRRRrRRRRRR",
    "RrrRRRRRRRRRRRLR",
    "RRRRRRRRRRRRRRRR",
    "RRRRRRrRRRRRRRRR",
    "RRRRRRRRRRRRLLRR",
    "RRrRRRRRRRRLPLrR",
    "RRRRRRRRRRRRrrRR",
    "RRRRRLRRRRRRRRRR",
    "RRRRRRRRRRRRRRRR",
    "rRRRRRRRRrRRRRRR",
    "RRRRRRRRRRRRRRrR",
    "RRRRRRRRRRRRRRRR",
]
SOIL_ROOT = [  # a buried root and a grey stone
    "RRRRRRRRRRRRRRRR",
    "RRRrRRRRRRRRRRRR",
    "RRRRRRRRRRRRRrRR",
    "KKRRRRRRRRRRRRRR",
    "rKKKRRRRRRRRRRRR",
    "RRrKKKRRRRRRRRRR",
    "RRRRrKKKKRRRRRRR",
    "RRRRRRrrKKKRRRRR",
    "RRRRRRRRRrKKKKRR",
    "RRRRRRRRRRRrrKKK",
    "RRRSSSRRRRRRRRrr",
    "RRSSSSsRRRRRRRRR",
    "RSSSSssrRRRRRRRR",
    "RsSSsssrRRRRRRRR",
    "RRssssrRRRRRRrRR",
    "RRRrrrRRRRRRRRRR",
]
SOIL_DEEP = [  # darker band near the bottom of the screen
    "RrRRRrRRRRrRRRrR",
    "rRrRrRrRrRrRrRrR",
    "rrrRrrrrrRrrrrRr",
    "rrrrrrrrrrrrrrrr",
    "rrKrrrrrrrrKrrrr",
    "rrrrrrrrrrrrrrrr",
    "rrrrrKrrrrrrrrrr",
    "rrrrrrrrrrrrrKrr",
]
GRASS_EDGE_L = [   # ground ends on its right: grass lip, soil curls under
    "...G......G.....",
    ".G.GG..G..GG....",
    "GGgGGG.GG.GgGG..",
    "GgggGGGGgGGgggG.",
    "ggdgggGggggdgggG",
    "dgddgdgdgdgddgdg",
    "rdrdrrdrrdrdrrdd",
    "RRrRRRRrRRRRRrr.",
    "RRRRLRRRRRRRRr..",
    "RRRRRRRrRRRRRr..",
    "RRRRRRRRRRLLRr..",
    "RrRRRRRRRLPLrr..",
    "RRRRRRRRRRrrRr..",
    "RRLRRRRRRRRRRr..",
    "RRRRRRrRRRRRRr..",
    "RRRRRRRRRRRRRr..",
]
GRASS_EDGE_R = [row[::-1] for row in GRASS_EDGE_L]
SOIL_EDGE_L = [r[:13] + "r.." if i % 1 == 0 else r for i, r in enumerate(SOIL)]
SOIL_EDGE_R = [r[::-1] for r in SOIL_EDGE_L]

# mossy stone block
STONE_PAL = pal(L=0x10, M=0x00, D=0x2D, K=0x0F, G=0x2A, g=0x1A, W=0x30)
STONE_MOSS = [
    ".G.G...G...G.G..",
    "GgGgG.GgG.GgGgG.",
    "gggggGgggGgggggG",
    "gMgggMggMgggMgMg",
    "MLLLLMLLLLLLMLLD",
    "MLWLLLMLLLLLLLLD",
    "MLLLLLLLLLLLLLMD",
    "MLLLLLLLMLLLLLLD",
    "MLLLLLLLLLLLLLLD",
    "MLLMLLLLLLLLLLLD",
    "MLLLLLLLLLLLMLLD",
    "MLLLLLLLLLLLLLLD",
    "MLLLLLLLLLLLLLLD",
    "MMLLLLLLLLLLLLMD",
    "DDMMMMMMMMMMMMDD",
    "KDDDDDDDDDDDDDDK",
]
STONE = [
    "MMMMMMMMMMMMMMMD",
    "MLLLLLLMLLLLLLLD",
    "MLWLLLLLLLLLLLLD",
    "MLLLLLLLLLLLLLMD",
    "MLLLLLLLLLLLLLLD",
    "MLLLLLMLLLLLLLLD",
    "MLLLLLLLLLLLLLLD",
    "MLLLLLLLLLLMLLLD",
    "MLLLLLLLLLLLLLLD",
    "MLLMLLLLLLLLLLLD",
    "MLLLLLLLLLLLLLLD",
    "MLLLLLLLLLLLLLLD",
    "MLLLLLLLLLLLLLLD",
    "MMLLLLLLLLLLLLMD",
    "DDMMMMMMMMMMMMDD",
    "KDDDDDDDDDDDDDDK",
]

# river
WATER_PAL = pal(F=0x30, C=0x2C, B=0x1C, D=0x0C, S=0x3C)
WATER_TOP = [
    "................",
    "....FF......FF..",
    "..FFCCFF..FFCCFF",
    "FFCCCCCCFFCCCCCC",
    "CCCBBCCCCCCBBCCC",
    "BBBBBBBCCBBBBBBB",
    "BBSBBBBBBBBBBSBB",
    "BBBBBBBBBBBBBBBB",
]
WATER = [
    "BBBBBBBBBBBBBBBB",
    "BBBBBBSBBBBBBBBB",
    "BBBBBBBBBBBBBBBB",
    "BDBBBBBBBBBDBBBB",
    "BBBBBBBBBBBBBBBB",
    "BBBBBBBBBBBBBSBB",
    "DBBBBDBBBBBBBBBB",
    "BBBBBBBBBDBBBBBB",
]
WATER_DEEP = [
    "DBDBDBDBDBDBDBDB",
    "BDBDBDBDBDBDBDBD",
    "DDDBDDDDDBDDDDDB",
    "DDDDDDDDDDDDDDDD",
]

# ferns and flowers on the ground line
FERN_PAL = pal(A=0x0A, C=0x1A, E=0x2A, P=0x25, p=0x35)
FERN = [
    "......E.........",
    "..E..ECE...E....",
    ".ECE.ECE..ECE..E",
    "..ECECEC.ECE..EC",
    "E..ECCECECEC.ECE",
    "EE..CECCECEC.CE.",
    ".ECE.CCACCCEECE.",
    "..ECECAACACCEC..",
    "...ECCAAAACCE...",
    "....CCAAAACC....",
]
FLOWER = [
    ".pPp.",
    "pPpPp",
    ".pPp.",
    "..C..",
    ".CCC.",
]

# firefly / spark
SPARK_PAL = pal(Y=0x39, W=0x30, G=0x29)
SPARK = [
    "..Y..",
    ".YWY.",
    "YWWWY",
    ".YWY.",
    "..Y..",
]
SPARK_SMALL = [
    ".G.",
    "GWG",
    ".G.",
]
