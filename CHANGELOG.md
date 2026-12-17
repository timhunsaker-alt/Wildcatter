# Changelog

## Unreleased

### A server crash fixed
- **A busy server no longer crashes when a substation, a switchgear lineup or a bus relay panel changes while its power is being worked
  out.** A relay could ask for the current of a breaker or of grounded cables that were no longer part of the circuit being solved. It
  now reads 0 A from them until the next solve.

### Thin wires and real conductor colours
- **Thin wires for 120 V and 240 V circuits.** Low-voltage cable, single-phase cable and branch cable carrying one hot are drawn as
  three small wires side by side (the hot, the neutral and the ground); on a North American world a 240 V circuit shows its two hots
  with the neutral between them and the ground. Each wire is 1 to 2.5 pixels by its size, and where three runs meet there is a small
  junction box. A run takes its look from which hots are live; switched off it keeps the look it had. Three-phase runs and the 480 V
  cables stay one round cable. Nothing electrical changed.
- **Real conductor colours.** Wires, the thin runs, the lugs at machines, overhead spans and the wire items' names use the world's
  standard: North America black, red and blue hots, a white neutral, a green or bare ground; IEC brown, black and grey, a blue
  neutral, a green-and-yellow earth. The Field Manual's CONDUCTORS page says which. Wire outlines are at least 2 pixels, so thin wire
  is easy to aim at.
- **Placed wires and lines give their colour in their name too** ("Bare Wire, black (LV)", or brown on an IEC world), wherever a block's
  name is shown: the colour of the wire as it is crafted and placed. A wire stepped to another conductor says which when you click it.
- **Insulator caps and cable terminations follow the same colours.** An insulator's cap, the clamp of a 138 kV string and a new band of
  phase tape on each cable termination are in their conductor's colour in the world's standard, and clicking one to step it names that
  colour. Ones already placed change by themselves.
- **The wire recipes' dyes changed to match:** every hot wire now takes black dye (it was red) and every neutral wire white dye (it was
  black), in both standards.
- A blueprint surveyed in a world of one standard is recognised as built in a world of the other, whatever its wires' colours.
- **Triplex service drops.** A house's hots and neutral strung between the same two poles are drawn as one twisted cable: the insulated
  hots wound round the bare neutral. Each span is still its own conductor: one that parts drops out of the bundle.

### Tailings cell: thick slurry counts as thick
- **The lined tailings cell now settles the solids its slurry really carries.** The thickened tails and paste that the Tailings mod makes used to fill
  it as if they were 40 % solids; now a 60 % underflow or a 78 % paste settles as that much, and gives back only the water it holds. The
  uranium mill's thickener sends its tails at 50 %, and the cell counts them so. Other tails are 40 % solids, as before.

### New pictures for two tools, a nameplate and a lamp
- **The pipe wrench and the terminal screwdriver have finished icons:** a red cast-iron wrench with a steel hook jaw, and a stout
  red-and-yellow insulated screwdriver.
- **The delta-wye unit substation's nameplate** is brushed steel, marked with a delta and a wye.
- **The ground detector's lamps glow a dull amber when dim,** as they do on a healthy system, so a dim lamp is easy to tell from a bright
  one or a dark one.

