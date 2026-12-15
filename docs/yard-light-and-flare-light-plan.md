# Plan: an LED floodlight for plant yards and substations, and light from the flare stack

**Approved (Tim, 2026-12-15):** both parts, every recommendation: DECIDED Y1 (a), Y2 (c), Y3 (a), Y4 (a), Y5 (a), Y6 (a), F1 (a),
F2 (a). Built on branch `yard-light-plan`. Conflicts 1 and 3 handled as the street light's were (a separate small change, not a
phase; the constant-power line goes under Components / Loads, not into the settled-decisions table).

Tim approved *planning* both on 2026-12-15, for the night shots of the
release trailer (videos/cinematic/01_wildcatter-release-trailer/CONCEPT.md). The 2026-12-15 filming found that "there are no plant or
yard lights (and the flare gives no light), so in 22 only the town lights", and that the 138 kV yard is dark at night in shot 21.

Both are outside the CURRENT phase (Phase 25, on branch `phase25`). Like the street light (docs/film-clock-and-street-light-plan.md)
they are small changes of their own, built only after approval. This plan follows the street light's pattern: one real product,
values from its spec sheet, any number not from a source marked *(proposed)*, and every open choice marked **DECISION** (all now DECIDED).

## 1. Floodlight (LED area floodlight for yards, substations and pipe racks)

### Real-world counterpart
An LED floodlight on a yoke or a tilt arm, bolted to a pole, a wall or structure steel (a substation rack, a pipe rack, a building's
eave). It is fed from the plant's lighting circuits and switched dusk to dawn by a photocell. The values come from one product, the
Lithonia Lighting (Acuity Brands) **RSXF2 LED Floodlight**, spec sheet rev. 01/10/23 (© 2011-2023), Acuity Brands catalog page
https://www.acuitybrands.com/products/detail/854453/lithonia-lighting/rsxf2-led-floodlight/up-to-44000-lumens, spec sheet PDF as
distributed by Gescan: https://cdn.gescan.com/PIM_Docs/Docs/STEP_ASSETS_PDF/439311023.pdf (Acuity's own PDF link,
img.acuitybrands.com/public-assets/catalog/854453/lithonia-rsxf2-flood-led.pdf, refuses automated fetches).

The proposed package is **P4** (DECIDED Y1 (a)), 4000 K, wide flood (WFL), MVOLT driver.

| Value | Figure | Source (RSXF2 spec sheet) |
|---|---|---|
| Input power | P4: 187 W (the family runs from P1 71 W to P8 326 W: 71, 111, 147, 187, 210, 244, 274, 326 W) | "Performance Data, Electrical Load" |
| Input current, P4 | 1.55 A at 120 V; 0.90 A at 208 V; 0.78 A at 240 V; 0.68 A at 277 V; 0.53 A at 347 V; 0.38 A at 480 V | same table |
| Power factor | sheet: "system power factor >90%". From the table at 277 V: 187 W / (277 V x 0.68 A) = 0.99 (the 120 V figure rounds to 1.00) | "Electrical"; derived |
| THD | < 20 % | "Electrical" |
| Lumens, P4 40K WFL | 24,730 lm, 132 lm/W; beam 116° H x 80° V, field 133° x 129° | "Lumen Output" |
| Input voltage | MVOLT: any line voltage 120-277 V, 50/60 Hz. HVOLT: 347-480 V. XVOLT: 277-480 V | ordering notes 2-4 |
| Photocontrol | option PE (button photocontrol, MVOLT or 347 V); option PER7 (7-wire twist-lock receptacle, ANSI C136.10/C136.41 cell DLL127F, 120-277 V) | "Options", "Accessories" |
| Mounting | IS: adjustable slipfitter on a 2-3/8 in OD tenon (standard). YKC63: steel yoke with 3 ft of 16-3 SO cord. AASP / AARP: adjustable tilt arm to a square / round pole. AAWB: tilt arm with wall bracket. All adjustable in 5° steps, up to 90° above horizontal; not within 4 ft of the ground | "Mounting", "Installation" |
| Weight | 33 lb (15.0 kg) | "Specifications" |
| Size | 28.3 in long x 13.4 in wide (71.9 x 34.0 cm); body 3.0 in (7.6 cm) high, 7.6 in (19.3 cm) with the arm | "Specifications" |
| EPA | 0.9 ft² (0.08 m²) at 45° | "Specifications" |
| Enclosure | die-cast aluminium body, acrylic refractive lenses, IP66, wet location | "Construction", "Optics", "Listings" |
| Lumen ambient multipliers | 1.05 at 0 °C to 0.95 at 50 °C | "LAT Multipliers" (not used in the game) |

