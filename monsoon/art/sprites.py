# Hand-authored pixel art for the jungle runner mockup.
# Every sprite is a grid of characters; each character is one pixel.
# '.' is transparent. Colours come from the NES 2C02 master palette.

NES = {
    0x00:(124,124,124),0x01:(0,0,252),0x02:(0,0,188),0x03:(68,40,188),0x04:(148,0,132),
    0x05:(168,0,32),0x06:(168,16,0),0x07:(136,20,0),0x08:(80,48,0),0x09:(0,120,0),
    0x0A:(0,104,0),0x0B:(0,88,0),0x0C:(0,64,88),0x0F:(0,0,0),
    0x10:(188,188,188),0x11:(0,120,248),0x12:(0,88,248),0x13:(104,68,252),0x14:(216,0,204),
    0x15:(228,0,88),0x16:(248,56,0),0x17:(228,92,16),0x18:(172,124,0),0x19:(0,184,0),
    0x1A:(0,168,0),0x1B:(0,168,68),0x1C:(0,136,136),0x1D:(0,0,0),
    0x20:(248,248,248),0x21:(60,188,252),0x22:(104,136,252),0x23:(152,120,248),0x24:(248,120,248),
    0x25:(248,88,152),0x26:(248,120,88),0x27:(252,160,68),0x28:(248,184,0),0x29:(184,248,24),
    0x2A:(88,216,84),0x2B:(88,248,152),0x2C:(0,232,216),0x2D:(120,120,120),
    0x30:(252,252,252),0x31:(164,228,252),0x32:(184,184,248),0x33:(216,184,248),0x34:(248,184,248),
    0x35:(248,164,192),0x36:(240,208,176),0x37:(252,224,168),0x38:(248,216,120),0x39:(216,248,120),
    0x3A:(184,248,184),0x3B:(184,248,216),0x3C:(0,252,252),
}

def pal(**kw):
    return {k: NES[v] for k, v in kw.items()}

# ---------------------------------------------------------------- hero
# A kid in a yellow monsoon raincoat with the hood up, teal satchel,
# red rain boots, and a sling. Facing right.
HERO_PAL = pal(K=0x0F, Y=0x28, O=0x17, S=0x36, s=0x27, T=0x1C, R=0x06, W=0x30)

HERO_HEAD = [
    ".....KKKKK......",
    "...KKYYYYYKK....",
    "..KYYYYYYYYYK...",
    ".KYYWWYYYYYYYK..",
    ".KYWYYYYKKKKKK..",
    "KOYYYYYKSSSSSSK.",
    "KOYYYYYKSSSSKSK.",
    "KOYYYYYKSSSSKSSK",
    "KOYYYYYKsSSSSSK.",
    ".KOYYYYYKSSSKK..",
]
# scarf row + coat (8 rows): satchel on the back, swinging sleeve
HERO_TORSO_RUN_A = [   # arm swung forward
    "KTTTTTTTTTTTK...",
    ".KKTKKYYYYYYK...",
    "KKKKOYYYKYYYK...",
    "KTTKOYYKOKYYK...",
    "KTYKOYYKOOKYKK..",
    "KTTKOYYYKOOKSSK.",
    "KKKKOOYYYKKKKK..",
    "..KOOOYYYYYYK...",
]
HERO_TORSO_RUN_B = [   # arm hanging
    "KTTTTTTTTTTTK...",
    ".KKTKKYYYYYYK...",
    "KKKKOYYKYYYYK...",
    "KTTKOYKOKYYYK...",
    "KTYKOYKOKYYYK...",
    "KTTKOYKOKYYYK...",
    "KKKKOYKSKYYYK...",
    "..KOOOYKYYYYK...",
]
HERO_TORSO_THROW = [   # arm thrown straight out, sling cord in hand
    "KTTTTTTTTTTTK...",
    ".KKTKKYYYYYYK...",
    "KKKKOYYYYKKKKKK.",
    "KTTKOYYYKOOOOSSK",
    "KTYKOYYYYKKKKKK.",
    "KTTKOYYYYYYYK...",
    "KKKKOOYYYYYYK...",
    "..KOOOYYYYYYK...",
]
HERO_LEGS_RUN_A = [    # stride open
    "..KKKKKKKKKKK...",
    "..KTTK...KTTK...",
    ".KSSK.....KSK...",
    "KRRK.......KRRK.",
    "KRRRK......KRRRK",
    ".KKKK.......KKKK",
]
HERO_LEGS_RUN_B = [    # passing
    "...KKKKKKKKK....",
    "....KTTTTTK.....",
    ".....KSKSSK.....",
    "....KRRKRRK.....",
    "....KRRKRRRK....",
    "....KKKKKKKK....",
]
HERO_LEGS_RUN_C = [    # stride, other foot forward
    "..KKKKKKKKKKK...",
    "...KTTK..KTTK...",
    "...KSK....KSSK..",
    "..KRRK.....KRRK.",
    ".KRRRK.....KRRRK",
    ".KKKK.......KKKK",
]
HERO_LEGS_JUMP = [
    "..KKKKKKKKKKKK..",
    "..KTTK..KTTTK...",
    "..KRRK..KKRRK...",
    "..KRRRK..KRRRK..",
    "...KKKK...KKKK..",
    "................",
]

