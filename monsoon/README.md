# Monsoon

An original 16-bit style jungle run for the Fold: a kid in a yellow monsoon raincoat runs, jumps and slings glowing
seeds through a dawn banyan jungle. Fruit keeps the energy leaves green; the kite lets you glide and takes one hit.

- `art/`: the pixel art as hand-drawn character grids (from the mockup) and `bake.py`, which bakes them into
  `src/main/assets/atlas.png` + `atlas.txt` and the launcher icon. `level1.py` writes `assets/levels/1.txt`.
- `src/main/java/.../core/`: the whole game in plain Kotlin (no Android): world, hero, enemies, level, chiptune
  music and sounds, the touch deck and the screen layout.
- `src/main/java/.../`: the Android shell: a GL view that scales the game pixels up sharply, sound, keys and pads.
- `preview/`: a plain-JVM build of the core: tests, screenshots at the Fold's sizes, and an autopilot that plays
  level 1 (`gradle -p monsoon/preview run --args="out/"`).

No internet permission, no door into the LAIKA apps, no list of other apps. Signed with the games key.
