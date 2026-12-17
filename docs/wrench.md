# The pipe wrench and the terminal screwdriver (approved by Tim 2026-12-02, branch `ports-wrench`)

Viewers' request: a pipe or cable run laid past several machines joins every one of them (the oil-field flare line takes two
products and reads BLOCKED), and there was no way to cut one connection. Tim's choices (2026-12-02): two tools, a pipe wrench and an
electrician's terminal screwdriver; blinds toggle freely, with no blind-flange item; a live lead cannot be lifted.

## Real counterparts
| In the game | Real practice |
|---|---|
| A **blind** on one side of a pipe | A blind flange (ASME B16.5 class 150) bolted on a flanged branch, or a spectacle blind (ASME B16.48) turned to its blank between two flanges: the branch is positively closed. |
| A **lifted lead** on one side of a wire or cable | The conductor taken off its terminal (lifted, not landed) and its end made safe, as an electrician isolates one circuit in a box. |
| Two runs side by side that do not join | Two lines that simply are not connected: no tee was ever made. |

## The tools
| Item | Real-world counterpart | Recipe (shaped; Tim may change either) |
|---|---|---|
| Pipe wrench (`pipe_wrench`) | 18 in (450 mm) heavy-duty straight pipe wrench, used here for the flange bolts | `SS·` / `·S·` / `·I·` (S steel ingot, I iron ingot): three steel, one iron |
| Terminal screwdriver (`terminal_screwdriver`) | Insulated electrician's screwdriver (IEC 60900, 1,000 V class) for terminal screws | `S` / `C` / `T` (S steel ingot, C copper ingot, T stick) |

Both are single items (stack of 1), and neither wears out. Their icons are Ludo art (`art/source/pipe_wrench.webp` and
`terminal_screwdriver.webp`, through `tools/process_art.py`).

## How they work
Right-click a pipe (the wrench) or a wire or cable (the screwdriver). The side changed is the one under the crosshair: the arm that
was hit, or, on the core, the face clicked.

- **Pipe wrench, on water pipe (2 in), steel pipe (4 in), slurry pipe (600 mm), the air header (600 mm) and the valves on them.**
  It toggles a blind on that side. A side can be blinded only if it would join (another pipe of its kind or a machine's nozzle) or is
  already blinded. Pipe to pipe, both pieces take the blind together (the spectacle blind between them); pipe to machine, only the
  pipe changes. A blinded side carries nothing: the run stops there for flow, for what a run carries, and for which machines it
  reaches.
- **Pipe wrench on instrument air tubing** (Tim 2026-12-13): caps that side (a tube cap), or takes the cap off. A capped side carries no
  air. Network cable push-fits and is unplugged with the screwdriver; the wrench says so.
- **Terminal screwdriver, on any wire or cable (single conductor, single-phase, three-phase, busway).** It lifts or lands the lead on
  that side. Only a side that would join, or is already lifted, can be changed. Wire to wire or cable to cable, both pieces change
  together; at a machine only the conductor changes. A lifted side has no arm, no lug or gland, and no connection in the circuit.
  - **Network cable** (Tim 2026-12-13): it unplugs the port on that side, or plugs it back. Nothing is read across an unplugged port.
  - **A live lead is refused:** if the piece reads more than 50 V (the shock-protection threshold of NFPA 70E, the same check the
    grounding clamp set uses), it says "Live: de-energise it first" and does nothing. Open the breaker first.

After a change the arms are redrawn and the circuit or the pipe run is found again at once.

## Kept
- A blind is a block state (`blind` on each side of a pipe: `false`, `true`, `flange`, `blind`), so a world from before loads
  unchanged; a neighbour update never removes it (only the wrench does), and it turns with a blueprint.
- A lifted lead is a mask in the wire's or cable's block entity, saved as `lifted` (one bit per side), and kept in blueprints (their
  `lifted` table, turned with the blueprint).

## Readout
The Power Meter on a pipe, tubing or network cable ends with `blind: east` (each blinded side; `capped:` on tubing, `unplugged:` on network cable); on a wire or cable with `not landed: north`.

## Look
`tools/wire_look.py` (pipes only): a `{name}_blind` model for each flanged pipe, the arm to the cell face ending in its weld-neck
hub, its flange and a plain steel blind plate of the same ASME B16.5 class 150 outside diameter (2 in: 152 mm; 4 in: 229 mm;
600 mm: 813 mm). Two blinded pipes face to face read as a flange pair with the blank between, as a spectacle blind does.

## Tests (NeoForge, `WrenchScenes`)
- `wrench_pipe_blind`: steel pipe carrying gas past two fireboxes; one side blinded: only the other fires.
- `wrench_flare_run`: two products on one run read BLOCKED; one blind leaves each run clean.
- `wrench_water_blind`: a pump past two boilers, one blinded: only the other fills.
- `wrench_cable_lifted`: a cable past two lamps, one side lifted: only the other lights; on a live cable the screwdriver refuses.
- `wrench_persists`: the blind survives a neighbour update; the lifted mask survives a save and load.
