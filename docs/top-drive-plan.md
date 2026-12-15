# Plan: a real top drive on the land rig

**Approved (Tim, 2026-12-15), every recommendation:** DECIDED D1 (a), D2 (b), D3 (b), D4 (c), D5 (b), D6 (b), D7 (a).
Built on branch `top-drive-plan` (from master).

**Why.** The release trailer opens on the top drive and drill pipe turning at 120 rpm
(videos/cinematic/01_wildcatter-release-trailer/CONCEPT.md, shot 1). The v2 take reads as a flicker on a dark collar, not a
turning top drive. The land rig is outside Phase 25 (CURRENT on `phase25`; master's ROADMAP marks no phase CURRENT), so this is
a small change of its own, built only after approval, like docs/film-clock-and-street-light-plan.md.

## 1. What the code does today (checked 2026-12-15, master `fe327dce`)
- **The head does ride down the stand.** `RigSubstructureBlockEntity.head()` (line ~1733) eases the drawn height toward
  `TOP_DRIVE_TOP - stand` while drilling, and back to `TOP_DRIVE_TOP` in a connection or when not drilling.
  `TOP_DRIVE_TOP = 6 + 27 + 3 = 36` m above the substructure's main cell (the ground). `advance()` calls `sync()` after every metre,
  and `getUpdateTag()` sends `phase`, `stand`, `connection` and `rpm`, so the client has the stand. The easing runs at 8 m/s down
  and 2 m/s up, on `RenderClock.nanos()`.
- **What went wrong in the shot was the camera.** `CinematicTrailerClientGameTest` (branch `films-cinematic01`, shot 1) waits for
  stand 12-22, then frames the camera at the fixed height 36.5 (the top of the stand), not at `36 - stand`. With the rig at
  stand 12-22, the top drive was 12-22 m below the camera. In the frame (`cin_v2_01_mid.png`), the "dark 0.16 m collar" is the
  torque track's bracket at mast y 30: a 0.4 m wide `iron` box behind the 0.2 m `steel` track, with 0.1 m showing on each side,
  level with a girt. The bracket is at exactly the framed height (36 above the ground). CONCEPT.md's note "the rig draws ... them
  at the top of the mast even while it drills" is wrong on this point (see §8).
- **A body is drawn, but it is small and the same colour as the mast.** `tools/models/land_rig.py`, `rotor_top_drive`: a
  0.7 x 1.1 x 0.7 m box in the mast's `engine` paint, a blue motor top, a 0.4 m dolly to the torque track, a bail and a
  0.7 m "traveling block" (2.3 m in all). `rotor_top_drive_quill` is 0.16 m across. The stand below is `rig_pipe`, the small
  rig's NPS 2 pipe (60 mm), in 16 pieces of 2 m.
- **Where it sits.** With h the drawn head height: body from h - 0.85 to h + 1.45, quill h - 1.5 to h - 0.85, pipe from
  h - 1.5 down 32 m. The stand's top (the saver sub's pin) is h - 1.5: 28.5 m above the floor at stand 0 and 1.5 m above it at
  stand 27 (a real stick-up). The pipe and quill turn at 120 rpm (`Spin`, divisor 1); the body only moves.
