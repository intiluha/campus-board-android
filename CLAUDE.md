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

`app/src/main/res/drawable-nodpi/board.jpg`. Where its holds are is written down by hand in
`model/Board.kt`, in the photo's pixels. After replacing the photo, update those numbers (and
`Board.WIDTH`/`HEIGHT`), then run `just calibrate` and look at `app/build/calibration.png`: it shows
the tap areas and label positions over the photo. The spots on the screen where the text line and
the timer sit (`BoardScreen.kt`) assume the same framing: holds in the upper two thirds, bare
plywood in the upper right corner. The photo is at the top of the screen and keeps its size when
the keyboard opens; the keyboard takes the black space below it.

# Screenshots

Almost every change here is visible, so before opening a PR run `just screenshots` (inside
`nix-shell`): it re-renders `docs/screenshots/*.png`, the README's images, from the real screens
under Robolectric, no device needed. Look at each image and commit the ones that changed.

# Permissions

The app must request none. `aapt2 dump permissions app/build/outputs/apk/debug/app-debug.apk`
should print only the package line; a new dependency can bring a permission in through its manifest.
