# Akhenaten Fold

[Akhenaten](https://github.com/dalerank/Akhenaten) runs the original **Pharaoh + Cleopatra** (Impressions Games,
1999) on modern systems. This folder adds a small set of changes so it plays well on a foldable phone, above all the
near-square inner screen of a Galaxy Fold.

Nothing from Pharaoh is in here or in the APK. The game asks for your own copy (GOG or Steam, patched to 1.3 +
Cleopatra) the first time it starts.

## What is here

- `UPSTREAM`: the Akhenaten commit these changes apply to.
- `patches/`: the changes, one patch per change, applied in order with `git am`.
- `VERSION`: the version of this Fold build.
- `LICENSE.txt`: the GNU Affero General Public License v3, Akhenaten's licence, which covers these changes too.

The workflow `.github/workflows/akhenaten-fold.yml` fetches Akhenaten at that commit, applies the patches and builds
an arm64 APK signed with the games key.

## The changes

1. **Sharp picture, and a scale for each screen.** On Android the interface scale used to follow the screen density,
   which drew the game at about 800×750 and smoothed every pixel. It now takes the largest whole-number scale that
   fits (200% on a Fold's inner screen), so each game pixel is a crisp block and more of the city fits on screen.
   The cover screen and the inner screen each keep their own scale. Folding or unfolding switches between them, and a
   scale picked in Display options is kept for the screen it was picked on.
2. **Easier taps.** The build Confirm and Cancel buttons answer to a touch a little outside them, and the nearer one
   wins where they are close. A finger may wobble a little more before a tap counts as a drag.
3. **Pan and pinch that follow your fingers.** Dragging moves the map exactly with the finger at any zoom, with a
   short glide after a flick. Spreading two fingers brings the map closer around the point between them, moving both
   fingers pans, and two fingers work even with a building picked (they never build). Zoom is always on with touch.
   When the fingers lift, the zoom glides to 100% if it is near it (other levels show faint seams between tiles), or
   else to the nearest mouse-wheel step.
4. **Press and hold to see what something is.** Holding a finger still shows the tooltip above it, and lifting it then
   presses nothing. A hold on the map no longer counts as a tap.
5. **Touch toolbar.** Pause or Resume and Overlay (the Space key) sit in the bottom-left corner of the city, and
   Stop building and Rotate (the R key) join them while you place a building. Game speed and map rotation were already on screen.
6. **Nothing an Android game shouldn't do.** Nothing in the app can start another program, run a shell command or
   call `system`: the installer unpacker, the script language's process functions, its JIT linker step, two
   developer tools, Dear ImGui's link opener and SDL_mixer's music command are switched off on Android. The game
   asks for no storage permission: it reaches your Pharaoh folder only through the folder picker. Each build lists
   the native libraries it ships and any such imports left.
7. **Drawing roads with a finger.** With Road, Wall, Canal, House plot or Clear land picked, one finger draws the
   line and lifting it builds; a tap builds one tile; two fingers pan the map and build nothing. The map scrolls
   only when the finger is within 48 px of the screen edge. Drawing works the same after a pan or pinch, a finger
   put down stops the map gliding, and the road starts where the finger landed. To put a picked building down, tap
   Stop building in the touch toolbar or the lit build button again (any of the twelve); the cancel button at the
   top right and the Back gesture also work.
8. **Save on leaving.** When monthly autosave is on and Ironwill is off, the city is saved to
   `autosave_background` as the app leaves the screen, since Android can close a game in the background.
9. **Right-click on touch.** A quick two-finger tap right-clicks: it closes screens that ask for a right-click, and
   in the city drops a picked build tool or opens the information for what is under it. "Right-click to continue"
   reads "Tap here to continue" and can be tapped. The Android Back gesture also right-clicks.

The app is called **Akhenaten Fold** (`com.umasankar.akhenaten`), so it installs beside the original Akhenaten app.

## Installing a test build

1. Open the latest run of **Build Akhenaten Fold** on the repository's Actions page and download the
   `Akhenaten-Fold-…-test` file at the bottom. It comes as a zip.
2. Open the zip on the phone and install the APK inside. Android asks once to allow installing from the app you
   opened it with.

## Your Pharaoh files

1. Install Pharaoh + Cleopatra from GOG or Steam on a computer. *Pharaoh: A New Era* is a different game and its
   files don't work.
2. Copy the whole installed Pharaoh folder to the phone, for example into `Download/Pharaoh`.
3. Start Akhenaten Fold and choose that folder when it asks. Saved games are written into the same folder.

## What to check on the phone

- The picture is sharp on the inner screen, and the scale changes sensibly when you fold and unfold.
- Pinch zoom holds the spot between your fingers and ends at 100%.
- Holding a finger on a sidebar button shows its name, and lifting it builds nothing.
- Pause, Overlay and Rotate work, and the paused banner says to tap Resume.
- A road follows one finger and is built on lifting, also after panning; two fingers pan; tapping the lit Road
  button drops it.
- After leaving the app mid-game, Load game lists `autosave_background`.
- A two-finger tap closes the Victory screen and drops a picked build tool.
- Stop building, or tapping the lit build button again, puts the tool down so taps open building details.

## Moving to a newer Akhenaten

Akhenaten changes almost daily. Put a newer commit in `UPSTREAM` and run the workflow. If a patch no longer applies,
it has to be redone on top of the new code.

## Licence and source

Akhenaten is AGPL v3, and so is this build. Anyone you give the APK to must also be able to get its source: the
Akhenaten commit in `UPSTREAM` plus the patches in this folder. All rights to Pharaoh, its art, sound and missions
belong to their owners.
