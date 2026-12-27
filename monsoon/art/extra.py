# Monsoon: frames and props added for the game, drawn in the same hand-placed style and palettes as the
# 16-bit mockup (sprites16.py, tiles16.py). Each character is one pixel; '.' is transparent.
from sprites16 import P, HERO_PAL, HEAD, SCARF, TORSO_A, TORSO_B, TORSO_THROW, LEGS_A, LEGS_B, LEGS_C, LEGS_JUMP


def stack(*parts):
    out = []
    for p in parts:
        out += p
    return out


def shift(rows, dx):
    """Moves a part sideways inside its width (positive = towards the face)."""
    w = len(rows[0])
    if dx > 0:
        return [("." * dx + r)[:w] for r in rows]
    return [(r[-dx:] + "." * -dx) for r in rows]


# ---------------------------------------------------------------- hero, extra frames (24 wide)
HEAD_BLINK = [r for r in HEAD]
HEAD_BLINK[8] = HEAD_BLINK[8][:19] + "s" + HEAD_BLINK[8][20:]
HEAD_BLINK[9] = HEAD_BLINK[9][:19] + "s" + HEAD_BLINK[9][20:]

# The arm raised behind the hood, holding a root or the kite string; six rows above the head.
ARM_UP = [
    "..........oo............",
    ".........oSSo...........",
    ".........oSso...........",
    "........ohYYo...........",
    "........oYYYo...........",
    "........oYOYo...........",
]
TORSO_NOARM = [  # the near arm is up, so the coat shows whole
    ".oqqoOYYYYYYYYYYYo......",
    "otTTToOYYYYYYYYYYYo.....",
    "oTQQToOYYYYYYYYYYYo.....",
    "oThTtoOdYYYYYYYYYYo.....",
    "oTTTtoOdYYYYYYYYYYo.....",
    "otttqoOddYYYYYYYYYo.....",
    ".oooooOddYYYYYYYYYo.....",
    "....oOOddYYYYYYYYYYo....",
    "....oooooooooooooo......",
]
LEGS_HANG = [
    "......onNNNNo...........",
    "......oSSoSSo...........",
    "......oSsoSso...........",
    ".....oHRooHRo...........",
    ".....oRRo.oRRo..........",
    ".....oRrro.oRro.........",
    "......oooo..ooo.........",
    "........................",
]

HERO_EXTRA = {
    "idle": stack(HEAD, SCARF, TORSO_B, LEGS_B),
    "blink": stack(HEAD_BLINK, SCARF, TORSO_B, LEGS_B),
    "fall": stack(HEAD, SCARF, TORSO_A, LEGS_C),
    "airthrow": stack(HEAD, SCARF, TORSO_THROW, LEGS_JUMP),
    "trip": stack(shift(HEAD, 2), shift(SCARF, 1), TORSO_A, LEGS_JUMP),
    # 38 tall: arm overhead
    "hang": stack(ARM_UP, HEAD, SCARF, TORSO_NOARM, LEGS_HANG),
    "glide": stack(ARM_UP, HEAD, SCARF, TORSO_NOARM, LEGS_JUMP),
}

# ---------------------------------------------------------------- crab, claws up (20 wide)
CRAB_PAL = P(o=(64, 16, 16), R=(232, 88, 56), r=(168, 48, 40), H=(255, 168, 128),
             w=(255, 255, 255), k=(24, 16, 32))
CRAB_B = [
    "oo.oo..........oo.oo",
    "oHoowo........owooHo",
    "oRo.ko........ok.oRo",
    ".oro............oro.",
    "..or............ro..",
    "...or..oooooo..ro...",
    "...oroHHHRRRRRoro...",
    ".ooRRHRRRRRRRRRRRoo.",
    ".oRRRRRRRRRRRRRRRro.",
    "..orrrrrrrrrrrrrro..",
]