def stack(*parts):
    out = []
    for p in parts:
        out += p
    return out

HERO_FRAMES = {
    "run1": stack(HERO_HEAD, HERO_TORSO_RUN_A, HERO_LEGS_RUN_A),
    "run2": stack(HERO_HEAD, HERO_TORSO_RUN_B, HERO_LEGS_RUN_B),
    "run3": stack(HERO_HEAD, HERO_TORSO_RUN_A, HERO_LEGS_RUN_C),
    "jump": stack(HERO_HEAD, HERO_TORSO_RUN_B, HERO_LEGS_JUMP),
    "throw": stack(HERO_HEAD, HERO_TORSO_THROW, HERO_LEGS_RUN_A),
}

# glowing seed shot from the sling
SEED_PAL = pal(K=0x0F, G=0x29, g=0x39, W=0x30)
SEED = [
    "..gg..",
    ".gWGg.",
    "gWGGGg",
    ".gGGg.",
    "..gg..",
]
SEED_TRAIL = [
    "g...g..",
    "...g...",
]

# ---------------------------------------------------------------- enemies
# Burr: a walking seed-burr with hooked spines and two stubby feet.
BURR_PAL = pal(K=0x0F, P=0x04, p=0x14, L=0x24, W=0x30, F=0x27)
BURR_A = [
    "....K..K..K.....",
    ".K..KpK.KpK..K..",
    "..KKpPKpPPKKK...",
    ".KpPPPPPPPPPpK..",
    "KpPPLLPPPPPPPpK.",
    ".KPPLPPPWWKPPK..",
    "KpPPPPPPWKKPPpK.",
    ".KPPPPPPWWKPPK..",
    "KpPPPPPPPPPPPpK.",
    ".KpPPPPPPPPPPK..",
    "..KpPPKKKPPpK...",
    ".K.KKpPPPpKK.K..",
    "....KKKKKKK.....",
    "....KFK.KFK.....",
    "...KFFK.KFFK....",
    "...KKKK.KKKK....",
]
BURR_B = [
    "....K..K..K.....",
    ".K..KpK.KpK..K..",
    "..KKpPKpPPKKK...",
    ".KpPPPPPPPPPpK..",
    "KpPPLLPPPPPPPpK.",
    ".KPPLPPPWWKPPK..",
    "KpPPPPPPWKKPPpK.",
    ".KPPPPPPWWKPPK..",
    "KpPPPPPPPPPPPpK.",
    ".KpPPPPPPPPPPK..",
    "..KpPPKKKPPpK...",
    ".K.KKpPPPpKK.K..",
    "....KKKKKKK.....",
    ".....KFKKFK.....",
    "....KFFKKFFK....",
    "....KKKKKKKK....",
]

# Leafwing: a moth whose wings are two leaves, with a pink body.
MOTH_PAL = pal(K=0x0F, G=0x1A, g=0x2A, V=0x0A, B=0x25, b=0x35, W=0x30)
MOTH_UP = [
    ".KK..........KK.",
    "KgGK........KGgK",
    "KggGK......KGggK",
    "KgVgGK.KK.KGgVgK",
    ".KgVgGKbbKGgVgK.",
    ".KggVgKBBKgVggK.",
    "..KggVKWBKVggK..",
    "...KKKKBBKKKK...",
    ".......KBK......",
    ".......KBK......",
    "........K.......",
]
MOTH_DOWN = [
    "................",
    "................",
    ".......KK.......",
    ".......KbK......",
    ".KKKKKKBBKKKKKK.",
    "KggggVKWBKVggggK",
    "KgVVVgKBBKgVVVgK",
    ".KgggKKBBKKgggK.",
    "..KKK..KBK.KKK..",
    ".......KBK......",
    "........K.......",
]

# Stalk-eyed river crab peeking out of the water.
CRAB_PAL = pal(K=0x0F, R=0x16, r=0x26, W=0x30)
CRAB = [
    "..KK......KK....",
    ".KWWK....KWWK...",
    ".KWKK....KKWK...",
    "..KK......KK....",
    "..KK......KK....",
    "KK.KKKKKKKK.KK..",
    "KrKRRrrrrRRKrK..",
    "KRRRRRRRRRRRRK..",
]

