# 16-bit (SNES-era) hand-placed pixel art for the jungle runner mockup.
# Each character is one pixel; '.' is transparent. Colours are 15-bit-ish RGB.

def c15(r, g, b):
    # snap to the SNES's 5 bits per channel
    return tuple((v // 8) * 8 + (v // 8 > 0) * 0 for v in (r, g, b))

def P(**kw):
    return {k: c15(*v) for k, v in kw.items()}

# ---------------------------------------------------------------- hero 24x32
HERO_PAL = P(
    o=(48, 28, 24),
    h=(255, 240, 160), Y=(248, 200, 48), O=(224, 144, 32), d=(160, 88, 32),
    S=(248, 208, 168), s=(216, 156, 120), z=(168, 104, 80),
    k=(32, 24, 40), w=(255, 255, 255),
    Q=(128, 232, 216), T=(40, 176, 168), t=(24, 120, 128), q=(16, 72, 88),
    N=(96, 112, 176), n=(56, 64, 120),
    H=(255, 136, 112), R=(216, 56, 48), r=(144, 32, 40),
    L=(120, 72, 40), p=(240, 168, 152),
)

HEAD = [
    "........oooooo..........",
    "......ooYYYYYYoo........",
    ".....oYhhYYYYYYYo.......",
    "....oYhhhYYYYYYYYo......",
    "...oYhhYYYYYYYYYYYo.....",
    "...oOYYYYYYYYYYYYYYo....",
    "..oOYYYYYYYYYhhhhhhho...",
    "..oOYYYYYYYYhosssssssso.",
    "..oOYYYYYYYYhoSSSSSkSSo.",
    "..oOYYYYYYYYhoSSSSSkSSSo",
    "..oOdYYYYYYYhosSpSSSSSo.",
    "...oOdYYYYYYhosSSSSzSo..",
    "...oOddYYYYYYhossssoo...",
]
SCARF = [
    ".ootTTTTQQTTTTTTTTTo....",
    "otTTtqoTTTTTTTTto.......",
]
TORSO_A = [  # arm swung forward
    ".oqqoOYYYYYYYYYYYo......",
    "otTTToOYYYYYYoYYYYo.....",
    "oTQQToOYYYYYoOoYYYYo....",
    "oThTtoOdYYYYoOOoYYYo....",
    "oTTTtoOdYYYYYoOOoYYYo...",
    "otttqoOddYYYYYoOOOoSSo..",
    ".oooooOddYYYYYYoooosso..",
    "....oOOddYYYYYYYYYo.....",
    "....oooooooooooooo......",
]
TORSO_B = [  # arm hanging
    ".oqqoOYYYYYYYYYYYo......",
    "otTTToOYYYYoYYYYYYo.....",
    "oTQQToOYYYoOOoYYYYo.....",
    "oThTtoOdYYoOOoYYYYo.....",
    "oTTTtoOdYYoOOoYYYYo.....",
    "otttqoOddYoOOoYYYYo.....",
    ".oooooOddYoSSoYYYYo.....",
    "....oOOddYoSsoYYYYYo....",
    "....oooooooooooooo......",
]
TORSO_THROW = [  # arm straight out, sling cord trailing
    ".oqqoOYYYYYYYYYYYo......",
    "otTTToOYYYYYYYYYYoooo...",
    "oTQQToOYYYYYYYYYoOOOOSSo",
    "oThTtoOdYYYYYYYYYooooooL",
    "oTTTtoOdYYYYYYYYYYo....L",
    "otttqoOddYYYYYYYYYo.....",
    ".oooooOddYYYYYYYYYo.....",
    "....oOOddYYYYYYYYYo.....",
    "....oooooooooooooo......",
]
LEGS_A = [
    ".....onNNNo..onNNo......",
    "....oSSso.....oSSo......",
    "...oSso.........oSso....",
    "..oHRo...........oRRo...",
    ".oHRRro..........oHRRo..",
    "oRRRRrro.........oRRRrro",
    "ooooooo..........ooooooo",
    "........................",
]
LEGS_B = [
    "......onNNNNNo..........",
    ".......oSSsSo...........",
    ".......oSsoSo...........",
    "......oHRoRRo...........",
    "......oRRoHRRo..........",
    ".....oRRrooRRro.........",
    ".....oooooooooo.........",
    "........................",
]
LEGS_C = [
    "......onNNo..onNNo......",
    "......oSSo...oSSso......",
    ".....oSso.....oSSso.....",
    "....oHRo.......oHRo.....",
    "...oHRRo.......oHRRo....",
    "..oRRRro.......oRRRRro..",
    "..oooooo.......ooooooo..",
    "........................",
]
LEGS_JUMP = [
    ".....onNNNNNNo..........",
    "....oSSso..oSSo.........",
    "...oHRRo...oHRRo........",
    "..oRRRro....oRRRo.......",
    "..ooooo.....ooooo.......",
    "........................",
    "........................",
    "........................",
]

def stack(*ps):
    out = []
    for p in ps:
        out += p
    return out

HERO = {
    "run1": stack(HEAD, SCARF, TORSO_A, LEGS_A),
    "run2": stack(HEAD, SCARF, TORSO_B, LEGS_B),
    "run3": stack(HEAD, SCARF, TORSO_A, LEGS_C),
    "jump": stack(HEAD, SCARF, TORSO_B, LEGS_JUMP),
    "throw": stack(HEAD, SCARF, TORSO_THROW, LEGS_A),
}

SEED_PAL = P(a=(96, 168, 40), b=(184, 240, 72), c=(232, 255, 168), w=(255, 255, 255))
SEED = [
    "..aaaa..",
    ".abbbba.",
    "abccccba",
    "abcwwcba",
    "abcwwcba",
    "abccccba",
    ".abbbba.",
    "..aaaa..",
]
SEED_TRAIL = [
    "a...b..b.",
    "..a...c..",
    "a...b..b.",
]

# ---------------------------------------------------------------- burr
BURR_PAL = P(o=(40, 16, 56), v=(240, 216, 144), l=(248, 184, 248), L=(208, 112, 224),
             P=(152, 48, 176), p=(96, 24, 128), w=(255, 255, 255), k=(24, 16, 32),
             F=(240, 152, 64), f=(176, 88, 40))
BURR_A = [
    ".........vv...........",
    "...v....oLPo....v.....",
    "....o.ooLLPPoo.o......",
    ".v..oolLLPPPPPoo...v..",
    "..ooLlLLPPPPPPPPoo....",
    "...oLLLPPPPPPPPPPo....",
    "voLLLPPPPPPPPPPPPpov..",
    ".oLLPPPPPPPwwwPPPPpo..",
    ".oLPPPPPPPwwkkwPPPpo..",
    "voLPPPPPPPwwkkwPPPppov",
    ".oPPPPPPPPPwwwPPPPppo.",
    ".oPPPPPPPPPPPPPPPpppo.",
    "voPPPPPPPPoooPPPPpppov",
    ".opPPPPPPPPPPPPPpppo..",
    "..opPPPPPPPPPPPpppo...",
    ".v.oppPPPPPPPpppoo.v..",
    "....ooopppppppoo......",
    ".......oooooooo.......",
    "......ofFo..ofFo......",
    ".....offFFo.offFFo....",
    ".....oooooo.oooooo....",
]
BURR_B = BURR_A[:18] + [
    ".......ofFoofFo.......",
    "......offFFoffFFo.....",
    "......oooooooooooo....",
]

# ---------------------------------------------------------------- leafwing moth
MOTH_PAL = P(o=(16, 48, 32), E=(200, 248, 120), C=(96, 208, 72), B=(40, 152, 56), V=(24, 96, 48),
             b=(255, 168, 200), m=(232, 88, 144), w=(255, 255, 255), k=(24, 16, 32))
MOTH_UP = [
    ".oo..................oo.",
    "oEEo................oEEo",
    "oECEo..............oECEo",
    "oCECEo............oECECo",
    "oCCVCEo..........oECVCCo",
    ".oCCVCEo..oooo..oECVCCo.",
    ".oBCCVCEoobwkboEECVCCBo.",
    "..oBCCVCoobbbbooCVCCBo..",
    "...oBBCVoommmmooVCBBo...",
    "....ooBBoommmmooBBoo....",
    "......oooommmmoooo......",
    ".........ommmmo.........",
    ".........ommmo..........",
    "..........omo...........",
    "...........o............",
]
MOTH_DOWN = [
    "........................",
    "........................",
    "..........oooo..........",
    ".........obwkbo.........",
    ".........obbbbo.........",
    ".ooooooooommmmooooooooo.",
    "oECCCCVVoommmmooVVCCCCEo",
    "oCEEECCVBommmmoBVCCEEECo",
    ".oCCCVVBoommmmooBVVCCCo.",
    "..ooBBBoo.ommmo.ooBBBoo.",
    "....ooo...ommo....ooo...",
    "..........omo...........",
    "...........o............",
]

# ---------------------------------------------------------------- crab
CRAB_PAL = P(o=(64, 16, 16), R=(232, 88, 56), r=(168, 48, 40), H=(255, 168, 128),
             w=(255, 255, 255), k=(24, 16, 32))
CRAB = [
    "...oo..........oo...",
    "..owwo........owwo..",
    "..owko........okwo..",
    "...oo..........oo...",
    "...or..........ro...",
    "oo.or..oooooo..ro.oo",
    "oHoorooHHHRRRooroHRo",
    "oRRoRRHRRRRRRRRRRRRo",
    ".oRRRRRRRRRRRRRRRro.",
    "..orrrrrrrrrrrrrro..",
]

# ---------------------------------------------------------------- pickups
MANGO_PAL = P(o=(72, 32, 16), w=(255, 255, 224), y=(255, 232, 104), Y=(248, 192, 40),
              O=(240, 136, 40), R=(216, 72, 48), G=(56, 168, 56), g=(136, 224, 88), s=(96, 64, 32))
MANGO = [
    "..........oo..",
    "........oogGo.",
    "......oogGGo..",
    ".......osoo...",
    ".....oooso....",
    "...ooyyYYoo...",
    "..oywyYYYYOo..",
    ".oywyYYYYYYOo.",
    ".oyyYYYYYYOOo.",
    "oyYYYYYYYYOOo.",
    "oYYYYYYYYOORo.",
    "oYYYYYYYOORRo.",
    ".oYYYYOOORRo..",
    "..oOOOORRRo...",
    "...ooRRRoo....",
    ".....ooo......",
]
LYCHEE_PAL = P(o=(80, 16, 32), w=(255, 224, 232), l=(255, 136, 160), R=(232, 56, 88),
               r=(168, 32, 64), G=(56, 168, 56), s=(96, 64, 32))
LYCHEE = [
    ".....oo.....",
    "....oso.....",
    "...ooGoo....",
    "..olRlRlo...",
    ".olwlRlRlo..",
    "olwRlRlRlRo.",
    "oRlRlRlRrRo.",
    "olRlRlRrRro.",
    "oRlRlRrRrro.",
    ".orRrRrrro..",
    "..orrrrro...",
    "...ooooo....",
]
KITE_PAL = P(o=(40, 24, 24), R=(232, 56, 48), r=(168, 32, 40), H=(255, 128, 104),
             W=(255, 255, 248), w=(208, 208, 216), Y=(248, 200, 48), L=(120, 72, 40))
KITE = [
    "........o........",
    ".......oLo.......",
    "......oHLWo......",
    ".....oHRLWWo.....",
    "....oHRRLWWwo....",
    "...oHRRRLWWWwo...",
    "..oHRRRRLWWWWwo..",
    ".oHRRRRRLWWWWWwo.",
    "oLLLLLLLLLLLLLLLo",
    ".orRRRRRLWWWWwwo.",
    "..orRRRRLWWWwwo..",
    "...orRRRLWWwwo...",
    "....orRRLWwwo....",
    ".....orRLwwo.....",
    "......orLwo......",
    ".......oLo.......",
    "........o........",
]
KITE_TAIL = [
    ".......o.",
    "......o..",
    ".....YoY.",
    "......o..",
    ".....o...",
    "....o....",
    "...YoY...",
    "....o....",
    "...o.....",
    "..o......",
    ".YoY.....",
    "..o......",
]
SPARK_PAL = P(a=(184, 240, 72), b=(232, 255, 168), w=(255, 255, 255))
SPARK = [
    "...a...",
    "...b...",
    "..bwb..",
    "abwwwba",
    "..bwb..",
    "...b...",
    "...a...",
]
SPARK_S = [
    ".a.",
    "awa",
    ".a.",
]