# ---------------------------------------------------------------- burr, squashed (when a seed hits)
BURR_PAL = P(o=(40, 16, 56), v=(240, 216, 144), l=(248, 184, 248), L=(208, 112, 224),
             P=(152, 48, 176), p=(96, 24, 128), w=(255, 255, 255), k=(24, 16, 32),
             F=(240, 152, 64), f=(176, 88, 40))
BURR_HIT = [
    "..v.......v.......v...",
    "....v..oooooooo..v....",
    "v...ooLLLPPPPPPoo....v",
    "..ooLlLPPPPPPPPPPoo...",
    ".oLLLPPPPkwPkwPPPPpo..",
    "voLLPPPPPPkPPkPPPPpov.",
    ".oPPPPPPPPPPPPPPPppo..",
    "..opPPPPPPPPPPPPppo...",
    "v..oopppppppppppoo..v.",
    "......oooooooooo......",
]

# ---------------------------------------------------------------- hazards
STONE_PAL = P(h=(232, 228, 216), L=(192, 186, 176), M=(150, 144, 140), D=(104, 98, 104), k=(56, 52, 64),
              g=(72, 168, 56), G=(144, 216, 64), t=(224, 248, 120), j=(40, 112, 48))
ROCK = [  # a mossy stone that trips you
    "......gGGg......",
    "....kgGtGGgk....",
    "...khjgGgjLMk...",
    "..khLhLLLLLMMk..",
    ".khLLLLLLLMMMDk.",
    ".kLLLLLLLMMMMDk.",
    "khLLLLLLMMMMDDDk",
    "kMLLLLMMMMMDDDDk",
    "kMMMMMMMMMDDDDDk",
    ".kkDDDDDDDDDDkk.",
    "...kkkkkkkkkk...",
]
THORN_PAL = P(k=(16, 40, 32), A=(24, 88, 56), B=(40, 128, 64), C=(80, 176, 72),
              r=(232, 72, 96), R=(255, 160, 176))
THORNS = [  # bramble: touching it costs a life
    "..R.....R.....R.",
    "..r.R...k..R..r.",
    "..k.r..kAk.r..k.",
    ".R.kAk.kAk.kAk.R",
    ".r.kAkkABkkAk..r",
    "Rk.kABkABBkAkk.k",
    "rkkABBkBBBAkBk.k",
    ".kABBBBBBBBAABkk",
    ".kABBCBBCBBBABk.",
    "kABBCCBBBCCBBABk",
    "kBBCCCBBCCCCBBBk",
    ".kkkkkkkkkkkkkk.",
]

# ---------------------------------------------------------------- pickups
GOLD_PAL = P(o=(88, 48, 8), w=(255, 255, 255), y=(255, 248, 200), Y=(255, 216, 72),
             O=(232, 160, 24), R=(184, 104, 16), G=(56, 168, 56), g=(136, 224, 88), s=(96, 64, 32))
# golden mango: the mango grid with GOLD_PAL (an extra life)

BELL_PAL = P(o=(56, 32, 16), h=(255, 240, 176), Y=(240, 192, 72), O=(200, 136, 40), d=(136, 80, 24),
             k=(32, 20, 12), L=(120, 72, 40))
BELL = [
    "......oo......",
    ".....oLLo.....",
    "......oo......",
    ".....oYYo.....",
    "....oYhYOo....",
    "...oYhYYOdo...",
    "...oYhYYOdo...",
    "..oYhYYYOOdo..",
    "..oYhYYYOOdo..",
    ".oYhYYYYOOddo.",
    ".oYYYYYYOOddo.",
    "oOOOOOOOOddddo",
    "oddddddddddddo",
    ".oooooookooooo",
    "......okko....",
    ".......oo.....",
]

# checkpoint: a bamboo pole with a saffron pennant that rises when you pass
POLE_PAL = P(k=(40, 48, 24), G=(176, 200, 96), g=(120, 152, 56), j=(72, 104, 40), y=(232, 232, 160),
             O=(255, 152, 48), o=(208, 96, 24), H=(255, 208, 120), r=(128, 48, 16))
