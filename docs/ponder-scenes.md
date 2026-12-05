# Writing Ponder scenes

Pocket's Ponder scenes are files, not Java. Each scene is two files in `pocket/src/main/resources/assets/pocket/ponder/`:

- `<path>.json`: what happens and when
- `<path>.nbt`: the blocks it happens on

For example `subspace_compressor/intro.json` and `subspace_compressor/intro.nbt`.

## The loop

You need Ponder Studio in `pocket/src/debug/java/com/misterblusky9/pocketdebug/studio/`. It's dev-only and never ships. Run the dev client and open a creative world. Then:

1. **Make or load a layout.** Stand where you want the base plate and run one of these:
   - `/ponderstudio new my_block/intro 7` lays a fresh 7x7 plate under you.
   - `/ponderstudio load subspace_compressor/intro` pastes an existing layout under you.
2. **Build it.** The plate is layer 0, and its first corner is `[0, 0, 0]`.
3. **Save it.** `/ponderstudio save` writes the `.nbt` straight into the source folder.
4. **Find coordinates.** Look at a block and run `/ponderstudio pos`. It prints that block's scene coordinates and the exact point you're looking at. Click either one to copy it.
5. **Write the scene file.** Edit `my_block/intro.json` in your editor.
6. **Watch it.** `/ponderopen my_block/intro` opens it. After any change to the `.json` or `.nbt`, just open it again. There's no restart or rebuild.
7. **Before a release,** run `/ponderlang`. It writes every scene's text into `en_us.json` so players get it.

While Studio is running, Ponder's editing mode is on. Scenes show text straight from the file and number the plate edges. A mistake in a file shows as a red error with the step number instead of crashing.

## A scene file

```json5
// Comments are fine.
{
  "title": "Resizing with the Subspace Compressor",
  "components": ["subspace_compressor_core"],   // items that show this scene; no namespace means pocket:
  "tags": ["subspace_tech"],                   // optional Ponder tags to highlight
  "order": 10,                                 // scene order for a component, lowest first
  "plate": 7,                                  // base plate size, or {"x": 0, "z": 0, "size": 7}
  "view": 0.75,                                // optional zoom out for big scenes
  "length": 444,                               // optional: idle until this tick at the end
  "names": {
    "core": [4, 1, 3],                         // one block
    "crate": [[0, 1, 2], [1, 2, 4]],           // a box, corner to corner
    "drive": "core+motor"                      // other names joined with +
  },
  "steps": [
    {"at": 0, "show": "floor"},
    {"at": 5, "show": "core"},
    {"at": 13, "show": "crate", "as": "crate"},
    {"at": 25, "text": "The Subspace Compressor shrinks or grows whatever its beam hits", "point": "core", "key": true},
    {"at": "+22", "resize": "crate", "to": 0.5, "pivot": [2, 1, 3.5]}
  ]
}
```

`"at"` is the tick a step starts on, at 20 ticks a second. `"+22"` means 22 ticks after the step above it. Steps on the same tick run in file order. Nothing waits for anything else, so overlapping steps play at the same time.

`"floor"` always means the base plate. A different layout can be reused with `"schematic": "other/path"`.

### Where text and clicks point

- `"core"`: the top of that name
- `"center:core"`, `"west:core"` (or any side), `"bottom:core"`
- `"display:controls"`: a Shrinkray Controls' size display. Use `display_west:` and so on if it doesn't face north.
- `[3.5, 1.6, 5.5]`: an exact point
- `"offset": [0, 0.5, 0]` on the step nudges any of these

## Steps

Each step has `"at"` plus one of these:

| Step | Example | Notes |
|---|---|---|
| `show` | `{"show": "crate", "as": "crate", "from": "down"}` | `as` makes it its own section so it can move or resize later |
| `hide` | `{"hide": "crate", "to": "up"}` | A section name or blocks. A spawned entity's name removes it |
| `text` | `{"text": "...", "point": "core", "for": 60, "key": true, "color": "green"}` | `key` adds a keyframe. Without `point` it floats |
| `label` | `{"label": "256 RPM", "point": [1, 1.5, 5.5], "for": 120}` | A short coloured tag, for naming things |
| `click` | `{"click": "core", "item": "create:wrench", "button": "right", "sneak": true, "for": 30}` | `button`: right, left, scroll or none |
| `outline` | `{"outline": "pads", "color": "green", "for": 60}` | Outlines blocks |
| `box` | `{"box": [6, 1, 2, 6.3, 1.8, 2.8], "color": "input"}` | Any box. `cyan` and `yellow` match shrink and grow |
| `spin` | `{"spin": "drive", "rpm": -256}` | Kinetic speed |
| `redstone` | `{"redstone": "shiftLever+gearshift", "lever": "shiftLever"}` | Flips `powered` on every block named and shows the redstone pulse. `lever` limits the pulse to those blocks |
| `set` | `{"set": "lamp", "props": {"lit": "true"}}` | Any block property |
| `block` | `{"block": "crate", "state": "minecraft:air", "particles": true}` | Sets every block named to this state. `particles` breaks the old one |
| `spawn` | `{"spawn": "villager", "pos": [3.5, 2, 3.5], "yaw": 180, "as": "villager"}` | Yaw 180 faces north, toward the camera |
| `resize` | `{"resize": "crate", "to": 0.25, "pivot": [2, 1, 3.5], "ticks": 16, "ease": "smooth"}` | Sections, entities, or a list of both resized together around one pivot. An entity alone needs no pivot |
| `zap` | `{"zap": "crate", "grow": false}` | The cyan (or yellow) flash and sparkles as something gets resized |
| `move` | `{"move": "kart", "by": [4, 0, 0], "ticks": 40, "ease": "inout"}` | Moves a section. `"ticks": 0` jumps it there |
| `rotate` | `{"rotate": "door", "by": [0, 90, 0], "ticks": 10}` | Turns a section, in degrees |
| `walk` | `{"walk": "pig", "to": [3.5, 1, 0.6], "ticks": 114}` | Walks a spawned entity in a straight line, facing where it goes, legs moving |
| `source` | `{"source": "gearshift", "from": [5, 1, 6]}` | Tells a kinetic block which side its rotation comes from. A gearshift placed with `block` needs this so `powered` flips the right half |
| `kronk` | `{"kronk": [3, 1, 1]}` | Simulated's assembler lever pull |
| `keyframe` | `{"keyframe": true}` | A keyframe with no text |
| `pipes` | `{"pipes": "pump"}` | Restarts the pipe network at a Mechanical Pump, after its `spin` |
| `fill` | `{"fill": "tank", "amount": 12000}` | Fills any fluid storage with Levitite Blend. Name a multiblock tank's bottom block |
| `turning` | `{"turning": "inner", "speed": true}` | Create's rotation arrows, or its speed indicator with `speed` |

The Subspace Tech steps:

| Step | Example | Notes |
|---|---|---|
| `fuel` | `{"fuel": "core"}` | Fills a Subspace Compressor with Levitite Blend |
| `fire` | `{"fire": "core", "on": true, "growing": false}` | Starts or stops it. Leave out `growing` to let its spin decide, as with redstone. Set it when Shrinkray Controls command it |
| `glow` | `{"glow": "core+barrels", "mode": "shrink"}` | `off`, `shrink` or `grow`, for compressors and cannons |
| `reach` | `{"reach": "core", "to": 4}` | Draws a compressor's beam this many blocks long, whatever is in the way. Leave out `to` to go back to the real length. Use it for a beam that should pass where hidden blocks sit, or stop at something moving |
| `envelop` | `{"envelop": "crate", "from": [1.9, 1.5, 3.5], "ticks": 10, "grow": false}` | The in-game compression field over a section made with `as`, spreading from the block at `from` over `ticks`. `{"envelop": "crate", "pulse": true}` sends a pulse, so put one 10 ticks before each `resize`. `{"envelop": "crate", "off": true}` lets it fade |
| `lasso` | `{"lasso": "base"}` | Put this once, early: it draws the cannon's lasso whenever the base fires |
| `cannon` | `{"cannon": "base", "firing": true, "working": false, "growing": false}` | The Base's state. `working` turns the dial up while it resizes |
| `pads` | `{"pads": "pads", "lit": true}` | Lights Shrinkpad lenses |
| `lens` | `{"lens": "lensPad", "side": "north"}` | Opens a Shrinkpad lens |
| `controls` | `{"controls": "controls", "select": 0.25, "press": true}` | Picks a size and/or presses Shrinkray Controls |

Eases: `linear`, `smooth`, `in`, `out`, `inout`, `jump` (out and back), `settle` (slight overshoot), `elastic`.

Colors: `white`, `black`, `red`, `green`, `blue`, `slow`, `medium`, `fast`, `input`, `output`, plus `cyan` and `yellow` for boxes.

## Timing that holds up

- A compressor spools up in 64 ticks at 256 RPM (128 at 128 RPM), so its beam appears that long after `fire`.
- One resize step is about 16 ticks. Leave about 6 between steps.
- `glow` the compressor when its beam appears, not when it's fired.
- A compressor drops a target after 10 ticks with something in the way, so `envelop` off then, and start a new one when the beam reaches it again.
- Shrinkpads only light up after a redraw, so put `pads` a couple of ticks after the compressor's beam appears.
- Get the whole layout in within a second or two, and the first text within about three.
- Show something first, then name it. A label beats a sentence.