Why this product: it covers the asked range (71-326 W), offers both 120-277 V and 347-480 V drivers, has the photocell options the
street light already uses (ANSI twist-lock), and its sheet lists every mount the game needs (pole, wall, yoke onto steel).

### In the game: `floodlight` *(id proposed)*
- **One block**, not a multiblock (as the street light and the cutout). Doc first: `docs/yard-light.md`.
- **Mounting (DECIDED Y4 (a)):** where it can go and what holds it up.
- **Drawn:** the body 719 x 340 x 76 mm (28.3 x 13.4 x 3.0 in) and 193 mm (7.6 in) high with the arm, from the sheet, so it fits
  inside one cell. The yoke or the tilt arm, the photocell on top and the lens are drawn at sizes marked *(proposed)* (the sheet's
  text gives no yoke drawing). The head is drawn aimed 45° below horizontal *(proposed: the sheet allows any aim in 5° steps; the
  PER7 option limits the aim to ±45° from horizontal)*. A lit and an unlit lens, as the street light's `street_light_lit` model.
- **Model tooling:** `tools/models/floodlight.py` and `tools/floodlight_assets.py`, run by `tools/make_assets.py`, as the street light.
  Existing materials only; any script-drawn texture is a `*_placeholder` listed in PROGRESS.md Known gaps.
- **Light:** light level 15 while lit, as `electric_lamp` and `street_light` (`lightLevel(state -> LIT ? 15 : 0)`). The game's block
  light cannot throw a 24,730 lm beam; DECIDED Y6 (a).

### Electrical
- **Load:** constant power, 187 W at PF 0.99 (DECIDED Y1 (a)), between one hot and the neutral, its impedance sized
  from the voltage it measured last, exactly as `StreetLightBlockEntity.build` does. Unlit, a 1 GΩ across it reads the voltage.
- **Which tier (DECIDED Y2 (c)).** The MVOLT driver takes any line voltage 120-277 V, so it can sit on the LOW tier (120 V NA, 230 V IEC)
  like the street light, or on one phase and the neutral of the INDUSTRIAL tier (277 V NA from 480Y/277 V, 230 V IEC from 400Y/230 V),
  which is what the 480Y/277 V panelboard's 1-pole 277 V branch breakers are for (docs/multiblocks/panelboards.md). Every one of
  those voltages is inside 120-277 V. **No voltage is written in the code:** the tier's `Voltage.nominal()` gives it.
- **Wiring:** as `electric_lamp` / `street_light`: a hot and the neutral on any face, by wire or cable touching it (for the INDUSTRIAL
  tier, `hotPort(..., Voltage.INDUSTRIAL, ...)` takes any of A, B or C, and the N port the neutral). No lead.
- **Energised:** more than half the tier's line-to-neutral voltage (`Tuning.BRIGHT_ABOVE`, the lamp's rule).
- **Control (DECIDED Y3 (a): the photocontrol).**
- **Lit:** energised AND (per Y3) dark. Unlit, its contact is open and it draws nothing.
- **Readout** (Power Meter or a click): `Floodlight 187 W, 277 V, photocontrol: dark, ON`; by day
  `Floodlight 0 W, 277 V, photocontrol: daylight, OFF`; unfed, the readout adds what to bring to it (the tier's label from
  `Voltage.label()`), as the street light's does.
- **Tuning** (new lines, each with its source comment): `FLOODLIGHT_WATTS = 187.0`, `FLOODLIGHT_POWER_FACTOR = 0.99`. The photocontrol
  reuses `NIGHT_FROM_TICK`, `NIGHT_UNTIL_TICK`, `PHOTOCONTROL_CHECK_TICKS`.

### Decisions for the floodlight (all DECIDED)
**DECIDED Y1 (a) (Tim, 2026-12-15): the performance package (its watts).**
- (a) **P4, 187 W**, 24,730 lm (40K WFL), 1.55 A at 120 V, 0.68 A at 277 V.
- (b) P2, 111 W, 16,248 lm: closer to the street light's 93 W.
- (c) P6, 244 W, 29,749 lm.
- (d) P8, 326 W, 44,398 lm (the sheet: P7 and P8 not available with the MFL optic; WFL is fine).
- **Recommendation: (a).** Mid-range of the family, inside the 100-300 W asked for, and twice the street light, so a yard light
  reads as bigger than a street light on the Power Meter.