POLE_SEG = [   # 6 x 16, repeats
    "kyGgjk",
    "kyGgjk",
    "kyGgjk",
    "kyGgjk",
    "kyGgjk",
    "kyGgjk",
    "kkkkkk",
    "kGGgjk",
    "kyGgjk",
    "kyGgjk",
    "kyGgjk",
    "kyGgjk",
    "kyGgjk",
    "kyGgjk",
    "kyGgjk",
    "kyGgjk",
]
POLE_TOP = [
    "..kk..",
    ".kyGk.",
    "kyGgjk",
    "kkkkkk",
]
PENNANT = [   # 16 x 10
    "rrr.............",
    "rHHrr...........",
    "rHOOOrrr........",
    "rHOOOOOOrrr.....",
    "rOOOOOOOOOOrrr..",
    "rOOOOOOOOOOOOorr",
    "rOOOOOOOOoorrr..",
    "rOOOOOoorrr.....",
    "rooorrr.........",
    "rrr.............",
]

# one-way platform: a bridge of aerial roots grown sideways (16 x 8)
ROOT_PAL = P(k=(48, 48, 64), M=(120, 116, 124), L=(176, 168, 160), H=(212, 204, 188), D=(80, 80, 96),
             g=(72, 168, 56), G=(144, 216, 64))
BRIDGE = [
    "gG..Gg...gGG..Gg",
    "kkkkkkkkkkkkkkkk",
    "HLLHLLMHHLLMHLLH",
    "LMMLLMMDLMMMLMML",
    "MDDMMDDkMDDDMDDM",
    "kkDkkkkkkkDkkkDk",
    ".k..k..k.k..k.k.",
    ".k.....k....k...",
]

# ---------------------------------------------------------------- the gate at the end of the level
GATE_PAL = P(h=(232, 228, 216), L=(192, 186, 176), M=(150, 144, 140), D=(104, 98, 104), k=(56, 52, 64),
             g=(72, 168, 56), G=(144, 216, 64), j=(40, 112, 48), R=(216, 56, 48), r=(144, 32, 40),
             Y=(248, 200, 48))
LINTEL = [  # 64 x 12, sits on two stone pillars
    "...gGg.......gG.........Gg.......gGGg........gG.......gGg.......",
    "kkkkkkkkkkkkkkkkkkkkkkkkkkkkkkkkkkkkkkkkkkkkkkkkkkkkkkkkkkkkkkkk",
    "khhhhhhhhhhhhhhhhhhhhhhhhhhhhhhhhhhhhhhhhhhhhhhhhhhhhhhhhhhhhhhk",
    "khLLLLLLLLLLLLLLLLLLLLLLLLLLLLLLLLLLLLLLLLLLLLLLLLLLLLLLLLLLLLMk",
    "khLLLDDDLLLLLDDDLLLLLDDDLLLLLDDDLLLLLDDDLLLLLDDDLLLLLDDDLLLLLLMk",
    "khLLDhhhDLLLDhhhDLLLDhhhDLLLDhhhDLLLDhhhDLLLDhhhDLLLDhhhDLLLLLMk",
    "khLLLDDDLLLLLDDDLLLLLDDDLLLLLDDDLLLLLDDDLLLLLDDDLLLLLDDDLLLLLLMk",
    "khLLLLLLLLLLLLLLLLLLLLLLLLLLLLLLLLLLLLLLLLLLLLLLLLLLLLLLLLLLLLMk",
    "kMMMMMMMMMMMMMMMMMMMMMMMMMMMMMMMMMMMMMMMMMMMMMMMMMMMMMMMMMMMMMMk",
    "kDDDDDDDDDDDDDDDDDDDDDDDDDDDDDDDDDDDDDDDDDDDDDDDDDDDDDDDDDDDDDDk",
    "kkkkkkkkkkkkkkkkkkkkkkkkkkkkkkkkkkkkkkkkkkkkkkkkkkkkkkkkkkkkkkkk",
    "......j.............j.....................j.............j.......",
]