### Floodlight and the flare's light
- **Floodlight** (LED flood, 187 W): for plant yards, substations and pipe racks. Click it onto a wall, a ceiling, a floor or a steel
  member (it bolts on by its yoke), or onto a pole's side (it aims away from the pole); it comes down when whatever holds it goes.
  Its driver runs on either system: a hot and the neutral of the 120/240 V secondary (230 V IEC), or one phase and the neutral of the
  480 V system (277 V; 230 V IEC). With both touching it, it runs on the 480 V side and never joins the two. Its photocontrol lights
  it only at night and only while it has power: light level 15. Click it to read it ("Floodlight 187 W, 277 V (480 V tier),
  photocontrol: dark, ON").
- Recipe: an electric lamp, three iron ingots, a copper ingot, a glass pane and a steel ingot. Field Manual: YARD AND PLANT LIGHTING.
  Quest: "Light the yard" (distribution, after the unit substation).
- **The flare stack lights its surroundings** while it burns: its tip gives light level 15, whatever the flow, and goes dark with
  the flame.
- Fix: a medium-voltage switchgear main no longer crashes the server when a section of its lineup was not built into the same
  circuit (for example one placed in the same tick); its bus differential skips that section's currents for that solve.

### Relays wait their full time
- **Protection relays no longer trip early.** A relay counted the moment before a fault as if the fault had already been there, longest
  on a busy server: an MV switchgear feeder's 51N ground element, set to 0.5 s, could open after 0.4 s. Every timed relay element now
  counts only from when the fault appears: the 51N, the 51 time-overcurrent curves (switchgear, 13.8 kV feeders, substation
  transformers, the breaker relay cabinet), the generators' 51V and stator overcurrent trips, and the 50BF breaker-failure timer
  (0.15 s).
- The breaker relay cabinet's 50 opens its breaker its 5 cycles (0.1 s) after the fault appears, instead of in the same instant, and its
  under-frequency trip (81U) leaves a fault the 50 has picked up to the 50.

### Transformers arc as they burn out
- **A transformer that burns out from overload now arcs:** an arc flash (its crack, a blue-white glare, sparks and a moment of light),
  then the bang and smoke as before. A real one fails the same way: the overload cooks the winding insulation until it breaks down into
  a fault inside the tank. How much overload it takes, and how long, is unchanged, and the flash itself does no harm.

### Land rig: a real top drive
- The land rig's top drive is drawn at the size of a real 250-ton, 400 hp AC top drive (an NOV TDS-10SH): gearbox, motor and blower,
  swivel and gooseneck, pipe handler, bail, hook and traveling block, riding a guide beam at the back of the mast. The quill, the
  IBOPs, the saver sub and the drill pipe turn at 120 rpm; the drill line runs from the crown down to the block.
- While it drills, the top drive moves down the stand smoothly at the drilling rate (a power-limited rig no longer steps down a metre
  at a time); in a connection the drawworks hoists it back to the top. At the bottom of a stand the elevator links tilt toward the
  V-door to keep the elevator off the floor.
- The land rig now drills with 5 in drill pipe and its tool joints. The Top Drive item shows the whole unit. Play is unchanged.

### Street light
- **Street light** (LED cobrahead, 93 W): hangs on a pole's side facing away from it, like a fused cutout, and comes down with its
  pole. Feed it like a lamp: a hot and the neutral of the 120/240 V secondary (230 V IEC) touching it. Its photocontrol lights it
  only at night (from 13,000 to 23,000 ticks of the day) and only while it has power: light level 15. Click it to read it
  ("Street light 93 W, 120 V, photocontrol: dark, ON").
- Recipe: an electric lamp, three iron ingots, a copper ingot and a glass pane. Field Manual: POLES AND ARMS. Quest: "Light the street"
  (distribution).

### Filming
- While a 60 fps film records, turning and easing parts (rotors, valve stems, tank levels, rod banks, a rig's top drive) follow the
  film's frames instead of the wall clock, so they keep step with the rest of a take that runs slower than real time. Play is unchanged.

### Real nozzles on the later plants
- **Pipes** now join the parts of the acid, ammonia, alumina, boron, carbon, chemical, conversion, enrichment, ferroalloy, fuel, fuel
  handling, uranium mill, mud, nickel, oilfield, phosphate, potline, reactor, turbine island, wellfield, zirconium, BESS, containment
  and fuel storage plants, and the natural-draft tower, only at their outlets and the inlet faces they draw on, and draw an arm there
  (they drew none before). The turbine valve chest takes main steam on its top.
- **Slurry pipe** no longer joins a gas nozzle or a gas inlet on any process part (it carries no gas, so it carried nothing there).
  Steel pipe still joins slurry nozzles, so steel runs already on them stay connected.
- Right-click a part (empty hand or Power Meter): its readout ends with its ports, "ports: north inlet; south sulfuric acid".
- **Existing worlds:** a steel or slurry pipe on a face of these parts that is not an outlet or inlet stops connecting; it carried
  nothing there. Pump water is unchanged: it still reaches a part that uses it on any face (one water nozzle per part comes later).
  The centrifuges, take-offs, cascade cooling skid, choke manifold, BOP stack and sulfur vat are unchanged for now.

### Cable terminations and the riser guard
- **Cable termination, HV** (138 kV, 132 kV IEC; a 2 m composite column, one phase): cable into its base from below, a lead from the
  string above (spool) or a bare wire of its phase onto its top. Breaking either half takes it whole.
- **Cold-shrink cable termination** (12.47 kV, 11 kV IEC; 15 kV class, one phase): hangs on a pole's side over its riser like a fused
  cutout, a lead from the pin to its lug; it comes down with its pole. Right-click either with an empty hand to step its phase.
- **Riser guard** (8 ft): fits over the three cables at the foot of a 4.16 kV, 12.47 kV or 138 kV riser beside a pole (NESC 239D).
  It changes nothing electrically (insulated cable never shocks). Break a guarded cable, or use the pipe wrench on it, to get it back.
- Spools now string a lead to a termination's top (at most 6 blocks), as to a cutout or pole transformer.
- **Existing worlds:** nothing changes: cable ends against bare jumpers or insulator pins keep joining as before.
- Field Manual: CABLE TERMINATIONS. Quests: "Cable up the pole" (distribution) and "HV cable terminations" (refining, after DIST and HV).

### Ungrounded systems
- **Delta-wye unit substation** (1,000 kVA, 5.75 %Z): the unit substation with a delta MV side. Fed backwards from a genset it makes
  an ungrounded MV bus, 30 degrees ahead; never tie it to a wye-wye unit's bus (current circulates and overloads both).
- **Grounding bank** (MV, 2 x 2 x 1): a zig-zag transformer and a resistor that give an ungrounded bus a neutral and hold a ground to
  400 A for 10 s. Left on a ground past its rating, its resistor overheats and opens until it cools (10 minutes).
- **MV switchgear feeders now have a 51N ground element** (pickup 40 A, 0.5 s): it sums the three phases and trips only the faulted
  feeder. Step it with the other relay settings (off, 20, 40, 60, 80 A). **Existing worlds:** feeders already placed get 51N at 40 A.
- **High-resistance grounding cabinet** (480 V, 5 A): holds a ground to 5 A and alarms (light and PLC points GROUND FAULT and
  NEUTRAL A); it trips nothing.
- **Ground detector lamps** (480 V): three lamps phase to earth; a grounded phase goes dark, the others bright; PLC point GROUND FAULT.
- Field Manual: UNGROUNDED SYSTEMS. Quest: "Ungrounded systems" in the distribution chapter.

### Real ports on the remaining machines
- **Existing worlds:** a pipe or cable on a face that is no longer a port stops connecting. Right-click the machine (empty hand or
  Power Meter) and it names its ports; move the run there.
- **Pipes** now join only at: the firebox's back; the burner's front (bottom west cell); the condenser's two ends; each wellhead's
  front; the mud tanks' water suction (west side, near the south end) and, one cell over, their
  oil-mud diesel fill nozzle; the gas genset engine's gas train (the front of its block at the radiator end); the genset fuel tank's
  fill nozzle (the front, under the cap); the sides of the day tank and tower basin; the inlet and outlet faces
  of the gas plant, refinery, petrochemical, turbine and sales gas parts; the LPG bullet's bottom-ring sides.
- **Cables:** the air compressor (box on its right) and the 24 V supply (terminals on its back) now have a facing; ones already placed
  face north. A motor-operated valve takes its cable on its actuator: top of a level run, a free side of a riser.
- **Decant tower:** a new model with a facing (spigot on its front; towers already placed face north). Tails come in only at the spigot,
  on steel or slurry pipe; the decant water leaves only out of its bottom, on a water pipe down through the liner (the liner may be
  cut for it under the tower), and no longer goes straight into a machine touching the tower.
- **Fixed:** the sales-gas regulator skid draws its arm; instrument air tubing draws to air-actuated valves.
- **Cap and unplug:** the pipe wrench caps a side of instrument air tubing; the terminal screwdriver unplugs a network cable's port.
- The oil and gas wellhead, mud tank (water suction and diesel fill), genset gas engine, genset fuel tank, burner, compressor, 24 V supply and valve models show where their ports are.

## v0.11.0 (2026-12-12): real ports, the pipe wrench, cable short-circuit ratings

### Cable short circuits (Tim chose "Fix both", 2026-12-06)
- **A short no longer burns a big cable in a fraction of a second.**
  - **What changed:** a dead short used to heat cable on the same 120 s rule as an overload, so 500 kcmil MV cable burned in about
    0.65 s at 5.6 kA. Now a current more than 6 x the conductor's ampacity (a motor's locked-rotor multiple, more than any load draws)
    is a fault, and the conductor burns on its short-circuit withstand. That is the adiabatic I²t of IEEE Std 242 / ICEA P-32-382.
  - **The limits:** building wire and cable, as THWN copper, 75 to 150 C; MV cable, as XLP/EPR copper, 90 to 250 C; bare ACSR wire, to
    645 C. So 500 kcmil MV cable carries 5.6 kA for about 41 s, and 12 AWG carries 1,000 A for about 0.1 s.
  - **Overloads are unchanged:** up to 6 x, the 120 s rule still applies.
  - **What keeps the old rule:** busway, bus duct, wool and bare copper wire, covered ACSR, spans and the DC bus bars.
  - Readouts show "SHORT-CIRCUIT HEATING n% of its I²t withstand" during a fault.
- **A grounded cable cell reads its real current:** at a cell with protective grounds on it, the three clamp currents meet on the
  ground conductor and cancel, but the readout added them up. So it read, and heated on, 1.5 x the phase current (8,449 A on a
  5,632 A fault). It now reads 5,632 A.
- Scenes `feeder_51_clears_before_cable` (with its 50 off, the yard's feeder 51 clears a 5.6 kA fault in 1.0 s; the transformer's
  51 would take 1.9 s and the cable lasts 41 s) and `cable_overload_still_burns` (10 AWG at 3.6 x burns open in about 16 s, on the
  120 s rule).

### Substation feeder relay (Built From Scratch ep 7 and 8, Tim 2026-12-05)
- **The yard's feeder breaker now has its own relay:** a fault on a substation's 12.47 kV feeder used to wait for the transformer's
  relay. That relay's 51 is set at 150 % of the transformer's full load, so a feeder fault of a few thousand amps took about 2 s, and a
  500 kcmil feeder cable burned first. The relay panel now also holds a feeder relay (50/51) on the feeder breaker, the same relay as
  on a generator bus's feeders:
  - Its 51 picks up at the breaker's rating (IEEE moderately inverse, time dial 1), and its 50 at 8 x that.
  - It opens the feeder breaker alone, and the panel's reset closes it again.
  - The Power Meter sets it on the feeder breaker's upper cells.
  - The transformer's 50/51 is now the backup: it still opens both breakers and locks out.
  - Both relays' 50s are in the protection race, so a faster fuse or breaker further out clears its own fault alone.
- **The transformer relay reads the 138 kV line current:** it now reads the current through the 138 kV breaker's poles, where its CTs
  are. It used to read the largest delta winding current times 1.73. That is right for a balanced load, but on a phase-to-phase fault
  on the 12.47 kV side it read 13 % low.
- **Readouts:** the transformer's readout adds "feeder relay: 51 pickup 200 A (MI, TD 1), 50 at 1,600 A (now 0 A)", or "FEEDER TRIPPED
  (...)" after a trip. The feeder breaker's readout shows its rating and its relay settings.
- Scene `feeder_fault_trips_breaker`.

### Fixes (Built From Scratch ep 8, Tim 2026-12-05)
- **The cell rectifiers hold their setpoint and draw what they deliver:** a cell room closing onto a rectifier standing at its
  open-circuit voltage (a bus bar replaced, or the dial set before the bars were laid) took several times its setpoint for a moment
  (48 and 51 kA in the episode's cell room at 14 kA; 108 kA in the new scene), and the AC side then wanted 13-16 MW for 2.2 MW of DC.
  The rectifiers (4.16 kV and 12.47 kV) now act as current-limited sources: their current limit pulls an inrush back within the same
  solve, so the current never passes 1.25 x the setpoint, whatever the order of closing the run and setting the dial, and a soft start
  ramps the current up to the setpoint over 10 s each time the run closes or the dial is raised (a cell idle between batches picks up
  where it was: the rectifier holds the current it allowed while its run is open, for up to 10 s), so the inrush no longer pulls the
  12.47 kV line down until the rectifier drops out ("NO AC: UNDERVOLTAGE: 9286 V"). Their AC side
  takes the DC watts of the coming solve / 0.97 at power factor 0.95, at once: before, it lagged a solve and picked up at the drives'
  10 % a second, so it read "POWER LIMITED" at half the DC watts while climbing and about 1.0 x the DC watts when running (the
  `chlor_alkali` rectifier now reads 2494 kW of AC for 2.42 MW of DC). The rectiformer takes the same AC side; a rectiformer yard still
  pulls an inrush back from solve to solve. Scene `chlor_rectifier_power`; unit tests in `DcTest`.
- **The Oil mud quest ticks on a short oil-mud section:** the land rig gave the `oil_mud_drilling` milestone only on a drilling tick
  whose game time was a multiple of 200, so a section of a few seconds could miss it. It now gives it on any drilling tick on oil mud
  (the quest book still counts it once). Scene `oil_mud_quest`.
- **Not a bug: the chlorine train's liquefier on a 2 AWG drop.** Both of the train's boxes join in its one main cell. The episode's
  "liquefier NO POWER" came from its 480 V drop in the default 2 AWG cable (115 A), which the liquefier's 162 A heats until it burns
  open. Scene `chlor_train_supplies` shows both.
- **A three-phase line on a crossarm no longer shorts:** the two pins on a distribution crossarm and the pin on its pole top stand in
  neighbouring blocks, and with bare spans on them the circuit treated them as bare metal touching, so every three-phase pole line
  was a dead short between phases. On a real arm those conductors are about 1 m apart and do not flash over, and now the pins of one
  pole and arm never touch in the circuit (nor are two of the same phase joined: tie them with a span or a lead). Bare pins on
  different poles or arms that touch still short. Scenes `crossarm_three_phase_line`, `crossarm_neighbours_still_short`.

### Fixes (Tim, 2026-12-03)
- **Ungrounded buses read their true voltage to earth:** a bus with no ground of its own, such as the bus duct on a GSU's
  ungrounded delta, could read megavolts to earth (for example "A 255188120 V") because of a rounding error in the circuit solver. It
  now reads its line-to-neutral voltage (about 7,967 V on a 13.8 kV delta). A ground on one phase of an ungrounded delta puts that
  phase at earth and the other two at line-to-line, and nothing trips. The DC ground detector holds its poles at ±V/2 on any bus. Shock,
  arc and readouts all use the corrected voltage. Scenes `floating_bus_to_earth`, `ungrounded_delta_ground_fault`,
  `dc_ground_detector`.

### Fixes (Built From Scratch ep 6, Tim 2026-12-03)
- **Remote choke panel screen fits its window:** at small GUI sizes (the films' 480 x 270) the status column ran over the PUMP and
  OPEN buttons and the kill sheet, and was cut off at the window's edge. The screen now wraps its note, kill sheet and status column,
  sizes the gauges to the room left of the buttons (two rows of two when a row of four will not fit), plots the chart's traces under
  its legend, and leaves the chart out only when there is no room for it. Nothing it shows or does changed. Client scene `chokePanel`.
- **The shut-in line fits the action bar:** the driller's console said "SHUT IN: annular and rams closed. SHUT IN: SIDPP 13 psi,
  SICP 18 psi, kill weight 13.8 ppg (mud 12.87 ppg, 0.07 m3 pit gain), MAASP 49 psi", which ran off both edges at the films' GUI size.
  The action bar now reads "SHUT IN: SIDPP 13 psi, SICP 18 psi, kill weight 13.8 ppg", and the whole sheet ("Annular and rams closed.
  SHUT IN: SIDPP ..., MAASP 49 psi") goes to chat; the choke panel still shows every number. Scene `choke_kill`, client scene
  `chokePanel`.
- **"1 block", not "1 blocks":** the seismograph's echo ("about 1 block to its edge") and its field sizes, and the conductor spool's
  span, lead and spool-left messages, use the singular for one block.
- **No action bar behind the choke panel:** an action-bar message showed faintly through the panel's background while it was open. It
  is no longer drawn while the panel is open. Client scene `chokePanel`.

### New (viewers' request, Tim 2026-12-02)
- **Pipe wrench and terminal screwdriver:** right-click the side of a pipe with the pipe wrench to put a blind on it (or take it
  off); right-click the side of a wire or cable with the terminal screwdriver to lift its lead off the terminal (or land it). Nothing
  passes a blind or a lifted lead, so a run laid past several machines can leave one out. The screwdriver will not touch a live lead.
  The Power Meter says `blind: east` or `not landed: north`. Field Manual: PIPE WRENCH AND SCREWDRIVER (docs/wrench.md).
- **Real ports only:** pipes join a machine only at its real nozzles and cables only at its terminal box, and what is drawn is what
  flows. The water pump: discharge on top, terminal box on its right. The small steam turbine: exhaust and drain on its left, terminal
  box on its right (a conduit is drawn to the box). The boiler: feedwater on the left of its bottom block. The lease's parts: their
  own nozzles, as before for flow (now their arms agree). Field Manual: PORTS (docs/ports.md).
  - **Existing worlds:** a pipe or cable on a face that is not a port stops connecting. Right-click the machine to see its ports and
    move the run. A turbine's hot and neutral now leave together: run single-phase cable from its terminal box and split it further
    on.

### Changes (Built From Scratch ep 7, Tim 2026-12-02: the transformer readout)
- **Every transformer value says what it is:** each three-phase side reads line to line, and a wye side adds line to neutral in
  brackets: `12,431 V L-L (7,177 V L-N) on the 12.47 kV side`; a delta side reads `4,147 V L-L on the 4.16 kV side`. Pole
  transformers read L-N. The A, B and C listing stays, each value labelled. The heading names each side's winding (`4.16 kV delta /
  12.47 kV wye`) in place of "(line to line)". Before, a GSU's 12.47 kV side showed 7177 V with no label, which read as a fault.
- **A delta-wye unit is named by its use:** "generator step-up" only when a running generator is wired straight to its low side;
  "step-up" when power flows from its low side to its high side otherwise; "step-down" when it flows from the high side (or, with no
  power through it, by where the running generators are, looking across other transformers but not through this one). The dome's
  10 MVA 138 kV to 4.16 kV unit, which is the GSU's block, now reads "step-down"; episode 7's yard, fed from 12.47 kV behind the GSU,
  reads "step-up". The power transformers and the dry-type say their use the same way.
- **Injection pump:** its suction (the back end) and its discharge (on top by the thrust chamber) are drawn at the centre of its main
  column's cell and are ports only there; they were drawn on the seam between its two columns, so a pipe on either cell landed half a
  block off. **Existing worlds:** a pipe on the other column's cell stops connecting; move it one block over.

### Changes (Built From Scratch ep 8, Tim 2026-12-02)
- **Bigger grids are simulated:** the circuit size limit is 12,000 nodes (was 4,000, then 8,000). A radial grid that size solves in
  about 1.6 ms in the benchmark and about 1 µs a node in game; a group over the limit is still skipped with a warning. Scene
  `big_radial_grid_solves`.

### Changes (Built From Scratch ep 7, Tim 2026-12-02)
- **The dry-type transformer is delta-wye:** its 480 V side is a delta and its 208Y/120 V side a grounded wye that makes its own
  neutral, as a real general-purpose dry-type (NEMA ST 20; a separately derived system, NEC 250.30). Fed forwards, its 120 V loads now
  work behind an ungrounded delta: on the dome's 10 MVA step-down (whose 4.16 kV side is an ungrounded delta) and a wye-wye unit
  substation, a 120 V load drew nothing before, as its current had no way back to a neutral. Its readout says "Delta-wye
  transformer (high side +30 degrees)" and labels its high side line to line. Side effects, both real:
  - **Fed backwards** (a steam set on its 208Y/120 V side), its 480 V side is an ungrounded delta. Three-phase loads (the rig, the
    pumpjack, the three-phase heater) are unaffected; a 277 V load there has no neutral, and a ground fault there draws nothing.
  - **30 degrees:** its 480 V side is 30 degrees ahead of its low side. A steam set through a dry-type paralleled with a wye-fed
    480 V bus (a genset's) now circulates current and overloads the dry-type: never parallel a delta-wye with a wye-wye.
  - **Existing worlds:** a genset that synchronised at 0 degrees onto a bus a dry-type feeds: open and reclose its breaker so it
    synchronises again.
  - The phase-shift readout of every delta-wye unit now takes out the neutral displacement of an ungrounded bus upstream (it read
    +26 instead of +30 degrees behind one); grounded systems read as before.
  Proofs: unit test `deltaWyeMakesItsOwnNeutralBehindAnUngroundedSource`; scenes `dry_type_delta_makes_neutral`,
  `dry_type_delta_compact`, `dry_type_step_up_delta`, `dry_type_no_parallel`. Field Manual: DRY-TYPE TRANSFORMER.

### Fixes (Built From Scratch ep 8, Tim 2026-12-02)
- The bentonite dryer now switches to the oil-mud package when it has quicklime and ammonia. Before, it always chose plain
  bentonite as it loaded its first block, so the OBM package could never be made (scene `bentonite_dryer_obm`).

### Changes (Tim 2026-12-01)
- **High-voltage shocks arc:** from 4.16 kV up (by tier), a shock that lands jumps the air gap as an arc: a jagged channel of light
  from the conductor's nearest point to the body, and the arc flash at the body (its bang, blue-white glare, sparks and light, smaller
  at 4.16 kV and 12.47 kV than at 138 kV). From 12.47 kV up the arc sets the victim alight for 3 s (NFPA 70E: an arc flash ignites
  clothing), unless they are wet; water still doubles the damage. Damage, reach and the chance a touch bites are unchanged; 120 V,
  480 V and DC shocks keep their sparks. The arc blast is heard (IEEE 1584 / NFPA 70E: an arc's pressure wave, far over 140 dB close
  by): from 12.47 kV up a sharp crack and a thunder-like boom under the arc's own crack, carrying 64 to 96 blocks at 138 kV; at 4.16 kV
  one short bang. New particle `arc_channel`; settings `ARC_IGNITE_SECONDS`, `ARC_CHANNEL_POINTS_PER_BLOCK`,
  `ARC_JITTER`, `ARC_SCALE_*`; Field Manual page 10. Proofs `arc_shock_high`, `arc_shock_wet`, `low_shock_no_arc`.

### Changes (Built From Scratch ep 7, Tim 2026-12-01)
- **A receipt meter station takes only the plant's surplus gas:** it is downstream of the plant's fuel-gas take-off, as a real sales
  meter is, so the turbines, sets and burners on its run are served first. It draws as a flare does (the gas a plant's outlet holds above
  its back-pressure valve's three quarters), not as a machine; before, it pulled up to its 5 m3/s rating first come, first served, and a
  gas turbine on the same run flamed out. Proof `sales_gas_surplus` (a gas plant's 0.93 m3/s onto one run: a 1 MW set at a third of
  its load runs on while the receipt books 0.89 m3/s); `sales_gas` keeps the world's line account drained to its end, since another
  scene's receipt may book gas meanwhile.

### Changes (Built From Scratch ep 6, Tim 2026-11-30)
- **Generators ride through over-frequency at IEEE 1547's default settings:** an island trips its generators at or above 61.2 Hz for
  5 minutes, or at or above 62.0 Hz for 2 s (51.0 and 51.67 Hz on a 50 Hz world; 2 s rather than 1547's default 0.16 s,
  within its allowed range, as the sets' governors are droop only). It was 61.5 Hz for 1 s, an assumed delay, so the
  overshoot when a big load drops off (a land rig stopping, a casing run's load coming off) tripped every set on the island.
  Under-frequency is unchanged. Proof `overfrequency_ride_through`; `bfs06_land_rig` no longer resets its sets by hand.

### Fixes (Built From Scratch ep 6)
- **The Power Meter's sneak-click settings reach their block again:** sneaking with an item in hand, the game skips a block's own use,
  so the switchgear's pickup and frame, a relay cabinet's, an MCC bucket's, a soft starter's and a transfer switch's settings could not
  be stepped in play. The meter now hands a sneak-click to the block first and reads only if the block takes nothing. Proof
  `power_meter_sneak_pickup`. The episode's rig on the steam plant, then a gas set beside it: `bfs06_plant_rig`.

### Changes (Built From Scratch ep 5, Tim 2026-11-27)
- **The steam plant may be started on a small steam set through a dry-type, as well as on a genset:** the quest text and the Field
  Manual's steam plant page say so. The feed pump needs the industrial tier before the plant can start, and without three-phase cable
  (plastic) a genset's power reaches only what touches it. Proofs: `bfs05_steam_plant` (the plant from cold, lit with the starting set
  cold: the drum stays dry; with it running, the feed pump fills the drum and the plant runs) and `bfs05_unit_sub_line` (a unit
  substation fed from its 480 V side feeds the pole line through a bare medium-voltage wire beside the first insulator).

### Fixes (Built From Scratch ep 4)
- **The Field Manual's drilling page no longer sends the rig through a 60 A breaker:** a 60 A three-pole breaker ahead of the rig trips
  on its start (six times its 45 A for two seconds); the page now says to start the rig from a motor starter against its terminal box,
  its overload set to the rig's current. Proof `bfs04_rig_start`; the episode's layout in `bfs04_gas_genset` (the first proof of
  `gas_genset_running` in normal play).

### Fixes (Built From Scratch ep 3 re-film)
- **The power meter reads a big machine from any of its cells:** used on the drilling rig's or the pumpjack's terminal box (where the
  power lands) it took the click and sent no readout; it now reads the machine, as on its main cell. Proof `bfs03_meter_on_terminal_box`.
- **A long readout is held in game time:** the wrapped readout (ReadoutOverlay) counted its hold on the wall clock, so with the game paused
  or running slower than the clock (a filmed take) it went early; it now counts the game's ticks. Unit test `ReadoutOverlayTest`.

### Wire, cable and pipe
- **Wires, cables and pipes look connected:** where a wire meets a machine it lands on a terminal block in a brass lug; a cable goes
  through a cable gland; at a receptacle, lamp or heater the run is carried into the gear's box. A machine drawn smaller than its cell is
  reached at its surface. A pipe meets a machine's nozzle with a bolted flange pair, and has a welded fitting only where it turns,
  branches or ends (straight runs are plain).
- **Runs set by command or blueprint join up:** a wire, cable or pipe set beside another no longer leaves the older one without its arm
  toward it (placing by hand was not affected).
- **Thicker for bigger sizes:** wire, cable and span lines are drawn in four steps by conductor size (12/10 AWG small up to 500 kcmil
  very large; ACSR and MV cable likewise).
- **Undersized warning:** a wire, cable or span carrying more than its ampacity says so first in its readout and on the Power Meter,
  naming the smallest size that would carry the current ("UNDERSIZED: carrying 48 A; needs 6 AWG or bigger"). Wires never resize.
- **Single-phase cable:** hot, neutral and ground in one sheath for the low tier, in the building wire sizes; crafted from a hot wire,
  a neutral wire and a ground wire. It joins conductor by conductor. One-pole breakers and in-line fuses now pass the neutral and ground
  through. Light a lamp accepts it as well as separate wires; saves keep their progress.
- **Receptacle and plug:** a plug adapter facing the receptacle is drawn plugged into it, its cord back to the adapter's box; the
  receptacles are drawn larger (1.8 times true size, the 5-15 and 5-20 in a 4 in square box) so they read beside their wire.

### Steam turbine
- **An open circuit is not a load:** a starter turbine with only a hot wire to a lamp (no neutral back) counted the solver's tiny leak to
  earth (a few nanowatts) as output, so it drew a unit of steam a tick and could tick Raise steam with no loop. Below one watt
  (`Tuning.TURBINE_NO_LOAD_WATTS`) it now idles: no steam drawn and no `steam_turbine_generating`. Proof: `bfs02_first_power`.

### Oil well
- **A pumpjack clicked on its wellhead is set over it:** the strike's message, the quest and the well-site doc say to click the oil
  wellhead with a pumpjack, but the wellhead took the click for its own readout ("no pumpjack over it") and nothing was placed unless
  the player sneaked. With a pumpjack in hand the click now goes to the pumpjack, which snaps over the well facing the way the player
  faces. Proof: `bfs03_pumpjack_on_wellhead` (failed before the fix).

### Lease
- **The stock tank has its own recipe:** eight steel round an empty middle was also the dry storage canister's, the fuel tank's and the
  48Y cylinder's grid, and the crafting table gave a dry storage canister, so a stock tank (A stock tank of crude) could not be made by
  hand. It is now eight steel round a ladder (the tank's ladder and walkway). Proof: `bfs03_recipes`.

### Recipes
- **Every crafting grid gives one thing:** 29 more groups of recipes shared a grid (27 among Wildcatter's own, and the ground rod with
  the game's lightning rod, the empty drum with the cauldron), so the table made only one of each. Each now has its own grid; the
  new scene `recipes_unique` checks every Wildcatter crafting recipe against every crafting recipe loaded, mirrored shapes and tags
  included. Changed (old and new grids and why in `docs/questions/bfs-fixes2.md`, current grids in `docs/recipes.md`):
  - LiOH crystallizer: a hopper at the bottom in place of the piston. Aux feed pump: a copper ingot at the bottom middle.
  - LFP kiln: bricks in place of the bottom pipe. Magnesia chlorinator and titanium chlorinator: two pipes in the bottom corners.
  - Turbine generator: steel pipes in the bottom corners (the alternator keeps its grid).
  - Mud-gas separator: iron bars in the middle. Side strippers: pipes in the four corners. AN neutraliser: a cauldron in the middle.
  - Potash dissolver: a copper ingot in place of the bottom pipe. Emulsion blender: a copper ingot at the bottom middle.
  - 480 V busway: two iron ingots in its bottom corners. Generator bus duct: bricks in the corners (porcelain standoffs).
  - Generator bus relay panel: redstone in place of the copper.
  - IDR kiln, HCl synthesis unit, VPSA oxygen unit, cracked gas compressor: two pipes in the top corners.
  - Caustic evaporator and RHR pump: two pipes in the bottom corners. TiCl4 purification: a furnace at the bottom middle.
  - UF6 distillation columns: a second pipe in the middle. Hafnium column: bricks either side of its furnace.
  - Exhaust silencer: iron bars in the middle. Rod welder: a steel pipe at the bottom middle.
  - Empty 48Y cylinder: a copper ingot at the bottom middle; empty 30B cylinder: a copper ingot at the top middle (their valves).
  - Sub-base fuel tank: a steel pipe at the bottom middle. Equipment hatch: an iron door in place of the iron block.
  - Submerged arc furnace and nickel electric furnace: copper ingots in the top corners (electrodes).
  - Vacuum crystallizer: a hopper in place of the piston. Top drive: a chain at the top middle.
  - Empty drum: an iron nugget in the top middle (a closed drum with a bung).
  - Ground rod: copper, iron, copper in a column (copper-clad); three copper in a column is the lightning rod again.
  - IEC 60309 red 63 A receptacle: two iron ingots (one iron with four copper and red dye was the 480 V red wire's).

### Grounding
- **A ground rod against any cell of a big part grounds it:** grounding was searched only from the cell asked about (a big part's main
  cell for its readout), so the rig and the pumpjack read UNGROUNDED, and could shock, with a rod against their skid or terminal box. The
  search now starts from every cell of the machine; a one-block machine's search is unchanged. Proof: `bfs03_big_part_grounded`.

### Readouts
- **Long readouts wrap and stay up:** the action bar drew a machine's readout as one line that ran off both edges of the screen and faded
  after three seconds. A message wider than the screen is now drawn on several centred lines over a dark band and held 2 s plus 40 ms a
  character (at most 12 s); shorter messages are the game's own line. Both loaders. Proof: Fabric client scene `readout`.

## v0.10.2 (2026-11-26): the quest book checked for a fresh world

### Quest book
- **Item tasks stay met once met:** crafting a machine ticks its line and setting it down and running it finishes the quest. Before,
  items were counted live, so a machine quest only ticked with a spare machine in the pocket. Saves from 0.10.1 load as they are.
- **Milestones that fired too early:** the motor quest now asks for a motor started from a motor starter and up to speed (new key
  `wildcatter:motor_started`), not any running motor such as the rig's; the pole transformer quest asks for an energised pole-mount
  transformer (new key `wildcatter:pole_transformer_energised`), not the dry-type. `motor_running` and `transformer_energised` still fire.
- **Prerequisites that missed a real need:** crude needs lease (the stock tank takes no raw well fluid); casing_point needs the steam
  plant (the land rig is medium voltage); oil_mud needs ammonia; frasch needs casing_point (only the land rig stops in caprock);
  aluminium needs the crude unit (calcined coke for the pot) instead of the coke ovens; plastic needs the crude unit; the battery module
  and battery block need aluminium; battery graphite needs the substation; yellowcake needs the crude unit and the gas plant.
  Dropped where nothing is used: coke no longer needs the acid plant, the battery cabinet no longer needs the module or the genset (it
  needs the PLC, for its CPU), spent fuel no longer needs the reactor critical (it follows the nuclear island).
- **Machines the book needed but never taught** are tasks in the quest that needs them, named in its text: the land rig and lime kiln
  (casing point), barite mill (choke kill), bentonite dryer (oil mud), refrigeration compressor and stabilizer (gas plant), quench
  tower, cracked-gas compressor and cold box (plastic), coke drum and coke kiln (aluminium), nitrogen generator (battery graphite),
  lithium leach, carbonator and CO2 liquefier (cathode powder), induction furnace and AOD converter (fuel).
- **Control rods:** the RCCA quest asks for 5, as the reactor holds at LOADING with fewer.

### World rules
- **New rule `fastProduction`, off by default and in new worlds** (Tim, 2026-11-26): with it on, the time scale also multiplies the
  production rates of the lime kiln, the ammonia plant, the graphite line and furnace, the lithium and cathode plant and the zirconium
  line, for filming the long chains. Nothing electrical and nothing in the uranium and fuel chain changes. On the World Rules screen and
  `/wildcatter rule fastProduction`. See docs/time-scale.md, "Fast production".

### Tests
- New NeoForge scenes `quest_item_task_kept`, `quest_motor_started` and `fast_production`; `dry_type_runs_rig` checks the dry-type and the
  rig fire neither new key; `mv_span_flashover` checks the pole unit fires `pole_transformer_energised`. Rule scenes may run 1,200 ticks.

## v0.10.1 (unreleased): battery hazards, oilfield sounds

### DC
- **The 4.16 kV rectifier carries a copper tankhouse:** a cell set against it is held at its rating up to 25 kA (was its dial's
  16 kA in name, no ceiling in fact), within its transformer's 2.4 MW: above 16 kA its volts are held under 2.4 MW over the current.
  Nothing up to 16 kA changes. For Tailings' electrorefining tankhouse, 72 cells at 20.5 kA and 21.6 V.

### Ferroalloys
- **The moly roaster takes concentrate by hopper:** items in `#wildcatter:molybdenite_feed` or `#wildcatter:scheelite_feed` (Tailings'
  molybdenite and scheelite concentrate) go in by a hopper on its top, as well as slurry by pipe, so scheelite concentrate reaches the
  ferrotungsten route as items.

### Battery containers
- **Explosions and lightning** now set a battery container off, under the `bessThermalRunaway` world rule only: a blast that reaches
  it (it burns out instead of being blown apart), or lightning striking it with no ground rod within 4 blocks. With the rule off,
  nothing changes.
- **The PCS and the battery cabinet hum as they run:** the inverter whine is a running loop that rises with power, in place of a
  sound repeated every 4 s.

### Oilfield
- **New sounds:** the choke manifold's flow in a kill, the mud-gas separator with gas going through it, the storage compressor running,
  and the Frasch wellhead lifting.
- **Remote choke panel:** the mud weight and the pit gain are on two lines, so the pit gain is no longer cut off.

### Tests and films
- The `gas_storage` scene starts its 1 MW storage compressor from a real 4.16 kV supply (the peaker's feeder through a 1.5 MVA
  step-down transformer), no longer by a test hook.
- New client film scenes for the 0.10 trailers: `chokeKill`, `lostCirculation`, `saltCavern`, `frasch` and `bess`.

Decisions for review: `docs/questions/grid-batteries.md` (21-22), `docs/questions/oilfield-follow-ons.md` (24-25).

## v0.10.0 (unreleased): grid batteries and the oilfield follow-ons

### Grid batteries (Phase 22, `docs/multiblocks/grid-batteries.md`)
- **The LFP cell plant:** a graphite line, a 1.4 MW graphite furnace, an LFP kiln and a cell line turn graphite schist, lithium carbonate,
  phosphoric acid and iron into 52.2 kWh LFP battery modules. Graphite schist has its first use.
- **Battery containers, the PCS and the MV skid:** a 2.5 MW block of two 5 MWh containers on a distribution feeder, run alone or by a plant
  controller over control cable (up to four blocks). A 125 kW, 261 kWh battery cabinet for 480 V bases.
- **On the grid:** charging and discharging through the solver, frequency response at 4 % droop, peak shaving beside gensets; grid-forming
  mode makes its own voltage and frequency, black-starts a dead bus and holds its current to 1.2 per unit in a fault.
- **Cells that age:** state of charge, real losses (about 91 % round trip at the PCS), wear with cycles and heat, renewed with new modules.
- **Thermal runaway:** a new world rule, `bessThermalRunaway` (on in new worlds, off in existing ones): fire at a container, or a burning
  one beside it, sets it off. Leave a block between containers.
- PLC points on every PCS, cabinet and plant controller; a new quest chapter, Grid storage; three Field Manual pages.

Decisions for review: `docs/questions/grid-batteries.md` (9-20).

### The oilfield follow-ons (Phase 23, `docs/multiblocks/oilfield-follow-ons.md`)

#### Casing, losses and oil mud (23a)
- **SET CASING and the leak-off test:** rack casing joints and oilwell cement in the land rig's substructure; the stopped console's
  sneak-click runs and cements intermediate casing to the bit, then (after 3 m of new hole) the LOT reads the shoe's fracture gradient and
  the MAASP. A shoe within 12 blocks above a deep field holds 15.4 ppg; the open hole under the 30 m surface casing 14.0.
- **Lost circulation** (new world rule `chokeKill`): partial losses (an LCM bag through the mud hopper cures them and strengthens the
  shoe), total losses (no returns), and the underground blowout when a kick breaks the shoe.
- **Oil-based mud:** the tanks switch to OIL MUD; diesel off a pipe, water to 80/20, CaCl2 flake and the OBM package by hopper. No
  washout, never LOW GEL, 25 % faster; its diesel goes down the hole; a kick in it shows late. New part: the calcium chloride unit
  (15 kW). The barite mill grinds calcite to LCM; the bentonite dryer makes the OBM package.

#### The choke kill (23b)
- New parts: the choke manifold, the remote choke panel (its screen: kill sheet, gauges, the drill pipe chart) and the mud-gas
  separator (its vent to a flare stack). Under `chokeKill` a shut-in kick is killed by hand or by a PLC on the panel's points: wait and
  weight or the driller's method, losses when held too closed, a second kick when too open, gas on the floor through a blown separator,
  the flow check, WELL DEAD. With the rule off the one-minute kill stays.

#### Salt caverns and gas storage (23c)
- The brine wellhead keeps its cavern's record, leaches under a blanket, sends brine to a disposal well at the pump's full rate and stops
  at its walls; with the new world rule `cavernStability` it leaches on and breaches (flood or sinkhole). The sonar tool surveys it.
- New: the gas storage wellhead, the storage compressor (1.0 MW medium voltage) and the glycol dehydrator: debrining, cushion and working
  gas between 68 and 193 bar.

#### Frasch sulfur (23d)
- New: the Frasch wellhead, water heater, lift air compressor and sulfur vat: molten sulfur out of a dome's caprock at 2 t/h, with a
  bleed water well.

Six quests, six Field Manual pages. Existing worlds start with `chokeKill` and `cavernStability` off. Decisions for review:
`docs/questions/oilfield-follow-ons.md` (9-23).

## v0.9.0 (released 2026-11-19): PLC answers, breakers seen opening, the art pass

### PLC (Tim's answers of 2026-11-19)
- **HAND / OFF / AUTO at a glance:** hold the control key and every selector within 16 blocks shows its position over its device: HAND
  amber, OFF red, AUTO green (LOCAL and REMOTE on switchgear). Other mods' devices can join through `ControlDevice.hoaPositions()`.
- **Chart reset and pause:** every SFC chart has `SFC_INIT` (back to its initial steps, actions reset) and `SFC_PAUSE` (stopped where it
  is). A function block chart takes them from its caller; a program chart declares them with an AT or has them written online.
- **Memory card:** TO CARD also carries the CPU's RETAIN values, and FROM CARD puts them back by name. A CPU with no program and a card in
  its door loads the card and starts in RUN when its 24 V supply comes on.
- **A PLC may start a crane lift:** new crane points LIFT START, LIFT REFUSED, HOOK LOAD, RADIUS and WIND (4-20 mA) and AREA CLEAR. A
  start needs the crane in AUTO and passes its own interlocks: load chart, reach, slew path, ground, wind, and nobody in its swing area.
  Existing programs (RUN ENABLE) behave as before; the new points are added after the old ones, so landed signals keep their numbers.

### Breakers and faults
- The 12.47 kV and 138 kV yard breakers and the metal-clad switchgear show their position flag: red closed, green open.
- The breaker relay cabinet's instantaneous trip now opens its breaker after the real clearing time (5 cycles) rather than at once, so a
  reclose onto a fault is seen closing and opening again. Grounding clamps flash each time fault current starts through them.

### Art
- Ludo art for every remaining script-drawn icon (the ferroalloy, nickel, phosphate, lithium and titanium bags and drums, the zirconium,
  hafnium and fuel-line items, the quest book, the guy strand), the nine PLC modules and the control key, the breaker levers and the
  insulator caps. No placeholder texture is left.

### Fixes
- The client `wells` test reads its gas well while the boiler's steam is being drawn.
- The World Rules screen scrolls when every mod's rules are more than the window holds (Done no longer covers a row).

Decisions for review: `docs/questions/wave-a.md`. Tim's earlier accepted waves are marked in `docs/questions/`.

## v0.8.1 (released 2026-11-14): the first 480 V from steam, oilfield milestones

### Tim's answers to the quest book (2026-11-14)
- **Dry-type transformer** (`wildcatter:dry_type_transformer`): the first 480 V comes from steam. A 75 kVA shop transformer fed backwards
  from a steam turbine gives 480 V three-phase for the drilling rig and the pumpjack. Hand-made before plastic. Field Manual: DRY-TYPE
  TRANSFORMER.
- **A steam turbine on a firebox is rated by its fire:** 90 kW (a quarter of the firebox's 0.36 MW), and a firebox boiler boils up to 90
  steam a tick; one such set starts the drilling rig through the dry-type. Campfire sets stay 2 kW. Existing worlds: a firebox set only
  gains headroom; at its present load it makes the same power from the same steam, sags a little less and burns less fuel.
- **Quests:** "Step up to 480 V" in Three-phase power, needed by the drilling rig's quest. New milestones `wildcatter:pumpjack_running` and
  `wildcatter:well_struck`: the oil well and gas well quests now tick from a running pumpjack and a strike, not from wellheads.
- Decisions for review: `docs/questions/phase21-quests.md` (16-21; 1-15 accepted or answered by Tim).

## v0.8.0 (released 2026-11-14): Phase 21, the quest book

### Phase 21: the quest book
- **Quest book** (`wildcatter:quest_book`), given once on first join: a guide from punching trees to a reactor on line, in nine chapters
  (57 quests), every quest visible and the ones whose earlier quests are done marked next. Quests tick themselves off from what you carry,
  your advancements, and machines running near you; a world built before the book fills in at once. Small rewards, claimed in the screen.
- **For other mods:** chapters are data (`data/<namespace>/wildcatter_quests/*.json`), and `QuestEvents.milestone(level, pos, key)` is a
  public hook; Tailings and Farmings add their chapters this way. Format and keys: `docs/quests.md`.
- Decisions for review: `docs/questions/phase21-quests.md`.

## v0.7.0 (released 2026-11-13): Phases 15-20 and the time scale

### 16d2: monitor wells, excursions, groundwater restoration (built 2026-11-12 while Tim was away; decisions accepted by Tim 2026-11-13)
- **Monitor wellheads** on a header house's well pipe, 30-60 blocks from its patterns. With the world rule `isrExcursions` (on in new
  worlds) a house needs its ring (one every 40 blocks, 6 at least) to inject; under 0.5 % bleed its lixiviant front spreads to an
  EXCURSION, and after 3 game days injection stops until more bleed pulls it back.
- **Restoration:** sneak-click the header house: SWEEP, RO through a new RO unit (30 L/s), STABILITY, RESTORED.
- Decisions for review: `docs/questions/phase16-uranium.md` (41-45).

### 16c2: centrifuge crashes, the sampling autoclave, heels (built 2026-11-12 while Tim was away; decisions accepted by Tim 2026-11-13)
- **Crashes** (the world rule `centrifugeCrashes`, on in new worlds): never at random. A machine held at 30-60 % speed for 2 minutes, a
  casing without cooling past 15 minutes, overspeed, or a converter closing onto coasting machines: a bang, a puff of UF6 that hurts
  nearby players, a crashed centrifuge (steel and a rotor shard when broken), and a 20 % chance for each machine beside it.
- **Sampling autoclave:** signs off 30Bs (SAMPLED, n.nn %) in 30 minutes, or blends two to a chosen assay.
- **Heels and sampled 30Bs** (the world rule `uf6Cylinders`): the fuel plant takes only sampled 30Bs; emptied 48Ys keep 20 kg and 30Bs
  10 kg, counted when they are filled again.
- Decisions for review: `docs/questions/phase16-uranium.md` (36-40).

### 17c2: fumed silica, Pidgeon magnesium, chromium (built 2026-11-12 while Tim was away; decisions accepted by Tim 2026-11-13)
- **Fumed silica burner:** against the chlorinator, it burns the SiCl4 in hydrogen and oxygen to 25 kg sacks of fumed silica
  (`c:fumed_silica`) and 32 % hydrochloric acid on a pipe. Oxygen and hydrochloric acid are new pipe products.
- **Pidgeon magnesium:** a lime kiln fed dolomite burns dolime; the Pidgeon furnace (dolime, ferrosilicon and fluorspar, 0.5 MW of gas)
  makes 10 kg of magnesium an hour, cast into ingots at the end of each 12-hour cycle; a hopper on the magnesium cell takes them.
- **Chromium:** the chromate kiln roasts chromite with caustic soda to chromic oxide (it spills poison if broken while it holds chromate);
  the aluminothermic vessel fires it with aluminium to chromium metal, which the VAR furnace takes in place of chromite.
- Decisions for review: `docs/questions/phase17c-zirconium.md` (9-17).

### 19d: rods and the sodium sulfate (built 2026-11-12 while Tim was away; decisions accepted by Tim 2026-11-13)
- **Hafnium RCCAs:** 24 hafnium rodlets at the RCCA bench make a hafnium RCCA, worth 85 % of a B4C one, that never wears. The vessel
  takes any mix.
- **Worn B4C rods and the shutdown margin** (the world rule `reactorRodWear`, on in new worlds): a B4C RCCA burns its boron-10 while it
  is in at power, reads REPLACE at 30 % and loses worth past 40 %; the vessel reads the rods' shutdown margin and alarms SDM LOW under
  1,300 pcm. An RCCA taken out keeps its count.
- **Sodium sulfate:** a bagging station against the borax dissolver fills 1 t bags (`c:sodium_sulfate`); dump them in a lined cell
  through its decant tower.
- Decisions for review: `docs/questions/phase19d-rods.md`.

### 17c1: zirconium batches, scrap and hafnium (built 2026-11-12 while Tim was away; decisions accepted by Tim 2026-11-13)
- **Batches** (the world rule `zirconiumBatches`, on in new worlds): the Kroll reactor's two retorts alternate, 50 kg reduced for 5 hours
  and then 4 hours in the vacuum distillation; the VAR furnace melts 100 kg ingots twice, an hour a melt. The world's time scale shortens
  the waits. Existing worlds keep the steady flow.
- **Scrap** (same rule): 84 % of the metal reaches a tube; the pilger mill bins the rest as 25 kg bundles of Zircaloy scrap into a
  hopper under it, and the VAR furnace takes them back, up to 30 % of an ingot.
- **Hafnium:** HfCl4 drums (50 kg of Hf) drop under the hafnium column. Sneak-click the Kroll reactor for a hafnium campaign: the line
  follows the hafnium, and the pilger mill's fourth dies roll 3.6 kg hafnium rodlets for hafnium RCCAs.
- Decisions for review: `docs/questions/phase17c-zirconium.md`.
### 20c: lithium (built 2026-11-12 while Tim was away; decisions accepted by Tim 2026-11-13)
- Lithium hydroxide from spodumene by the sulfate route: a decrepitation kiln, an acid roast kiln, the lithium leach, a LiOH crystallizer
  (lithium hydroxide and sodium sulfate in 1 t bags) and a lithium carbonator; 0.5 t of LiOH.H2O an hour. A bag of lithium carbonate in a
  potline pot's hopper runs the pot 0.1 V lower. Spec: `docs/multiblocks/lithium.md`. Existing worlds are unchanged. Decisions:
  `docs/questions/phase20-chemicals.md` (27-34).

### 20b: titanium pigment (built 2026-11-12 while Tim was away; decisions accepted by Tim 2026-11-13)
- The mineral separator puts its ilmenite and rutile out as items to a hopper under it; the submerged arc furnace smelts ilmenite to
  titanium slag and pig iron; a titanium chlorinator, TiCl4 purification, TiCl4 oxidiser, VPSA oxygen unit and pigment finishing make 0.25 t
  of TiO2 pigment an hour on a chlorine loop. A bag crafts into 64 white dye. Spec: `docs/multiblocks/titanium-pigment.md`. Existing worlds
  are unchanged. Decisions: `docs/questions/phase20-chemicals.md` (15-26).

### 16b2: the full-size conversion plant (built 2026-11-12 while Tim was away; decisions accepted by Tim 2026-11-13)
- Four fluorine cell houses in series on bus bars from the 12.47 kV rectifier transformer (432 V, 6 kA), and a larger size of the
  reduction reactor, hydrofluorinator, fluorinator, cold traps and distillation columns, each 0.3 kg of U a second: a 48Y about every 8
  hours. Spec: `docs/multiblocks/conversion-extensions.md`. Existing conversion plants are unchanged. Decisions:
  `docs/questions/phase16-uranium.md` (36-40).

### 20a: the chlor-alkali plant (built 2026-11-12 while Tim was away; decisions accepted by Tim 2026-11-13)
- A full-size chlor-alkali plant, about a tonne of chlorine an hour: a brine saturator, the brine treatment, a membrane cell room of 52
  elements at 15 kA and 161 V (2.4 MW of DC) on a new 12.47 kV rectifier transformer, a chlorine train that dries, compresses and
  liquefies into ton containers, a caustic evaporator (50 % caustic) and an HCl synthesis unit (32 % hydrochloric acid). A brine wellhead
  solution-mines a salt dome. Spec: `docs/multiblocks/chlor-alkali-plant.md`. Existing worlds are unchanged. Decisions for review:
  `docs/questions/phase20-chemicals.md`.

### Time scale (Tim, 2026-11-10, branch `w-timescale`)
- **A world's time scale:** 1:1, 5:1, 10:1, 20:1 or 50:1. It shortens the long waits only: a real reactor heat-up and cooldown
  (`reactorRealHeatup`), the coke oven, digester and precipitator holds (`realResidenceTimes`), and dry cask cooling. Rates, fuel,
  motion and electrics stay real; the old compressed waits stay as they were. An existing world is 1:1.
- **World Rules on the Create World screen:** a button under Grid opens the time scale's five presets and every world rule, each at its
  new-world default. `/wildcatter rule timeScale <preset>` changes the scale later. A dedicated server reads
  `newWorld.timeScale` and `newWorld.<rule>` from `config/wildcatter.properties`. Other mods can add their rules to the screen.

### Tim's answers, grid and pit line (2026-11-10, branch `w-grid`)
- **Firebox:** one real heat rate, 0.36 MW, in every world: piped gas, biogas and liquid fuels last their heating value. A firebox on
  biogas or pipeline gas stays lit; one on a gas well burns far less gas for the same steam. A bucket of crude or diesel burns an hour.
- **Guy wires:** a Guy Anchor and Guy Strand. A pole whose line pulls it past its class load reads UNGUYED on the Power Meter and, if
  placed in this version, leans over time; a guy that holds the pull stands it plumb. Poles never break on their own; built poles never lean.
- **Pole transformer set by command:** in its default facing it turns its back to its pole. Built units keep their terminals.
- **Slurry Pipe (600 mm):** a rated large-bore slurry line, about 1 m3/s. **Air Header (600 mm):** blower air for flotation cells.
- **Decant tower:** a larger cell takes more slurry (20 kg a tick per 256 m2 of floor); built towers keep their rate.
- **Chlorinator:** takes zircon concentrate tagged `#wildcatter:zircon_feed` by hopper, at the kg its data file gives.
- Decisions: `docs/questions/answers-grid.md`.

### Fixes (branch `w-oom`)
- **Circuits no longer load chunks:** finding which circuit parts touch read blocks just past the edge of the loaded area, which loaded
  those chunks on the server thread on every solve. Round an area a server had just let go (a player walking away, a game test batch
  finishing) it kept reloading the chunks as fast as they unloaded, which could stall the tick and run the server out of memory.
  Circuits that are loaded solve exactly as before.

### 19c2 (fuel fabrication: HF recovery, IFBA and the real hardware; built 2026-11-12 while Tim was away; decisions accepted by Tim 2026-11-13)
- **HF recovery condenser** against the IDR kiln: its HF as 70 % aqueous HF (a new pipe product) for the conversion plant's HF column,
  which distils it over its kiln's sulfuric acid; the HF kiln then roasts less fluorspar.
- **IFBA coater** against the rod loader (Zircaloy tubes and boric acid); sneak-click the loader for 0, 32, 64 or 104 IFBA rods an
  assembly. In the reactor 104 IFBA rods start an assembly 3,000 pcm lower, burning out by 12 GWd/t.
- New world rule **`fuelNickelHardware`** (on in new worlds, off in existing ones): the assembly fixture takes 304 stainless and
  nickel-chromium alloy ingots for its hardware, and the rod loader the alloy for its plugs, instead of steel. Field Manual: HF RECOVERY,
  IFBA AND HARDWARE.

### 19c1 (fuel fabrication: inspection, scrap and lubricant; built 2026-11-12 while Tim was away; decisions accepted by Tim 2026-11-13)
- **Pellet inspection bench** between the grinder and the rod loader (1 % of pellets rejected) and **rod inspection line** between the
  welder and the fixture (X-ray, helium leak test, gamma scan; one rod in 200 rejected); rejects go out as **cans of UO2 scrap**.
- **Scrap oxidizer** against the granulator: scrap cans to U3O8, blended into the granulator's powder (up to a tenth).
- **Zinc stearate** (a zinc ingot and an animal fat, `c:animal_fats`; rotten flesh stands in) for the pellet press.
- New world rule **`fuelLineDefects`** (on in new worlds, off in existing ones): without zinc stearate the press reads NO LUBRICANT and
  a tenth of its pellets crack to scrap; the grinder's swarf goes out in cans; an assembly made without the inspection parts carries a
  leak chance (0.5 % each), rolled when it is loaded into a core. Field Manual: FUEL INSPECTION AND SCRAP.

### 17b2 (the alloy melt shop, built 2026-11-12 while Tim was away; decisions accepted by Tim 2026-11-13)
- **Induction furnace** (2 t, 1.5 MW at 4.16 kV or 3.3 kV, PF 0.95): melts a heat of the grade set by sneak-click (304, 316 or the
  nickel-chromium alloy) from bags of HC ferrochrome, cathode nickel, HC ferromanganese and ferromolybdenum and iron ingots by hopper.
- **AOD converter:** blows the ferrochrome's carbon to 0.05 % with oxygen from PSA oxygen generators against it and piped nitrogen.
- **Ingot caster:** twenty 100 kg ingots a heat to a hopper under it. New items: 304 and 316 stainless ingots (`c:ingots/stainless_steel`)
  and nickel-chromium alloy ingots. Field Manual: ALLOY MELT SHOP.

### 17b1 (the nickel smelter and refinery, built 2026-11-12 while Tim was away; decisions accepted by Tim 2026-11-13)
- **Nickel smelter:** the fluid-bed roaster takes nickel ore by hopper (or Tailings' concentrate carrying pentlandite) at 2 t/h, its SO2
  to an acid plant's converter (NO ACID PLANT otherwise); the six-in-line electric furnace on a 17a furnace transformer smelts the
  calcine at 1 MW into matte; the Peirce-Smith converter blows it to Bessemer matte (50 % Ni) in 2-hour blows, its off-gas to the acid
  plant too. A furnace transformer now feeds either furnace against it.
- **Nickel refinery:** the chlorine leach reactor (Bessemer matte by touching or in 1 t bags), the purification circuit (5,000 L of
  kerosene first; copper cast to copper ingots, cobalt counted) and the tankhouse: 18 chloride cells, 12.3 kA at 63 V DC on a rectifier,
  about 230 kg of cathode nickel an hour into 1 t bags; its anode chlorine goes back to the leach (no DC: NO CHLORINE).
- Nickel ore has a use. Field Manual: NICKEL SMELTER, PEIRCE-SMITH CONVERTER, NICKEL REFINERY. Decisions:
  `docs/questions/phase17b-nickel.md`.

### phosphate (Phase 18, built 2026-11-10 while Tim was away; not approved)
- **Fertilizer (18a):** a phosphate mill, a dihydrate phosphoric reactor with its tilting pan filter, an acid evaporator and a granulation
  plant: 20 t of P2O5 a day from phosphate rock and sulfuric acid, its phosphogypsum to a lined tailings cell, merchant acid, and TSP or
  DAP (on the ammonia plant's ammonia) in 1 t bags. A potash dissolver, vacuum crystallizer and dryer: 5 t/h of muriate of potash in
  bags. The bags carry `c:fertilizers` for another mod's crops. Spec: `docs/multiblocks/fertilizer.md`.
- **Uranium from phosphoric acid (18b):** an acid pretreatment and a DEPA-TOPO circuit take about 2.7 kg/h of uranium out of the filter
  acid into its strip; the treated acid goes on to the evaporator. The second cycle sends it on to the uranium calciner (see below). Spec:
  `docs/multiblocks/uranium-from-phosphate.md`.
- Existing worlds are unchanged. Decisions for review: `docs/questions/phase18-phosphate.md`.

### ferroalloys (Phase 17a, built 2026-11-10 while Tim was away; not approved)
- **Submerged arc furnace:** a 10 MVA furnace transformer on the distribution tier feeds an 8 MW furnace at PF 0.80, the grid's first big
  low power factor load. It smelts HC ferrochrome, HC ferromanganese or ferrosilicon 75 from ore, coke and flux by hopper, taps into 1 t
  bulk bags every 2 hours, burns green anodes as its electrode paste, and freezes after 4 hours without power.
- **Capacitor bank:** 3 Mvar on any 12.47 kV (11 kV) bus; on the furnace's bus it lifts the feeder from PF 0.80 to about 0.94.
- **Moly roaster and aluminothermic vessel:** flotation concentrate (from Tailings) to moly oxide, its SO2 to the acid plant; batches of
  oxide and aluminium fired to ferromolybdenum and ferrotungsten.
- Nothing changes in existing worlds: no solver or existing machine changed. Spec: `docs/multiblocks/ferroalloys.md`. Decisions for
  review: `docs/questions/phase17-ferroalloys.md`.

### Phase 16, uranium routes and plant operations (built 2026-11-10 while Tim was away; not approved)
- **ADU yellowcake (16a):** pipe liquid ammonia to the precipitation tank and set the new URANIUM CALCINER against it and the drum filler:
  U3O8 at 96 % in a new U3O8 Drum, 326 kg of uranium against the magnesia drum's 271. Conversion needs a third less hydrogen for it, no
  HF for magnesia and far less ash. Without ammonia the magnesia route is unchanged. Spec: `docs/multiblocks/adu-yellowcake.md`.
- **Conversion's by-products (16b1):** a CATHODE GAS SCRUBBER sends the fluorine cells' hydrogen to the reducer; the fluorinator's bed
  can be retired into Fluorinator Ash Drums whose uranium the mill's leach tank recovers (BED FULL stops a fluorinator only with
  the world rule `fluorinatorAshBed`); a KOH SCRUBBER cleans the hydrofluorinator's off-gas, charged with caustic
  potash from a chlor-alkali cell run on potash and regenerated with quicklime into Synthetic Fluorspar. Spec:
  `docs/multiblocks/conversion-extensions.md`.
- **Enrichment operations (16c1):** sneak-click the feed station to choose the product (3.0-4.95 %) and tails (0.20-0.30 %) assays; the
  30B, the fuel assembly and the reactor carry the assay (lower assay, shorter cycle). A CASCADE COOLING SKID cools the casings; a cascade
  that has had one reads CASING HOT without it. Spin-up and coast-down are opt-in (the world rule `cascadeSpinUp`, off even in new worlds). Spec:
  `docs/multiblocks/enrichment-operations.md`.
- **ISR operations (16d1):** a CO2 LIQUEFIER on a lime kiln fills a CO2 STORAGE TANK; set against a header house it doses the injection
  and raises the head grade up to 30 %. The header house's bleed can be piped to an injection pump and a disposal well. IX columns can run
  as a SATELLITE, filling a RESIN TRAILER that the central plant's columns elute. Spec: `docs/multiblocks/isr-operations.md`.
- Decisions for review: `docs/questions/phase16-uranium.md`.

### Reactor extensions (Phase 19a and 19b)

- **Reactor extensions 19a** (built 2026-11-10 while Tim was away; not approved; decisions for review: `docs/questions/phase19-reactor.md`):
  - **Containment:** containment concrete, an equipment hatch, a personnel airlock, hydrogen recombiners and igniters, and a
    containment monitor that reads the building CLOSED (and its volume) or OPEN. Closed, it takes the core's hydrogen, burns it with
    powered igniters, and blasts a compartment at 4 % without one; its pressure rises with the steam let in.
  - **The pressurizer relief tank:** the PORVs' discharge condenses in 30 m3 of water until its rupture disc bursts at 0.7 MPa.
  - **New world rules** (on in new worlds, off in existing ones; existing reactors are unchanged): `reactorLtop` (the P-T
    curve, LTOP, the vessel failing over twice the curve), `reactorHeatupLimit` (HEAT-UP RATE over 55 C/h), `reactorRealHeatup` (no 80x
    heat-up), `reactorDeltaTTrips` (the full OT and OP delta-T trips).
- **Reactor extensions 19b** (same; decisions 14-20):
  - **Dry casks:** a cask loading station against the spent fuel pool moves its coolest fuel into welded canisters and sends them to
    horizontal concrete storage modules on a pad, freeing the pool's racks.
  - **Fresh-fuel inspection:** a new-fuel inspection stand marks assemblies INSPECTED; the assembly fixture straightens a bent grid.
  - **Contamination:** a personnel monitor and a decontamination washer.
  - **New world rules:** `reactorContamination` (off even in new worlds) (coolant activity; contamination where primary water gets out, its dose,
    and its pick-up by players), `fuelHandlingDamage` (a 1 % chance of a bent grid on a move, a leaking rod if loaded unseen).

### The oilfield (Phase 15, built 2026-11-09 while Tim was away)
- **Salt domes trap oil (15a):** salt domes now stand on a seed grid in plains, swamps and beaches, each with one to three rich flank
  fields against the salt and sometimes a caprock pool that gushes then fades. A low hill marks them; the seismograph reads SALT DOME and
  its crest. Domes generated before this keep their salt and have no oil. Spec: `docs/salt-dome-oil.md`.
- **Drilling mud (15b1):** a barite mill and a bentonite dryer fill bulk bags; a mud hopper at the land rig mixes them (and rock salt)
  into the tanks, which now keep the mud's weight, gel and salt. Plain water is LOW GEL and drills at half rate; rock salt washes out
  unless the mud is salt-saturated. Barite and bentonite have a use at last. Spec: `docs/multiblocks/drilling-mud.md`.
- **Well control (15b2):** a BOP stack under the rotary table and its accumulator. Deep fields are geopressured: without a BOP the land
  rig stops short; with light mud it kicks, and must be shut in within 30 s, weighted to the kill weight and circulated; otherwise it
  blows out, drains the field and can catch fire. PLC points for the kick, the shut-in and the mud.
- Decisions for review: `docs/questions/phase15-oilfield.md`.

### Tim's answers: world rules, the oilfield's rules, real holds, casks, assays, 18b's second cycle (built 2026-11-10, branch `w-rules`)
- **World rules (answer 23):** every opt-in rule is saved with the world instead of in `config/wildcatter.properties`. A new world
  starts with them on, except `reactorContamination`, `cascadeSpinUp` and `realResidenceTimes`; a world saved before this version loads
  with all of them off. Operators list and set them with `/wildcatter rule <name> [true|false]`. The rules: `fluorinatorAshBed`,
  `cascadeSpinUp`, `reactorLtop`, `reactorHeatupLimit`, `reactorRealHeatup`, `reactorDeltaTTrips`, `reactorContamination`,
  `fuelHandlingDamage`, `saltDomeGrid192`, `mudGel`, `wellControl`, `realResidenceTimes`. `standard` and `wattsPerFe` stay in the config.
- **The oilfield's rules (answer 2):** with `saltDomeGrid192` off, salt domes are placed exactly as before Phase 15 and have no oil
  fields, so an existing world's fields do not move; with `mudGel` off, plain-water mud drills at full rate; with `wellControl` off, a
  land rig drills into deep fields and rock salt as before (no kick, NO BOP or washout).
- **Real residence times (answer 15):** with `realResidenceTimes` on (off by default), coke ovens coke each charge for 18 h, the Bayer
  digester holds its slurry an hour and the precipitators their liquor 36 h before the product moves on; the steady rate is unchanged.
- **Dry casks (answer 20):** a cask's limits count an assembly's cooling time 100x, as burnup is; fuel is eligible days, not months,
  after discharge. The heat it carries stays the real one.
- **A placed fuel assembly (answer 21):** stood up as a block and broken again, it keeps its assay and its inspection record.
- **Uranium from phosphate, the second cycle (answer 22):** the DEPA-TOPO circuit's ammonium carbonate strip, on liquid ammonia and the
  CO2 liquefier's liquid CO2, sends its uranium as AUC to the uranium calciner against it; the drum filler fills U3O8 drums.
- **Field Manual:** WORLD RULES; the ash bed, spin-up and reactor rules pages now name the world rules.
- Decisions for review: `docs/questions/world-rules.md`.

## v0.6.2 (released 2026-11-13)

### Fixes
- **No more see-through holes around small blocks:** thirteen blocks whose models are smaller than a whole block still told the game
  they filled it, so it skipped drawing the faces of the blocks beside them and the world showed through: the steam turbine, firebox,
  pumps, day tank, breakers and switches, fuses and cutouts, pole transformers, lamps and heaters, the three-phase heater, motor
  starters, the air compressor and dryer, and crane rail. They no longer hide their neighbours. Only how they draw changes; nothing in a
  world does. The NeoForge `registers` scene now checks every block's models against how it occludes.

## v0.6.1 (released 2026-11-12)

### Fixes
- **The NeoForge client starts again:** NeoForge 26.3.0.101 wants the client-side handler of a clientbound payload registered on the client
  (`RegisterClientPayloadHandlersEvent`). The PLC payload had only its two-way handler, so a NeoForge client refused to start with
  "Some clientbound payloads are missing client-side handlers: [wildcatter:plc]". Found by Farmings' first NeoForge client launch. The
  Fabric client and dedicated servers were not affected.

## v0.6.0 (released 2026-11-10)

### Fixes
- **The circuit manager no longer loads chunks:** working out which circuit parts touch read blocks next to a part even in unloaded
  chunks, loading them on the server thread every few ticks; a circuit at the edge of the loaded area kept its neighbours loaded and
  could slow the server or run it out of memory. It now stops at the loaded area's edge; solved numbers are unchanged.

### Gas and power quick wins (Phase 14b-14d), the PLC gap wave and the protection gap wave
- **The sales line (14b):** a gas plant's pipeline gas goes on an off-map transmission line at a receipt meter station and comes off
  anywhere in the dimension at a delivery station, less 2 % kept as compressor fuel. Five true-size parts: meter building (2 kW,
  residential), filter separator, ultrasonic meter run, regulator skid, pipeline tap. Off-spec gas refused (rich, wet, biogas); 8 hours on
  the RTU battery, then METER FAILED; a run ticket in m3, GJ and MMBtu; PLC points. Spec: `docs/multiblocks/sales-gas.md`.
- **The acid plant's steam (14c):** an acid superheater against the converter sends the waste heat boiler's steam to the existing 5 MW
  turbine, about 1.6 MW; the feed pump returns the condensate; the plant can carry its own blower; LOW STEAM TEMPERATURE trip. Spec:
  `docs/multiblocks/acid-plant-steam.md`.
- **Biogas (14d):** a new pipe product, `biogas, 60 % CH4`, for another mod to offer on Wildcatter's steel pipe through `FluidNode`. Gas
  sets burn it derated to 850 kW; fireboxes burn it; big burners and the sales line refuse it. Spec: `docs/biogas.md`.
- **Solver:** a generator or genset closing onto a live bus takes the bus's angle to the nearest 30 degrees, so machines on either side of
  a delta-wye transformer run in parallel without circulating power.
- Decisions for review: `docs/questions/phase14-gas-power.md`.
- **The PLC gap wave** (decisions for review: `docs/questions/plc-gaps.md`):
  - **Limits:**
    - A control cable is 50-pair: 98 signal cores, a discrete signal a core, a 4-20 mA loop or pulse a pair. A landing on a full cable is
      refused; lay a second cable beside it or use a remote drop.
    - The 24 V supply's 10 A is enforced. Over it, it hiccups (off for 1 s, then on), and its PLCs restart warm. Horns, lamps and
      solenoids draw from it.
    - A remote rack has one owner. A device output wired to two PLCs ORs their contacts; a 4-20 mA loop driven by two fails.
  - **Drawn:** the modules seated are drawn in the cabinet's and the drop's door, with the CPU's RUN lamp and the memory card.
  - **Ladder:** rung labels, jumps and RETURN. A ladder or FBD can be a FUNCTION. FBD wires go around blocks.
  - **Switchgear:** TRIP 50, TRIP 51, TRIP 87B and TRIP 50BF inputs.
  - **Fixed:**
    - a lamp switched off by its relay stayed lit;
    - a firebox held back by its firing rate read BURNING;
    - the rig in AUTO asked for a console click.
- **The protection gap wave** (decisions for review: `docs/questions/protection-gaps.md`):
  - Feeder relays (switchgear, breaker relay cabinet, 15 kV feeder breakers) have settable pickup, curve (MI, VI, EI), time dial and
    50, set from the relay with the Power Meter.
  - The breaker relay cabinet recloses (79): up to three shots, then lockout.
  - Switchgear racking takes 15 s a position and can be done remotely from a PLC; breaker failure (50BF) on the switchgear and the
    13.8 kV feeders; a bus differential (87B) on the 4.16 kV lineup, faulted with the grounding set on a section's bus.
  - 87T on the GSUs and the 10 MVA power transformer, 87G on the big generators, each with a lockout reset by hand; the generator bus
    relay panel transfer-trips a GSU's line-side breaker.
  - Grounding clamps carry an I²t rating and burn off on a fault that lasts; the set also goes on a big generator's terminals.
  - A shock trips a GFCI or RCD: the body is a 1,000 ohm path to earth.
  - ATS: factory timers (30 min retransfer, 5 min cooldown) or the short set; open, in-phase or closed transition.
  - Class J and E-rated fuses limit fault current and read out their let-through; only the fastest device clears a fault; breakers
    and fuses read the device upstream and how far they coordinate.
  - The load centre's and panelboard's main handle shows ON, OFF or TRIPPED.
  - Overhead spans and leads heat on their conductor's rating and burn down; 4.16 kV conductor spools; leads from a line insulator to
    a cutout or pole transformer; a panel with a ground rod is the service, its neutral bonded and earthed; an under-rated insulator's
    arc shatters it; a pole transformer or cutout comes down with its pole.
- **The plant and crane gap wave** (decisions for review: `docs/questions/plant-crane-gaps.md`):
  - **Cranes:** wind stops them (rain stops a crawler on a long boom, a storm stops all three); a crawler needs gravel, rock or concrete
    under its tracks and the ring crane rock, concrete or rail (SOFT GROUND); a lift whose jib or boom would strike a block or another
    tower crane's mast waits (BLOCKED). New block **Crane Rail**: the ring crane travels along a row of it to bring a site within reach.
  - **Plants:** the cracker's quench tower holds 2,000 L of pyrolysis gasoline and of fuel oil, then stops until they are piped away; the
    gas plant's stabilizer fires its reboiler on piped gas or its own LPG; gas engine sets and gas turbines burn coke oven gas and coker
    gas; each pot's auxiliaries take 3 kW at the industrial voltage on its front, and a pot can be cut out of a live line (sneak-right-click);
    a hopper on any cell of the steam plant's burner feeds it.
- **The misc gaps wave** (decisions for review: `docs/questions/misc-gaps.md`):
  - A formed steam plant draws its feedwater line from the feed pump to the boiler, and its main steam line runs flange to flange from
    boiler to superheater to turbine; a formed land rig draws its cable trays from the drive house to the mud pumps and the drawworks.
  - The 1 MW gas set's alternator is drawn at its real 1.6 m (the 500 kW set's stays 1 m); built sets redraw on their own.
  - A gas set on coke oven gas is held to 864 kW; the aeroderivative refuses coke oven gas (its Wobbe index is 40 % off pipeline
    gas's) and still takes coker gas.
  - The brass texture no longer shows a tile line; the conductor spool icons are new art.

### The ammonia plant and the waves before it
- **The ammonia plant (Phase 14):** a nitrogen generator, syngas compressor and ammonia converter on the steam reformer's hydrogen
  (15.2 kg/h of liquid ammonia), a nitric acid unit on a platinum-rhodium gauze (60 % acid), an ammonium nitrate neutraliser and an
  emulsion blender making bulk emulsion matrix (46 kg/h) for open-pit blasting. New pipe products: nitrogen, ammonia, nitric acid,
  AN solution, emulsion matrix. New items: gauze pack, emulsifier pail. The LPG bullet also stores ammonia.
  Spec: `docs/multiblocks/ammonia-plant.md`; decisions for review: `docs/questions/ammonia-plant.md`.

Earlier releases (v0.2.0 to v0.5.1) are described phase by phase in `PROGRESS.md`.