- **The steps.** The head moves 1 m each time a metre is drilled. At full power (4 ticks a metre, 5 m/s) that is smooth. Power-limited
  (the client test's 500 kW set drills at about 10 %), it slides 1 m in 0.125 s, then stands still for about 2 s (DECISION D3).

## 2. Real-world counterpart
The land rig's doc already names the top drive: "250-ton AC top drive, 400 hp (300 kW)", in a 142 ft (43 m) mast with a hook load of
about 165 t. A current product matches it exactly: the **NOV TDS-10SH**, a single-motor portable AC top drive for land rigs.
Source: NOV TDS-10SH brochure (5931_ENG_v01, 2019),
https://nov.com/media/nov/files/products/rig/rig-equipment/top-drive-systems/tds-10sh-brochure.pdf
(redirects to https://assets.nov.com/NCP4N68N/at/q8fw3e-g741qg-1epjnw/5931_RT_RE_TDS-10SH_Update_Broch_ENG_v01_WEB.pdf).

| Value | Figure | Where in the brochure |
|---|---|---|
| Hoisting rating | 250 tons, API-8C PSL-1; drilling (rotating) 250 tons | Technical specifications, "Rated capacities" |
| Drilling motor | one AC induction motor, forced-air cooled (blower), 400 hp; rated 1,155 rpm, max 2,400 rpm | "Drilling motor" |
| Transmission | 13.1:1 double-reduction helical gear, one speed | "Top drive" |
| Drilling speed | 0 to 182 rpm continuous | "Drilling parameters" |
| Drilling torque | 22,288 ft-lb (30,218 N·m) max continuous, at 88 rpm on the curve; 9,150 ft-lb at 183 rpm | specifications; torque/rpm curve |
| Make-up and break-out torque | 42,680 ft-lb (57,866 N·m) (the overview says 42,690) | "Drilling parameters" |
| Static locking brake | 50,000 ft-lb (67,791 N·m) | "Drilling parameters" |
| Pipe handler | PH-55: rotating link adapter, bi-directional link tilt, back-up clamp | figure; "System components" |
| IBOPs | upper (remote) and lower (manual), 6⅝ in API Reg RH, box and pin, 15,000 psi | "PH-55 pipe handler" |
| Drill pipe range | 2⅞ to 5 in OD, tool joints to 6⅝ in OD | "PH-55 pipe handler" |
| Elevator links | 250 or 350 ton API; 120 in (3,048 mm) drawn, 108 in optional; 350 T elevator drawn (ref.) | specifications; figure |
| Bail | 72 in (1,829 mm) | figure |
| Swivel | integrated "S"-type swivel, mud hose gooseneck | figure; "Portability" |
| Torque reaction | dolly frame on a guide beam (guide tube); guide beam spacing 1 ft-8½ in (523 mm) | figure; "System components" |
| Plan size | 2 ft-¼ in (627 mm) and 2 ft-4¼ in (717 mm) either side of the well's centre line, 1,344 mm across; well centre to torque frame anchor 1 ft-11½ in (599 mm) | plan-view drawing |
| Unit height | 18 ft-3 in (5,561 mm) | "Height" |
| Stack-up height | 27 ft-10 in (8,482 mm) (read here as the unit with the hook and traveling block) | "Height" |
| Weight | 18,000 lb (8,165 kg); guide beam kit for a 136 ft mast 10,000 lb | "Weight" |
| Mast | "compact enough to operate safely in a standard 136-ft mast" | overview |

The game's 120 rpm (`Tuning.TOP_DRIVE_RPM`) is inside 0-182 rpm. 400 hp at 120 rpm is about 17,500 ft-lb, under the 22,288
ft-lb continuous rating. The doc's 300 kW is 400 hp.

For comparison (D1), the larger **NOV TDS-11SA / TDS-11-800**: 500 tons, 2 x 400 hp, 37,100 ft-lb continuous at
110 rpm, max 228 rpm, working height 19 ft (5,791 mm), 28,000 lb (12,700 kg). Source: NOV TDS-11SA flyer,
https://assets.nov.com/NCP4N68N/at/c2h2kf9hppx95c5rh4jk/240776-EE-RE-TDS-11SA-FLYR-WEB.pdf

**DECIDED D1 (a) (Tim, 2026-12-15): which top drive.**
- **(a)** NOV TDS-10SH, 250 t, 400 hp: matches the doc's rating and power and the drive house's 300 kW load. Nothing in the game
  changes but the drawing.
- **(b)** NOV TDS-11SA, 500 t, 800 hp: a bigger-looking unit (two motors), but it changes the doc's rating and the drilling load
  (600 kW instead of 300 kW), and it is twice the mast's 165 t hook load.
- **Recommendation: (a).**

## 3. What is drawn
Sizes in metres from the brochure; anything else is *(proposed)*. Heights are above S, the stand's top (the saver sub's pin),
S = h - 1.5 as today, so the pipe, the stand's travel and every number in the game stay as they are.

| Part | Drawn | Size | Turns? |
|---|---|---|---|
| Saver sub | a short sub on the stand's top joint | S to S + 0.35, 168 mm OD (the 6⅝ in tool joint) *(length proposed)* | yes, 120 rpm |
| Lower and upper IBOP | two valve bodies, each with its actuator lugs (asymmetric, so the turning reads) | S + 0.35 to S + 1.35, 203 mm OD *(proposed, for a 6⅝ in API Reg connection)* | yes |
| Main shaft (quill) | the shaft out of the gearbox | S + 1.35 to S + 1.6, 0.16 m (today's quill) | yes |
| PH-55 pipe handler | rotating link adapter ring, back-up clamp, link tilt cylinders, round the IBOPs | S + 0.6 to S + 1.6, about 1.0 m across *(proposed)* | no |
| Gearbox | housing over the main shaft | S + 1.6 to S + 2.5, 1.34 m across (627 + 717 mm), about 1.0 m deep *(depth proposed)* | no |
| Motor assembly | the 400 hp AC motor upright on the gearbox, its blower motor and instrument J-box on top | S + 2.5 to S + 4.4 *(proposed)*, about 0.7 m diameter *(proposed)*, set to one side as in the figure | no |
| Swivel and gooseneck | the swivel housing beside the motor, the gooseneck turned toward the standpipe side | gooseneck about S + 3.5 to S + 4.0 *(proposed)* | no |
| Bail | the 72 in bail over the top | 1.83 m, top at S + 5.56 (the unit height) | no |
| Dolly frame | the frame up the back, with rollers on the mast's guide beam | S + 1.6 to S + 5.0 *(proposed)*; well centre to guide beam 0.6 m (599 mm) | no |
| Hook and traveling block | hook in the bail, block above it, its sheaves | S + 5.56 to S + 8.48 (stack-up height); split hook 0.75 m / block 2.17 m *(proposed)* | no |
| Elevator links and elevator | two 120 in links from the link adapter, a 350 T side-door elevator | links 3.05 m; elevator about 0.5 m *(proposed)* | no (tilt, D4) |

- **Fit.** At stand 0 the block's top is S + 8.48 = 37 m above the floor; the crown deck is 42 m up. At stand 27 the gearbox is
  3.1 m above the floor. The mast's free width inside its girts is 2.1 m, more than the unit's 1.34 m. The torque track today is
  0.75-0.82 m behind the well's centre line; the real guide beam is 0.6 m (D2).
- **Colours (existing materials only, no new textures):** see D6.
- **What turns:** the saver sub, the IBOPs, the main shaft and the stand, at the rig's rpm on `RenderClock` through `Spin` (as
  today). Everything else follows the head's height and does not turn. On a real top drive the pipe handler stays still while it
  drills; its link adapter turns only to orient the links *(proposed: not drawn turning)*.
- **Block-model limit.** A rotor is one block model, and `mlib` refuses boxes more than one block outside their cell
  (-16..32, 3 m in all). So the 8.5 m unit is drawn as several rotor parts, each translated by the head's height:
  `top_drive_quill` (turning: saver sub, IBOPs, main shaft); `top_drive` (pipe handler, link tilt, gearbox, lower dolly);
  `top_drive_motor` (motor, blower, J-box, swivel, gooseneck, middle dolly); `top_drive_bail` (bail, hook, upper dolly);
  `traveling_block`; `top_drive_links` and `top_drive_elevator` (the links' upper and lower halves and the elevator, turned about
  the link adapter's pins by one angle, D4). Optional parts from D2: `drill_line`; from D5: `land_rig_pipe`.

**DECIDED D2 (b) (Tim, 2026-12-15): what is redrawn round it.**
- **(a)** The top drive only (with its hook and traveling block, resized as above); the mast, its torque track and the drawworks
  as they are.
- **(b)** (a), plus the drill line: the lines from the crown's sheaves down to the traveling block, drawn as one part stretched to
  the block's height each frame, so the block is seen hanging and moving against the mast. Plus the mast's torque track moved to
  the real 0.6 m behind the well and drawn as a guide beam (523 mm across its rails) *(rail section proposed)*. The drawworks
  unchanged: its drum already turns in a connection.
- **(c)** (b), plus the drawworks redrawn.
- **Recommendation: (b).** The drill line shows the hoisting; the drawworks is not in the shot and already turns.

**DECIDED D3 (b) (Tim, 2026-12-15): smooth descent.**
- **(a)** As today: the head steps down 1 m for each metre drilled, eased at 8 m/s.
- **(b)** The server also sends the drilling rate (metres a second, sent when it changes by more than 10 % or stops *(proposed)*).
  The client moves the head down continuously at that rate from the last metre's height, held within that metre
  (`36 - stand - min(0.999, rate x time since the last metre)`). No change to drilling.
- **Recommendation: (b).** A power-limited rig, like the trailer's or the test's, otherwise visibly steps.

**DECIDED D4 (c) (Tim, 2026-12-15): the elevator links while drilling.** At the end of a stand the link adapter is about 2 m above the floor, so the
3.05 m links hanging straight put the elevator 1 m through the rotary table.
- **(a)** Hang straight, and accept the elevator clipping the floor in the last metres of each stand.
- **(b)** A fixed tilt toward the V-door, about 45° *(proposed)*, all the time while drilling.
- **(c)** Hang straight until the elevator is 0.3 m above the floor, then tilt toward the V-door just enough to keep it there,
  as a driller does with the link tilt when drilling down *(proposed)*. Back to straight in a connection.
- **Recommendation: (c).** It never clips, and it is how the link tilt is used.

**DECIDED D5 (b) (Tim, 2026-12-15): the land rig's drill pipe.** The land rig draws the small rig's NPS 2 pipe (60 mm) for its 8.5 in hole.
- **(a)** Keep it.
- **(b)** A new `land_rig_pipe` part: 5 in drill pipe (127 mm), with 6⅝ in (168 mm) tool joints every 9 m (the stand's three
  joints), in the TDS-10SH's pipe range; a hardbanding mark on each tool joint so the turning reads *(mark proposed)*.
- **Recommendation: (b).** The trailer's subject is the pipe turning, and the hole is already 8.5 in.

**DECIDED D6 (b) (Tim, 2026-12-15): colours.**
- **(a)** As today: the `engine` paint, the same as the mast.
- **(b)** Gearbox, pipe handler, dolly and swivel in `grey` (ANSI 61); the motor in `blue` (ANSI 70, as the drawworks and pump
  motors); bail, hook, links and elevator `iron`; saver sub and IBOPs `steel` with a `brass` mark; gooseneck hose `rubber`;
  nameplate decal on the gearbox. All existing materials.
- **Recommendation: (b).** In the engine paint the top drive disappears against the mast. (The real unit's paint is not stated in
  the brochure, so it is not copied.)

**DECIDED D7 (a) (Tim, 2026-12-15): a sound loop.** CONCEPT.md says "no rig sound loop".
- **(a)** Out of scope.
- **(b)** A top-drive motor and gear loop while it drills (a Ludo sound, a new task).
- **Recommendation: (a).**

## 4. Where it is
- The drawn height follows the existing head: `TOP_DRIVE_TOP - stand` while drilling (with D3, smoothly), `TOP_DRIVE_TOP` in a
  connection and when not drilling. Nothing about the head's target is wrong, so it is kept.
- Add a client-side accessor `drawnHead()` (the last eased height) so tests and films can frame on the top drive instead of on a
  fixed height.
- For the trailer (not part of this change; the films branch): shot 1 should frame at `drawnHead()`, which today already shows
  the small body. The retake waits for this build.

## 5. Files to change
Docs first:
- `docs/multiblocks/land-rig.md`: the `top_drive` row names the NOV TDS-10SH and its values (250 t, 400 hp, 0-182 rpm, 5,561 mm,
  8,165 kg); "Moving parts" lists which parts turn and which only ride, the links' tilt (D4), the smooth descent (D3), the drill
  line and guide beam (D2), the 5 in pipe (D5).
- Field Manual (`item/Manual.java`, LAND RIG page): one sentence: "The TOP DRIVE (250 t, 400 hp) rides down the mast's guide beam
  as the rig drills each 27 m stand, turning the pipe at 120 rpm; in a connection the drawworks hoists it back to the top."
Code and models:
- `tools/models/land_rig.py`: the rotor parts in §3 (D2, D4, D5 as decided); the mast's guide beam (D2 b).
- `common/.../kinetic/RotorBlock.java`: new `Part` values (`TOP_DRIVE_MOTOR`, `TOP_DRIVE_BAIL`, `TRAVELING_BLOCK`,
  `TOP_DRIVE_LINKS`, `TOP_DRIVE_ELEVATOR`, `DRILL_LINE`, `LAND_RIG_PIPE`, as decided).
- Generated assets: `blockstates/rotor.json`, `models/block/rotor_*.json`, and the `top_drive` item's model (today it is the
  parent `rotor_top_drive`; it becomes its own reduced whole-unit model, so the item still shows the whole top drive). Keep only
  these files from the generator's output (PROGRESS Known gaps: a full `make_assets.py` run rewrites about 560 unrelated files).
- `common/.../block/RigSubstructureBlockEntity.java`: `rotors()` builds the new parts at the head (links turned by D4's angle,
  drill line stretched); `head()` with D3; `drawnHead()`; the rate in `getUpdateTag()` (D3).
- `common/.../Tuning.java`: only drawn values with a source comment (unit height 5.561, stack-up 8.482, links 3.048, bail 1.829,
  guide beam offset 0.599), no gameplay values.
- A plain-Java helper for D4's angle (no Minecraft imports), so it has a unit test.
- `PROGRESS.md`: a section for the change, with its Known gaps.

## 6. Tests
- **Unit test (common):** D4's link angle: 0 while the elevator clears the floor, keeping it 0.3 m up below that, never past 90°.
  With D3, the drawn height is `36 - stand` at a block's sync and never more than 1 m below it.
- **Fabric client check (extend `landRig` in `WildcatterClientGameTest`):** once it drills,
  - the client's `drawnHead()` is `36 - stand` (within the easing) and falls as the stand grows; in a connection it goes back to 36;
  - with the film clock fixed (`RenderClock`, as in the film-clock check): a camera 3 m north of the head at the gearbox's height,
    looking at the IBOPs. Two screenshots at clock times 1/16 s apart (45° at 120 rpm). The image difference over the
    IBOP/saver-sub region is above a threshold *(proposed: 2 % of its pixels changed)*; over the gearbox and motor it is about
    zero (they do not turn). Saved as `wildcatter-land-rig-top-drive-a/b` for review.
  - A wide screenshot of the top drive in the mast at mid-stand, for review.
- **NeoForge:** no behaviour changes, so no new scene; the `landRig` scenes in `OilfieldScenes` must still pass (full suite).
  With D3 the update tag gains one value; drilling is unchanged.
- **Done** when `./gradlew build`, the full NeoForge suite and `runClientGameTest` pass (with `caffeinate -u -t 30` before the
  client), PROGRESS and the Field Manual are updated, and the screenshots are reviewed.

## 7. Known gaps (expected)
- No new textures; existing materials only. If Tim wants the real top drive's look, it needs Ludo art (none is planned).
- The mud hose (kelly hose) from the standpipe to the gooseneck is not drawn (its sag changes with the head; a later change).
- The service loop (the power cable) is not drawn.
- The link adapter does not turn; the back-up clamp and the IBOP actuator do not move (no make-up or break-out is drawn in a
  connection).
- No sound (D7).
- The top drive is not drawn moving with the pipe in a trip (the game has no trips; casing runs keep today's drawing).

## 8. Conflicts found in the docs
- videos/cinematic/01_wildcatter-release-trailer/CONCEPT.md (2026-12-15 retake notes) and `footage/README.md` say the rig draws
  only a 0.16 m collar and draws it at the top of the mast while drilling. The code moves the head down the stand, and draws a
  small body as well; the shot was framed at the fixed top height (§1). The "collar" in the frame is the torque-track bracket.
- docs/multiblocks/land-rig.md "Moving parts" says the quill and the stand turn and the top drive rides down. That matches the
  code; no conflict there.
- The doc's 250 t top drive in a 165 t mast is consistent (the TDS-10SH is rated for a 136 ft mast, the mast here is 142 ft).
- Master's ROADMAP marks no phase CURRENT; Phase 25 is CURRENT only on branch `phase25`. This plan is outside Phase 25.
