Android app for logging campus board sessions. One board, one photo of it, no network, no permissions.

# The model

An attempt is a hold type (Sloper/Jug/Crimp/Ball), the hand that moves first (Left/Right) and the
rungs reached, starting from rung 1 with both hands. Its code is what the text field holds and what
the history stores: `JL4` is 1-4 on jugs, left first; `CR355311` is 1-3-5-5-3-1-1 on crimps, right
first (the leading 1 is left out). Rungs 10, 11, 12 are `A`, `B`, `C`. A history line is an
RFC 3339 timestamp, a space and the code; the file is `history.txt` in the app's files directory.

The text is the single source of truth on the main screen: taps on the photo edit the text, and the
numbered circles on the holds are drawn from it (`Attempt.labels()`).

# The photo

`app/src/main/res/drawable-nodpi/board.jpg`: the uncropped photo, upright, scaled to 2000 px wide
(`magick photo.jpg -auto-orient -resize 2000x -strip -quality 85 board.jpg`). It has to show a good
deal around the board: the screen is filled with it, whatever the screen's shape.

What the app knows about the photo is written down by hand in `model/Board.kt`, in the photo's
pixels: where the holds are, the part that must stay on screen (`KEEP`: the panel with the holds
and the strip under it), and where the text line and the timer go (`TEXT_LINE`, `CORNER_*`).
`Board.fit` lays the photo on a screen: `KEEP` as large as fits between the system bars, the photo
covering everything, `KEEP` towards the top. The photo keeps its size when the keyboard opens and
slides up only if the keyboard would cover the text line.

After replacing the photo, update those numbers (and `Board.WIDTH`/`HEIGHT`), then run
`just calibrate` and look at `app/build/calibration.png`: it shows the tap areas, the label
positions and those frames over the photo. `BoardTest.fitsScreens` checks that the photo has enough
margin around `KEEP` for the usual screen shapes.

# Screenshots

Almost every change here is visible, so before opening a PR run `just screenshots` (inside
`nix-shell`): it re-renders `docs/screenshots/*.png`, the README's images, from the real screens
under Robolectric, no device needed. Look at each image and commit the ones that changed.

# Permissions

The app must request none. `aapt2 dump permissions app/build/outputs/apk/debug/app-debug.apk`
should print only the package line; a new dependency can bring a permission in through its manifest.
