# Plan: rotors on the film clock, and a street light

**Approved (Tim, 2026-12-15):** both parts, built on branch `film-clock-streetlight`. DECIDED S1 (a), S2 as proposed.

Both were raised by the cinematic trailer's concept (videos/cinematic/01_wildcatter-release-trailer/CONCEPT.md, 2026-12-15).
Tim asked for both plans on 2026-12-15. They are outside Phase 25, so each is a small change of its own, built only after approval.

## 1. Rotors follow the film's clock while a film records
**Problem.** Turning parts advance on the wall clock (`System.nanoTime()`), but a film60 take runs the game on game time and can
run slower than real time (`Filming`, `FilmClockMixin`). In a slow take, rotors spin too fast next to particles and the crane,
which follow game ticks.

**Change.**
- A new client-side `dev.wildcatter.client.RenderClock` with `nanos()`: `System.nanoTime()` normally; a clock that a film can
  install while it records (in film60, frames drawn × 1/60 s, so 3 frames a tick = exactly one tick of game time per 1/20 s).
- The six places that read the wall clock for drawing use `RenderClock.nanos()` instead: `KineticRenderer:55`,
  `ValveRenderer:43`, `ReactorConsoleRenderer:44`, `DayTankRenderer:37`, `RigSubstructureBlockEntity:1735`,
  `DrillingRigBlockEntity:289`. `CircuitManager`'s timing of the solve is not touched.
- `Filming.start` installs the film clock and `stop` removes it (Fabric game-test code only).
- **Gameplay is unchanged:** with no film recording, `RenderClock.nanos()` is the wall clock, as today.

**Tests.**
- Unit test: `Spin.angle` driven by a fake clock turns exactly rpm/60 turns a second of that clock.
- Fabric client check: film the pumpjack (9 SPM) in a film60 take slowed down on purpose. Measure one stroke in film frames: 400 frames
  (6.67 s at 60 fps) within one frame, where today it would be shorter.

## 2. Street light (pole-mounted LED roadway luminaire)
**Real-world counterpart.** An LED cobrahead roadway luminaire on a pipe arm on a distribution pole, fed from the 120/240 V secondary,
switched by a twist-lock photocontrol on top. Values from one real product, the Cooper Streetworks **Archeon Large (ARCH-L)**
spec sheet, its smallest light engine **PA3-90**:

| Value | Figure | Source |
|---|---|---|
| Input power | 93 W (label 90 W) | ARCH-L spec sheet, "Power and Lumens (PA3 Light Engine)" |
| Input current | 0.78 A at 120 V; 0.34 A at 277 V | same table |
| Power factor | about 0.99 (93 W / (120 V × 0.78 A)) | derived from the table |
| Input voltage | 120-277 V, 50/60 Hz (universal driver) | sheet, "Electrical" |
| Photocontrol | ANSI C136.10 3-pin (option PR) or C136.41 7-pin (PR7) twist-lock receptacle | sheet, "Options" |
| Weight | 27 lb (12.2 kg) | sheet |
| Effective projected area | 0.86 ft² | sheet |
| Mounting | slipfitter on a pipe arm | sheet, "Mounting" |

**In the game.**
- One block, `street_light`, hung on a pole like the fused cutout (`FuseBlock`'s pattern): it faces away from the pole, drops if
  the pole goes, and is drawn as the arm and cobrahead with the photocontrol on top.
- **Load:** a constant-power load of 93 W at PF 0.99 on the conductor it is wired to. The voltage comes from the world's standard
  (120 V NA, 230 V IEC; the driver's 120-277 V range covers both), never a fixed number. Wired by a lead or cable to the secondary,
  as other pole gear is.
- **Light:** light level 15 while lit, like `electric_lamp`.
- **Photocontrol:** lit only when energised and when it is dark (see DECISION S1).
- **Readout:** "Street light 93 W, 120 V, photocontrol: dark, ON".
- **Doc first:** `docs/street-light.md` (not a multiblock: one block, like the cutout), then the code.

**DECIDED S1 (a) (Tim, 2026-12-15): when the photocontrol switches.** Real photocontrols switch at a set light level at dusk and dawn. The game has no
lux value, so choose one:
- **(a)** On when the sky light at the block is below the game's own "night" (the time of day the moon is up, 13,000-23,000
  ticks), off otherwise. Simple, and the same for every street light.
- **(b)** On when the block's sky light level (0-15, which follows the time of day and weather) is below a threshold, so storms
  and shade switch it too. The threshold would be the game's value nearest the real turn-on level, proposed with its source.

**DECIDED S2 (Tim, 2026-12-15), as proposed: recipe.** Proposed: shaped from an `electric_lamp`, three iron ingots (the arm and housing), a copper ingot and a
glass pane. Tim may change it.

**Tests.**
- NeoForge scene `street_light_photocontrol`: on a pole on an energised 120/240 V secondary, it is off at noon and on at night
  (per S1), draws 93 W at the standard's voltage, and goes dark when the feeder's breaker opens.
- Fabric client: a screenshot of a row of street lights at night on a feeder.
- **Done** when the build and both full suites pass, PROGRESS and the Field Manual (POLES AND ARMS page) are updated, and the
  quest line gains it.