**DECIDED Y2 (c) (Tim, 2026-12-15): which tier feeds it.**
- (a) LOW only (120 V NA / 230 V IEC), as the street light: a substation's station-service transformer or a pole transformer feeds it.
- (b) INDUSTRIAL only, one phase to neutral (277 V NA / 230 V IEC), from the 480Y/277 V panelboard's 1-pole branch: plant lighting.
- (c) Either: it connects to whichever of the two tiers touches it, as the real MVOLT driver runs on both. The LOW and INDUSTRIAL ports
  land on **separate** node pairs so the two tiers are never joined through the light; it draws from one only (proposed rule: the
  INDUSTRIAL pair if it is energised, else the LOW pair *(proposed)*), and the readout says which.
- **Recommendation: (c)** It matches the driver and both real uses (120 V at substations, 277 V on plants). It is the most code: the
  separate node pairs need a NeoForge check that a light touching both tiers does not tie them. If Tim prefers the smaller change, (a).

**DECIDED Y3 (a) (Tim, 2026-12-15): what switches it.**
- (a) Photocontrol only, the street light's rule (DECIDED S1 (a): dark from 13,000 to 23,000 ticks). Sheet options PE / PER7.
- (b) A redstone input only (a lighting contactor worked by a switch or a PLC output), on whenever powered and the signal is high.
- (c) Photocontrol AND a redstone override: lit when energised and (dark OR redstone high), so a switch can light it by day for work.
- (d) No control of its own: on whenever energised; switched by its branch breaker.
- **Recommendation: (a).** Same rule as the street light, nothing new to explain, and the trailer's cue (a breaker closes at night,
  the lights come on) already works. (c) is a natural follow-on and could go under ROADMAP Ideas.

**DECIDED Y4 (a) (Tim, 2026-12-15): where it mounts.**
- (a) Both real mounts: **on a wood pole's side** (the AARP round-pole tilt arm), placed, latched and dropped as the street light; and
  **on any sturdy face of a solid block** by its steel yoke (YKC63): a wall, a ceiling, the top or side of a steel beam or a pipe-rack
  member, the side of the 138 kV crossbeam. On a block face it drops when that block goes, as a vanilla wall torch does. The block
  gets a `FACE` (floor, wall, ceiling) and `FACING`, like a vanilla button.
- (b) Pole side only, as the street light.
- (c) Yoke on a block face only.
- **Recommendation: (a).** The trailer needs it on the yard's steel and on the plant's racks, which are blocks, and on poles at the
  yard's edge.

**DECIDED Y5 (a) (Tim, 2026-12-15): recipe.**
- (a) As the street light's, with a steel ingot for the yoke: shaped, an `electric_lamp`, three iron ingots (the body), a copper ingot
  (the leads), a glass pane (the lens) and a `steel_ingot` (the yoke).
  ```
  I I I
  C L S
  . G .
  ```
- (b) Closer to the sheet's materials: three `aluminium_ingot` (die-cast aluminium body), a `plastic_sheet` (acrylic lens), a
  `steel_ingot` (yoke), a copper ingot and an `electric_lamp`. Aluminium and plastic arrive late (chemicals and refining chapters),
  later than the substations and plants that want it.
- **Recommendation: (a)**, so it is available when the first plant and substation are. Tim may change it.

**DECIDED Y6 (a) (Tim, 2026-12-15): how far its light reaches.**
- (a) Light level 15 at its own cell only, as every Wildcatter light. A yard needs several, about one per 15 blocks.
- (b) Also put invisible light sources (vanilla `minecraft:light` blocks, or a hidden block of our own) along its aim, to stand for the
  beam. Placing and removing blocks in other cells, keeping them clear of players' builds, and the relighting of many cells make
  this costly and fragile.
- **Recommendation: (a).** Honest to the game's lighting and cheap. Note the limit under Known gaps.

## 2. Flare light (the flare stack lights its surroundings while it burns)

