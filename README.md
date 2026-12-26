# campus-board-android

A logbook for campus board sessions, for Android. The screen is a photo of the board: tap the
holds you went through (or type the attempt's code), press **Log**, rest, repeat.

The app works offline, asks for no permissions and sends nothing anywhere.

<p>
<img src="docs/screenshots/board.png" width="230" alt="1-3-5 on slopers, right hand first: the code SR35 and numbered circles on the holds">
<img src="docs/screenshots/repeats.png" width="230" alt="A ladder up and down the balls: several moves on one hold">
<img src="docs/screenshots/history.png" width="230" alt="The history, by day">
<img src="docs/screenshots/best.png" width="230" alt="A table per hold type: the best first move and the best second move from each rung, by first hand">
</p>

The screenshots are rendered by `just screenshots` from the real screens.

## How it works

An attempt is a hold type, the hand that moves first, and the rungs you reached. Both hands start
on rung 1. It is written as a short code:

| Code | Meaning |
| --- | --- |
| `JL4` | Jugs, left hand first, 1-4 |
| `SR35` | Slopers, right hand first, 1-3-5 |
| `CR355311` | Crimps, right hand first, 1-3-5-5-3-1-1 |
| `JL3579B` | Jugs, left hand first, 1-3-5-7-9-11 |

The first letter is the hold: `S`loper, `J`ug, `C`rimp, `B`all (the board's columns, left to
right). The second is the hand, `L` or `R`. Then one character per move, the starting 1 left out;
rungs 10, 11 and 12 are `A`, `B` and `C`.

- **Tapping.** The first tap on a hold starts the attempt, and the half of the hold you tap says
  which hand goes first (for the balls: the left or the right column; the middle column is not
  used). Further taps on holds of the same type add moves, whichever half you tap. A tap on
  another type of hold starts over.
- **Typing** works too, in any case; characters that do not fit are dropped.
- The white circles on the photo always show what the text says: `0` on both sides of rung 1,
  then the number of each move on the side of the hand that makes it.
- **Log** saves the attempt with the current time and restarts the rest timer in the corner
  (which does not run before the first log). The phone ticks and the button shows a tick on green
  for a second. The text is cleared, ready for the next attempt.
- **Best** shows a table per hold type, with a column per first hand (`L`, `R`): the biggest first
  move in the history (`JR4` and `JR46` are both a 1-4), then the biggest second move from 1-2, from
  1-3 and so on (`JR46` and `JR469` are both a 1-4-6). Types and rows with no attempt are left
  out. A yellow **Try next** row at the bottom of each table lists, per hand, the attempts
  that would be a record, except those harder than another of them: a bigger first move, a move
  more, a higher second move or both moves one rung higher is harder, and so is a second move as
  big as a first move of the same hand (`CR25` is harder than `CL4`).
  An attempt that changes a table is cheered when logged; a repeat of a best is not.
- **History** lists everything logged, by day. **Export** saves it as a CSV file wherever you
  choose, **Import** adds the attempts of such a file to the history (those already there are
  not added twice), **Erase** deletes the history after asking. The bin at the end of a line
  deletes that one attempt, also after asking.

The history is a text file in the app's private storage, a line per attempt, an
[RFC 3339](https://www.rfc-editor.org/rfc/rfc3339) timestamp and the code:

```
2026-12-12T17:09:47+01:00 SR35
2026-12-12T17:27:33+01:00 BL23432
```

The exported CSV is the same with a header and a comma:

```
time,attempt
2026-12-12T17:09:47+01:00,SR35
2026-12-12T17:27:33+01:00,BL23432
```

## Install

Grab the latest APK from the [Releases](../../releases) page, or add this repository to
[Obtainium](https://github.com/ImranR98/Obtainium) to get updates. Android 8.0 or newer.

## Build

The only requirement is [Nix](https://nixos.org). All recipes run inside the project's `nix-shell`,
which provides JDK 17, Gradle, the Android SDK 35, `adb`, `gh` and `just` itself.

```sh
nix-shell
> just              # list all recipes
> just build        # → app/build/outputs/apk/debug/app-debug.apk
> just test         # unit tests: codes, taps, hold positions, the history file
> just check        # lint + unit tests
> just run          # build, adb install and launch on the USB-connected phone
> just screenshots  # re-render docs/screenshots
```

For a one-off from outside the shell, `nix-shell --run 'just check'` does the same.

The dev build installs side by side with any release build as **Campus Board Dev**
(`xyz.intiluha.campusboard.dev`). The application id is `xyz.intiluha.campusboard`: Android does
not allow a hyphen in it.

### Another board, or a new photo

The photo is `app/src/main/res/drawable-nodpi/board.jpg`. It fills the whole screen: the panel
with the holds is always in view, as large as fits, and how much of the surroundings shows depends
on the screen's shape. So the photo needs a generous margin around the board on every side.

What the app knows about the photo is written down by hand in
`app/src/main/kotlin/xyz/intiluha/campusboard/model/Board.kt`, in the photo's pixels: for each
column of holds the ends of the bottom rung and of the top one, the frame that must stay on
screen, and where the text line and the timer go. After replacing the photo, update them and run

```sh
> just calibrate    # → app/build/calibration.png
> just test         # among others: does the photo cover the usual screen shapes?
```

The first draws the tap areas (blue for the left hand, red for the right), every label position
and the frames over the photo, so a wrong number is visible at once.

## Release

```sh
just release            # signed app/build/outputs/apk/release/app-release.apk
just release-install    # …and adb install it
just publish v0.1.0     # build as version 0.1.0, tag HEAD v0.1.0 and attach the APK to a new GitHub Release at that tag
```

Releases are signed with the committed PKCS12 keystore `release.p12` (key alias `campusboard`). Only its
password is secret: `just release` prompts for it and hands it to Gradle as `KEYSTORE_PASSWORD`, which
is read only when a release task runs, never for debug builds or tests. Set the variable yourself to
skip the prompt. Keeping the keystore in the repo keeps the signing key stable across versions, which
is what lets Obtainium update the app in place from this repository's GitHub Releases. The APK's
version comes from the tag given to `just publish` (`v0.1.0` → `versionName` 0.1.0, `versionCode` 10000),
so each release is an upgrade; a bare `just release` or debug build is named after `git describe`. There is no CI:
releases are built locally.

`just publish` makes the tag locally and pushes it to the forge (the `hades` remote; `forge` in the
Justfile), then waits for the forge's push mirror to bring it to GitHub before it creates the release
there. The tag has to come that way: the mirror deletes a tag that exists on GitHub alone, and GitHub's
release page hides a release whose tag is gone.

The debug build is signed with the committed `debug.p12` (alias `androiddebugkey`, password `android`,
nothing secret), so every checkout on every machine produces the same dev signature and `just run`
can update the dev app wherever it was built.

Setting up the keystore (once, inside `nix-shell`; not done yet in this repository):

```sh
> just keystore           # keytool prompts for a password; `just release` will ask for the same one
> git add release.p12
```

## Licence

Beer-ware, see `LICENSE`.