# ---------------------------------------------------------------- pickups
MANGO_PAL = pal(K=0x0F, Y=0x28, O=0x27, R=0x16, G=0x1A, g=0x2A, W=0x30)
MANGO = [
    "......KKK.",
    "....KKgGK.",
    "...KKKGK..",
    "..KYYYKK..",
    ".KYWYYYOK.",
    "KYWYYYYOK.",
    "KYYYYYOOK.",
    "KYYYYOORK.",
    ".KYOOORK..",
    "..KKRRK...",
    "....KK....",
]
LYCHEE_PAL = pal(K=0x0F, R=0x15, r=0x25, P=0x35, G=0x1A)
LYCHEE = [
    "....KK....",
    "...KGK....",
    "..KKKKK...",
    ".KrPrPrK..",
    "KrPrRrRrK.",
    "KRrRrRrRK.",
    "KrRrRrRRK.",
    ".KRRRRRK..",
    "..KKKKK...",
]
# Patang kite: grab it and glide (the "ride")
KITE_PAL = pal(K=0x0F, R=0x16, W=0x30, Y=0x28)
KITE = [
    "......K......",
    ".....KKK.....",
    "....KRKWK....",
    "...KRRKWWK...",
    "..KRRRKWWWK..",
    ".KRRRRKWWWWK.",
    "KKKKKKKKKKKKK",
    ".KRRRRKWWWWK.",
    "..KRRRKWWWK..",
    "...KRRKWWK...",
    "....KRKWK....",
    ".....KKK.....",
    "......K......",
]
KITE_TAIL = [
    ".....K.",
    "....K..",
    "...YKY.",
    "....K..",
    "...K...",
    "..K....",
    ".YKY...",
    "..K....",
    ".K.....",
]

# ---------------------------------------------------------------- HUD
HUD_PAL = pal(W=0x30, Y=0x28, G=0x2A, g=0x0A, R=0x16, D=0x2D, K=0x0F)
DIGITS = {
    "0": ["..WWW...", ".W...W..", ".W..WW..", ".W.W.W..", ".WW..W..", ".W...W..", "..WWW...", "........"],
    "1": ["...W....", "..WW....", "...W....", "...W....", "...W....", "...W....", "..WWW...", "........"],
    "2": ["..WWW...", ".W...W..", ".....W..", "...WW...", "..W.....", ".W......", ".WWWWW..", "........"],
    "3": [".WWWW...", ".....W..", ".....W..", "..WWW...", ".....W..", ".....W..", ".WWWW...", "........"],
    "4": ["....W...", "...WW...", "..W.W...", ".W..W...", ".WWWWW..", "....W...", "....W...", "........"],
    "5": [".WWWWW..", ".W......", ".WWWW...", ".....W..", ".....W..", ".W...W..", "..WWW...", "........"],
    "6": ["..WWW...", ".W......", ".W......", ".WWWW...", ".W...W..", ".W...W..", "..WWW...", "........"],
    "7": [".WWWWW..", ".....W..", "....W...", "...W....", "...W....", "...W....", "...W....", "........"],
    "8": ["..WWW...", ".W...W..", ".W...W..", "..WWW...", ".W...W..", ".W...W..", "..WWW...", "........"],
    "9": ["..WWW...", ".W...W..", ".W...W..", "..WWWW..", ".....W..", ".....W..", "..WWW...", "........"],
    "x": ["........", "........", ".W...W..", "..W.W...", "...W....", "..W.W...", ".W...W..", "........"],
}
# little hood icon for lives
HUD_HOOD = [
    "..KKKK..",
    ".KYYYYK.",
    "KYYKKKKK",
    "KYKSSKSK",
    "KYKSSSSK",
    ".KYKKKK.",
    "..KK....",
    "........",
]
# energy leaf pip (full / spent)
LEAF_FULL = [
    "....KK..",
    "...KGGK.",
    "..KGgGK.",
    ".KGgGK..",
    "KGgGK...",
    "KgGK....",
    ".KK.....",
    "........",
]
LEAF_DRY = [
    "....KK..",
    "...KDDK.",
    "..KDKDK.",
    ".KDKDK..",
    "KDKDK...",
    "KKDK....",
    ".KK.....",
    "........",
]
HUD_MANGO = [
    "......K.",
    "....KKG.",
    "..KKYYK.",
    ".KYWYYRK",
    "KYYYYYRK",
    "KYYYYRRK",
    ".KKRRKK.",
    "........",
]