### Real-world basis
A burning flare lights the ground and plant around it at night: flares are among the brightest night-time sources on Earth and are
detected from orbit by NOAA's VIIRS Nightfire product, which fits each flare's temperature, area and radiant heat
(NOAA NESDIS, "Revealing the Night Sky: Detecting Natural Gas Flares with VIIRS",
https://www.nesdis.noaa.gov/news/revealing-the-night-sky-detecting-natural-gas-flares-the-visible-infrared-imaging-radiometer-suite-viirs).
NOAA's ground-truth work ties a flare's radiant output to its gas flow: 12 night flares of 750, 7,500 and 75,000 lb/h at the John
Zink test facility (Tulsa, 2018) confirmed "the correlation between flow rate and satellite derived radiative heat with 0.99 R2"
(Zhizhin, Elvidge, Kihn, Kodesh, "Ground-truth Calibration for the VIIRS Nightfire Detector of Gas Flares", NOAA GML 2018 abstract,
https://www.gml.noaa.gov/publications/annual_meetings/2018/abstracts/45-180321-A.pdf). So a bigger flow makes a brighter flame; how
that maps onto the game's 0-15 light levels has no source and is *(proposed)* wherever it appears below.

### How the code works today
- `LeasePartBlock.Part.FLARE_STACK` is a true-size big part, `Footprint.box(1, 10, 1, 0, 0)`: one column 10 cells high, block states
  `FACING` and `piece` (0-9). Only the main (bottom) cell has the block entity, `FlareStackBlockEntity`.
- The server tick runs every `Tuning.WELL_INTERVAL` (4) ticks: it pulls excess gas (`Pull.FLARE`) from the line on the bottom cell's
  sides, sums `burned`, and sets `running` (a `RunningSound`) on while gas came within the last 10 checks (2 s die-back).
- `RunningSound.update` sends a block-entity update packet (`sendBlockUpdated`) when it turns on or off. No block state changes, so
  **no light**: the client only draws FLAME and LARGE_SMOKE particles at y + 10.1 (just above the top cell) and plays the roar.
- The readout: `BURNING x.xx m3/s of gas the lease cannot use`. The trailer's flare burned 1.8 m3/s. One line can give up to
  `SEPARATOR_GAS_M3S x 4` = 6 m3/s (the pull cap per check).

### Proposed change
- A `LIT` boolean (or a `LIGHT` 0-15 integer, per F1) on the flare stack's block states only. `LeasePartBlock` is shared by five
  parts, so a small subclass `FlareStackBlock extends LeasePartBlock` adds the property, leaving the separator's and the tanks' state
  counts as they are (the flare goes from 40 states to 80 for a boolean). `BlockFactory` makes `FLARE_STACK` with it and its
  `lightLevel(...)`.
- Which cells carry the light: DECIDED F2 (a), the tip cell.
- The server sets it **when `running` turns on or off** (the existing debounced edge, so at most one relight per start or stop and
  never more than once per 2 s), with `setBlock(..., Block.UPDATE_CLIENTS)` (no neighbour updates, so `BigPartBlock`'s break checks
  are not woken). The big-part code that sets `piece` on placement keeps the default `LIT=false`.
- Blockstate JSON: the lit and unlit states use the same model (the flame stays particles). No new art.
- Readout unchanged, plus `, lighting the lease` while lit *(proposed wording)*.

### Performance
A block light change relights the cells within 15 of the source on the server and rebuilds the client's chunk sections around it.
One flare starting or stopping is cheap; a light level that follows the flow every 4 ticks would relight every 0.2 s per flare. So:
- with a fixed level (F1 (a)) the light changes only on the existing on/off edge;
- with a flow-scaled level (F1 (b)) the level is quantised into a few steps and must hold a new step for a set time before it changes
  (5 s *(proposed)*), so a steady flare never relights.

### Decisions for the flare (all DECIDED)
**DECIDED F1 (a) (Tim, 2026-12-15): the light level while it burns, and whether it follows the flow.**
- (a) **Fixed 15 while burning**, 0 otherwise (pilot alone gives none).
- (b) Scales with flow in steps, e.g. 11 below 0.5 m3/s, 13 below 2 m3/s, 15 above *(all proposed)*, held 5 s per step. Follows the
  NOAA flow-to-radiance relation in spirit, but the steps themselves have no source.
- (c) Fixed 15 while burning, and a faint glow from the pilot while it does not (level 3 to 5 *(proposed)*). Real flare tips keep a
  pilot lit; the readout already says "pilot lit".
- **Recommendation: (a).** Any burning flare is far brighter than a lamp, the game's maximum is 15, and a fixed level relights only
  when the flare starts or stops. (b) adds proposed numbers and relighting for a difference the 0-15 scale barely shows.

**DECIDED F2 (a) (Tim, 2026-12-15): which cells give the light.**
- (a) The **top cell** only (the tip, 9 m up; the flame is drawn just above it). The ground at the stack's foot then gets about level 6
  (15 less 9 blocks), a ring a few blocks out a little less.
- (b) **Every cell** of the stack while it burns, so the pad at its foot gets 15 as under a lamp. It lights the riser itself, which a
  real flame 10 m up does not do evenly, and it changes 10 block states per edge instead of 1.
- **Recommendation: (a).** True to where the flame is. Floodlights (part 1) light the lease pad itself; the trailer's shot of the
  flare at night then shows its glow high up and on the stack. If the Fabric screenshot shows the glow does not read, Tim can switch
  to (b) at that point.

## Files to change (on approval)
Docs first:
- `docs/yard-light.md` (new): the floodlight's counterpart table, block, electrical, decisions as decided, recipe, tests (the shape of
  docs/street-light.md).
- `docs/multiblocks/lease.md`: the flare's light (one line in the parts table and a sentence under Gas).
- This plan: "DECIDED" marks and, after the build, a "Values the build needed" table, as the street light plan has.
- `docs/ELECTRICAL_MODEL.md`, Components / Loads: one line that LED luminaires (street light, floodlight) are constant-power loads
  at PF 0.99, if Tim wants the settled model to say so (today the street light's doc says it; the model lists lamps as resistive).

Code (common):
- `block/FloodlightBlock.java`, `block/FloodlightBlockEntity.java` (new, copied from the street light's pair: mounting per Y4, tier
  per Y2, control per Y3).
- `GridBlocks.java` (the block, `lightLevel`), `WildcatterBlocks.java` (block entity type, registration), `Tuning.java`
  (`FLOODLIGHT_WATTS`, `FLOODLIGHT_POWER_FACTOR`).
- `block/FlareStackBlock.java` (new subclass with `LIT`), `BlockFactory.java` / `OilGasBlocks.java` (the flare made with it),
  `block/FlareStackBlockEntity.java` (set `LIT` on the on/off edge; readout).
- `item/Manual.java`: Field Manual pages (below).
- Resources: `blockstates/floodlight.json`, `items/floodlight.json`, models (generated), `lang/en_us.json`, `recipe/floodlight.json`,
  `loot_table/blocks/floodlight.json`, `tags/block/mineable/pickaxe.json`, `blockstates/flare_stack.json` (LIT variants, same model),
  quests JSON.
- Tools: `tools/models/floodlight.py`, `tools/floodlight_assets.py`, `tools/make_assets.py`, `tools/models/build.py`, `tools/scenes.py`.
- `CHANGELOG.md`, `PROGRESS.md`; ROADMAP Ideas gains Y3 (c) and the beam limit if Tim wants them listed.

### Field Manual
- **New page "YARD AND PLANT LIGHTING"** *(title proposed)*, after LOAD CENTRE AND PANELBOARD: the floodlight (watts from `Tuning`,
  tiers from `Voltage.label()`), where it mounts, its photocontrol, the readout, "one about every 15 blocks".
- **The lease page** (`Manual.java` line 138 today): "a burning FLARE lights the lease at night".
- POLES AND ARMS gains one sentence pointing to the floodlight on a pole's side (if Y4 (a) or (b)).

### Quest
- "Light the yard" *(proposed title)* in `distribution.json` after `substation` (requires `substation`, task: one `floodlight`), text:
  a floodlight on the yard's steel or a pole, fed from station service or the plant's 277 V lighting panel (per Y2), lit dusk to dawn.
- The flare needs no new quest; the lease quest's text in `oil_and_gas.json` can add that the flare lights the lease at night.

## Tests
- **NeoForge `floodlight_photocontrol`** (new `FloodlightScenes`, registered in `WildcatterNeoForgeGameTests`): on an energised
  480Y/277 V panelboard's 1-pole 20 A branch (the unit substation of the `panels` scene) and, per Y2, on a pole transformer's
  120/240 V secondary: off at noon, on at night, drawing 187 W at the tier's line-to-neutral voltage (read from `Voltage.nominal()`,
  never a literal), dark when its branch breaker opens. With Y2 (c): one light touching both tiers does not tie the 120 V and 277 V
  systems (each tier's voltage unchanged), and it draws from one only. An IEC run of the same scene (230 V on both tiers).
- **NeoForge `floodlight_mounts`** (per Y4): hung on a pole's side it drops when the pole goes; on a block face it drops when that block
  goes; set down away from both it is not touched.
- **NeoForge `flare_light`**: a separator with gas above three quarters piped to a flare: once it burns, the tip cell's block light
  (`getBrightness(LightLayer.BLOCK, ...)`) is 15 (per F1, F2); the gas stopped, the light is gone within 2 s plus one check; the
  separator's and tanks' block states are unchanged (no LIT property).
- **Fabric client screenshots at night** (in `WildcatterClientGameTest`, as `streetLights`): `floodlights`, a small substation yard and
  a pipe rack lit by floodlights; `flareAtNight`, a burning flare on a lease at night.
- Done when the build and both full suites pass, PROGRESS and the Field Manual are updated, and the quest line gains the floodlight.

## Known gaps (to list in PROGRESS when built)
- Block light cannot model a floodlight's beam (24,730 lm aimed at 45°): it is level 15 at the light and falls one level a block in
  every direction. A yard needs about one light per 15 blocks (Y6 (a)).
- The floodlight's lumens, beam angles, ambient multipliers and weight are recorded but not used.
- The flare's light does not follow flow (if F1 (a)); the flare's heat radiation on people and equipment nearby (API 521 sterile
  radius) is not modelled.
- Other open flames (the steam plant burner, the firebox, fireboxes on the rig) still give no light; not in this plan.
- No IEC-specific floodlight product: the same MVOLT driver covers 230 V, so the same sheet is used in IEC worlds.
- Substations in game have no station-service transformer part of their own: a yard light on the LOW tier needs a pole transformer
  nearby (Y2 (a) or (c)).

## Conflicts and notes found while planning
- **No CURRENT phase on `master`.** ROADMAP.md on `master` has no phase marked CURRENT (Phase 25 / 25a is CURRENT on `phase25`).
  CLAUDE.md says to work only on the CURRENT phase; like the street light, these are separate small changes Tim asked for.
- **CONCEPT.md says the flare has "no light"** (Machine animation table) and plans shot 8 at golden hour: if built, the trailer can
  re-shoot the flare at night and the table changes.
- **ELECTRICAL_MODEL.md lists lamps as resistive loads.** The street light (and this floodlight) are constant-power LED drivers.
  Not a settled decision, but the model's Loads line could say so (above).
- **The sheet's currents round:** at 120, 208 and 240 V, 187 W / (V x A) comes to 1.00; at 347 and 480 V above 1.0. PF 0.99 is
  taken at 277 V and sits inside the sheet's ">90%". The street light took its 0.99 the same way.

## Values the build needed
Recorded while building (2026-12-15). None changes a decided mechanic; the drawn sizes are marked *(proposed)*.

| Value | Used | Basis |
|---|---|---|
| Which pair it draws from with both tiers touching | the INDUSTRIAL pair while it is energised, else the LOW pair *(proposed, as planned)* | Y2 (c); the two pairs are separate nodes and a port meets only its own tier |
| Head drawn | 719 x 340 mm, 76 mm thick, heat-sink fins on its back | RSXF2 spec sheet, "Specifications" |
| Aim drawn | 45° below horizontal on a wall or a ceiling, 45° above on a floor *(proposed)* | the sheet allows any aim in 5° steps up to 90° above horizontal |
| Tilt arm (wall) | from a wall plate to the head's back, about 0.4 m *(proposed)* | the sheet gives 193 mm of arm height, not the arm's reach |
| Yoke (floor, ceiling) | base plate, post, cross bar and two arms to trunnions 0.45 m from the mount *(proposed)* | the sheet's text gives no yoke drawing |
| Photocell drawn | about 85 mm across, 65 mm tall *(proposed)*, as the street light's | a typical ANSI C136 twist-lock control |
| What holds it | a wood pole beside it (wall mount), or a sturdy face of the block it is fixed to (vanilla `isFaceSturdy`) | Y4 (a) |
| Flare light set | on the flame's own on/off edge (checked every 4 ticks, the flame held 2 s after the gas stops), without neighbour updates | F1 (a), F2 (a); the plan's performance note |
| Test gas | `SeparatorBlockEntity.testGas`, a game test hook filling its gas side | the flare takes only what a separator holds above three quarters |
| 277 V test feed | a 480 V set's three-phase cable (one phase and the neutral) instead of a panelboard's 1-pole branch | same voltage and wiring rule; keeps the scene small |
