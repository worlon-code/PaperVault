# Motion, touch and feedback

Values taken from Artefact (`ui/glass/Motion.kt`, `Press.kt`, its `DESIGN.md`, `preview/`). Use
these names in code; no screen writes its own spring or duration.

## Transitions

Curve for pushes and sheets: cubic-bezier(0.32, 0.72, 0, 1), fast start and long soft landing.

| What | Spec |
|---|---|
| Screen pushed in | 420 ms on the curve |
| Back | 360 ms on the curve |
| Sheet, dialog card or document rising | 400 ms on the curve |
| Anything leaving | 260 ms; a sheet 240 ms, easing (0.3, 0, 0.8, 0.5) |
| Small change (title, chip, icon) | 260 ms |
| Fade | 200 ms, (0.25, 0.1, 0.25, 1) |

## Springs (damping ratio, stiffness), at the design's own settings

| What | Spec |
|---|---|
| Menu unfolding | width 0.68, 420; height a beat behind: 0.6, 340 |
| Round button opening into its menu | 0.6, 150 |
| Menu folding back | 1.0, 150; after choosing a row 1.0, 300 |
| Dialog, toast, switch thumb | 0.58, 420 |
| Small thing popping in | 0.45, 500 |
| Card or row pressed | in 1.0, 1800; out 1.0, 420; sinks to 0.97 |
| Glass control pressed | in 0.66, 620; out 0.5, 380; swells by about 4 dp |

## Motion settings

Calm, Normal, Bouncy (default) and Jelly scale bounce, speed, press and wobble. When Android's
"Remove animations" is on, start with Calm. Never put overshoot on transparency.

## Opening files

| From | What happens |
|---|---|
| Tap in PaperVault | Opens in the viewer; the card grows into the page |
| Hold, or ⋮ | Options unfold from that spot: Open with, Share, Print on top, then the list |
| Several chosen | Open (in tabs), Share, Move, Delete, More |
| Another app ("Open with") | Quick Preview: a card 84% of the screen high, over that app, dimmed and blurred (Android 12+). Needs no overlay permission |
| Quick Preview | Drag the header down 110 dp to close, up to open fully, with a tick at the threshold. Turning Quick Preview off opens the viewer directly |

Android's "Open with" takes one file. For several files PaperVault offers tabs, or Share.

## Haptics

Tap (button), Tick (notch, snap, drag threshold), ToggleOn and ToggleOff (switch), Rise and Fall
(added, removed), Press (long press), Confirm and Reject. Follow the phone's setting. Not on
every frame of a drag.

## Gestures

Hold a row or card for options (450 ms in the viewer drawing). Swipe down to close sheets and
Quick Preview. Pull down in the library to sync. Pinch and double tap to zoom pages. Back
always undoes one step first: selection, search, sheet, then the screen.

## Every screen must handle

- **Loading:** placeholders shaped like the content (M03), never a blank screen.
- **Empty:** what it is and one button to fill it.
- **Error:** what happened and what to do next; keep what the user typed.
- **Done:** a short message, with Undo when something was removed (M01, M02).
- **Long work:** progress with a Cancel, and it survives leaving the screen.

## Comfort

Touch targets 44 dp or more. Text follows the phone's font size. Both themes checked. Text on
glass changes between dark and light with what is behind it. Every icon button has a spoken
label. Colour is never the only sign.

## Not designed yet

Landscape and tablet layouts, very large text, right-to-left languages, keyboard and mouse.
