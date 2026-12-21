<!-- For the CurseForge file page of 0.11.2: paste everything below this line as Markdown, for both files. The last version there is 0.10.2,
so this joins CHANGELOG.md's 0.11.2, 0.11.1 and 0.11.0 sections for players who never had 0.11.0. If one of them changes, change this too. -->

## Wildcatter 0.11.2: real ports, the pipe wrench, working keys and a server crash fixed

This version also has everything from 0.11.0 and 0.11.1, which were not on CurseForge. Farmings 0.3.2 and Tailings 0.3.2 go with it.

### In a world from 0.10.2
- **Some pipes and cables need moving.** Several machines now take pipes only at their real nozzles and cables only at their terminal box,
  and a run on any other face stops connecting. The machines and their ports are listed below, under "Real ports only". Right-click a water
  pump, a process water pump, a small steam turbine or a boiler, and its readout names its ports too.
- **Injection pump:** a pipe on its other column stops connecting. Move it one block over, to where the nozzle is drawn now.
- **Small steam turbine and water pump:** hot and neutral now share the terminal box, so separate wires on two faces no longer work. Run
  single-phase cable to the box and split it into wires further on.
- **Substation:** the 12.47 kV feeder breaker now has its own overcurrent relay. It is set at the breaker's rating, which is 200 A (about
  4.3 MVA) unless you changed it, so a heavier feeder now trips. Sneak and right-click the feeder breaker with an empty hand to raise the
  rating (400, 600 or 1,200 A), but not above what the feeder's cable or line carries. If it has tripped, then right-click the relay panel
  to reset it.
- **Dry-type transformer:** a placed one becomes delta-wye when the world loads.
  - If a genset was synchronised at 0 degrees onto a bus that a dry-type feeds, open and reclose its breaker so it synchronises again.
  - If a steam set feeds your 480 V bus through a dry-type, read "Fed backwards" and "30 degrees" under Transformers below. What changes for
    277 V loads and for running beside a genset is there.
- **Crossarm pins:** two pins on the same pole and crossarm, the pole-top pin included, no longer join by touching. If your line passed from
  one to the other, tie them with a span or a lead.

### A server crash fixed
- **A busy server no longer crashes when a substation, a switchgear lineup or a bus relay panel changes while its power is being worked
  out.** A relay could ask for the current of a breaker or of grounded cables that were no longer part of the circuit being solved. It
  now reads 0 A from them until the next solve.

### Big machines and wires stay drawn on NeoForge
- **On NeoForge, cooling towers, overhead lines, guy wires, cranes and other large moving parts no longer vanish** when the one block that
  runs them is off the screen. Fabric never had this fault.

### Keys
Minecraft 26.3 numbers its keys differently, and three screens still used the old numbers. Keys did nothing there, or the wrong key worked.
- **PLC editor:** Enter, Tab, Backspace, Delete, the arrows, Home, End, Page Up and Page Down now work, and so do undo, redo, copy, cut,
  paste and select all, with Ctrl or Cmd. Esc closes the editor while you are typing code, where it did nothing before. In the ladder and
  block diagrams, Delete and Backspace remove a part and the arrows scroll.
- **You can now type code in the PLC editor.** On Minecraft 26.3, typed letters and numbers did not reach it.
- **Quest book:** the left and right arrows turn the page.
- **Choke panel:** O opens the choke and C closes it. The right arrow and F10 no longer move it by mistake.

### New tools and real ports
- **Pipe wrench and terminal screwdriver:** right-click the side of a pipe with the pipe wrench to put a blind on it (or take it
  off); right-click the side of a wire or cable with the terminal screwdriver to lift its lead off the terminal (or land it). Nothing
  passes a blind or a lifted lead, so a run laid past several machines can leave one out. The screwdriver will not touch a live lead.
  The Power Meter says `blind: east` or `not landed: north`. Field Manual: PIPE WRENCH AND SCREWDRIVER.
- **Real ports only:** these machines take a pipe only at a real nozzle and a cable only at the terminal box, and what is drawn is what
  flows. Field Manual: PORTS.
  - **Water pump and process water pump:** discharge on top, terminal box on its right.
  - **Small steam turbine:** exhaust and drain on its left, terminal box on its right (a conduit is drawn to the box).
  - **Boiler:** feedwater on the left of its bottom block.
  - **The lease's parts:** their own nozzles, as before for flow; now the drawn pipes agree.
  - **Injection pump:** suction at the back end and discharge on top by the thrust chamber, both at the centre of its main column's block.
    They were drawn on the seam between its two columns, half a block off from any pipe.

### Cable short circuits
- **A short no longer burns a big cable in a fraction of a second.**
  - **What changed:** a dead short used to heat cable on the same 120 s rule as an overload, so 500 kcmil MV cable burned in about
    0.65 s at 5.6 kA. Now a current more than 6 x the conductor's ampacity (a motor's locked-rotor multiple, more than any load draws)
    is a fault, and the conductor burns on its short-circuit withstand. That is the adiabatic I²t of IEEE Std 242 / ICEA P-32-382.
  - **The limits:** building wire and cable, as THWN copper, 75 to 150 C; MV cable, as XLP/EPR copper, 90 to 250 C; bare ACSR wire, to
    645 C. So 500 kcmil MV cable carries 5.6 kA for about 41 s, and 12 AWG carries 1,000 A for about 0.1 s.
  - **Overloads are unchanged:** up to 6 x, the 120 s rule still applies.
  - **What keeps the old rule:** busway, bus duct, wool and bare copper wire, covered ACSR, spans and the DC bus bars.
  - Readouts show "SHORT-CIRCUIT HEATING n% of its I²t withstand" during a fault.
- **A grounded cable reads its real current:** where protective grounds are on a cable, the three clamp currents meet on the ground
  conductor and cancel, but the readout added them up. So it read, and heated on, 1.5 x the phase current. It now reads the phase current.

### Substation feeder relay
- **The yard's feeder breaker now has its own relay:** a fault on a substation's 12.47 kV feeder used to wait for the transformer's
  relay. That relay's 51 is set at 150 % of the transformer's full load, so a feeder fault of a few thousand amps took about 2 s, and a
  500 kcmil feeder cable burned first. The relay panel now also holds a feeder relay (50/51) on the feeder breaker, the same relay as
  on a generator bus's feeders:
  - Its 51 picks up at the breaker's rating (IEEE moderately inverse, time dial 1), and its 50 at 8 x that.
  - It opens the feeder breaker alone, and the panel's reset closes it again.
  - The Power Meter sets it on the feeder breaker's upper blocks.
  - The transformer's 50/51 is now the backup: it still opens both breakers and locks out.
  - A faster fuse or breaker further out still clears its own fault alone.
- **The transformer relay reads the 138 kV line current:** it now reads the current through the 138 kV breaker's poles, where its CTs
  are. On a phase-to-phase fault on the 12.47 kV side it used to read 13 % low.
- **Readouts:** the transformer's readout adds "feeder relay: 51 pickup 200 A (MI, TD 1), 50 at 1,600 A (now 0 A)", or "FEEDER TRIPPED
  (...)" after a trip. The feeder breaker's readout shows its rating and its relay settings.

### Transformers
- **Every transformer value says what it is:** each three-phase side reads line to line, and a wye side adds line to neutral in
  brackets: `12,431 V L-L (7,177 V L-N) on the 12.47 kV side`; a delta side reads `4,147 V L-L on the 4.16 kV side`. Pole
  transformers read L-N. The A, B and C listing stays, each value labelled. The heading names each side's winding (`4.16 kV delta /
  12.47 kV wye`).
- **A delta-wye unit is named by its use:** "generator step-up" only when a running generator is wired straight to its low side;
  "step-up" when power flows from its low side to its high side otherwise; "step-down" when it flows from the high side (or, with no
  power through it, by where the running generators are). The power transformers and the dry-type say their use the same way.
- **The dry-type transformer is delta-wye:** its 480 V side is a delta and its 208Y/120 V side a grounded wye that makes its own
  neutral, as in a real general-purpose dry-type (NEMA ST 20; a separately derived system, NEC 250.30). Its 120 V loads now work behind
  an ungrounded delta, where they drew nothing before. Its readout says "Delta-wye transformer (high side +30 degrees)" and labels its
  high side line to line. It also means:
  - **Fed backwards** (a steam set on its 208Y/120 V side), its 480 V side is an ungrounded delta. Three-phase loads (the rig, the
    pumpjack, the three-phase heater) are unaffected; a 277 V load there has no neutral, and a ground fault there draws nothing.
  - **30 degrees:** its 480 V side is 30 degrees ahead of its low side. A steam set through a dry-type paralleled with a wye-fed
    480 V bus (a genset's) now circulates current and overloads the dry-type: never parallel a delta-wye with a wye-wye.
- **The phase-shift readout** of every delta-wye unit is right behind an ungrounded bus too (it read +26 instead of +30 degrees).

### The grid
- **Bigger grids are simulated:** the circuit size limit is 12,000 nodes (was 4,000). A group over the limit is still skipped with a
  warning.
- **Ungrounded buses read their true voltage to earth:** a bus with no ground of its own, such as the bus duct on a GSU's
  ungrounded delta, could read megavolts to earth because of a rounding error. It now reads its line-to-neutral voltage (about 7,967 V
  on a 13.8 kV delta). A ground on one phase of an ungrounded delta puts that phase at earth and the other two at line-to-line, and
  nothing trips. The DC ground detector holds its poles at ±V/2 on any bus. Shock, arc and readouts all use the corrected voltage.
- **A three-phase line on a crossarm no longer shorts:** bare spans on the two pins of a distribution crossarm and the pin on its pole
  top counted as touching, so every three-phase pole line was a dead short between phases. The pins of one pole and arm now never touch
  (nor are two of the same phase joined: tie them with a span or a lead). Bare pins on different poles or arms that touch still short.
- **Generators ride through over-frequency at IEEE 1547's default settings:** an island trips its generators at or above 61.2 Hz for
  5 minutes, or at or above 62.0 Hz for 2 s (51.0 and 51.67 Hz on a 50 Hz world; 2 s rather than 1547's default 0.16 s, within its
  allowed range). It was 61.5 Hz for 1 s, so the overshoot when a big load dropped off tripped every set on the island. Under-frequency
  is unchanged.
- **A ground rod against any block of a big part grounds it:** the rig and the pumpjack read UNGROUNDED, and could shock, with a rod
  against their skid or terminal box.
- **The cell rectifiers hold their setpoint and draw what they deliver:** a cell room closing onto a rectifier at its open-circuit
  voltage took several times its setpoint for a moment, pulled the 12.47 kV line down, and the rectifier dropped out ("NO AC:
  UNDERVOLTAGE").
  - The 4.16 kV and 12.47 kV rectifiers now limit their current: it never passes 1.25 x the setpoint, whatever the order of closing the
    run and setting the dial. A soft start ramps it up to the setpoint over 10 s each time the run closes or the dial is raised.
  - Their AC side takes the DC watts / 0.97 at power factor 0.95, at once. Before, it lagged behind, and read "POWER LIMITED" at half
    the DC watts while climbing. The rectiformer takes the same AC side.

### High-voltage shocks arc
- From 4.16 kV up, a shock that lands jumps the air gap as an arc: a jagged channel of light from the conductor's nearest point to the
  body, and the arc flash at the body, with a bang, glare and sparks (smaller at 4.16 kV and 12.47 kV than at 138 kV).
- From 12.47 kV up the arc sets the victim alight for 3 s (NFPA 70E: an arc flash ignites clothing), unless they are wet; water still
  doubles the damage.
- The arc blast is heard: from 12.47 kV up a sharp crack and a thunder-like boom, carrying 64 to 96 blocks at 138 kV; at 4.16 kV one
  short bang.
- Damage, reach and the chance a touch bites are unchanged; 120 V, 480 V and DC shocks keep their sparks.

### Wire, cable and pipe
- **Wires, cables and pipes look connected:** where a wire meets a machine it lands on a terminal block in a brass lug; a cable goes
  through a cable gland; at a receptacle, lamp or heater the run is carried into the gear's box. A machine drawn smaller than its block
  is reached at its surface. A pipe meets a machine's nozzle with a bolted flange pair, and has a welded fitting only where it turns,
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
  receptacles are drawn larger so they read beside their wire.

### Oil and gas
- **A pumpjack clicked on its wellhead is set over it:** the wellhead took the click for its own readout, and nothing was placed unless
  you sneaked. With a pumpjack in hand the pumpjack now snaps over the well, facing the way you face.
- **A receipt meter station takes only the plant's surplus gas:** the turbines, sets and burners on its run are served first, as on a
  real plant's fuel-gas take-off. Before, it pulled up to its 5 m3/s rating first come, first served, and a gas turbine on the same run
  flamed out.
- **Remote choke panel:** its screen fits its window at small GUI sizes, where the status column ran over the buttons and the kill sheet.
  No action-bar message shows faintly behind it any more.
- **The shut-in line fits the action bar:** it reads "SHUT IN: SIDPP 13 psi, SICP 18 psi, kill weight 13.8 ppg", and the whole sheet
  goes to chat.
- **The Oil mud quest ticks on a short oil-mud section:** a section of a few seconds could miss it.
- **The bentonite dryer makes the oil-mud package** when it has quicklime and ammonia. Before, it always chose plain bentonite, so the
  package could never be made.
- **The Field Manual's drilling page** no longer sends the rig through a 60 A breaker, which trips on its start. It now says to start the
  rig from a motor starter against its terminal box, its overload set to the rig's current.

### Steam
- **An open circuit is not a load:** a starter turbine with only a hot wire to a lamp (no neutral back) drew a unit of steam a tick and
  could tick Raise steam with no loop. Below one watt it now idles.
- **The steam plant may be started on a small steam set through a dry-type,** as well as on a genset. The quest text and the Field Manual
  say so.

### Readouts and the Power Meter
- **Long readouts wrap and stay up:** a readout wider than the screen ran off both edges and faded after three seconds. It is now drawn on
  several centred lines over a dark band and held 2 s plus 40 ms a character (at most 12 s).
- **The Power Meter's sneak-click settings now reach their block:** the pickup and frame of switchgear, and the settings of a relay
  cabinet, an MCC bucket, a soft starter and a transfer switch, could not be stepped.
- **The Power Meter reads a big machine from any of its blocks:** on the drilling rig's or the pumpjack's terminal box it took the click
  and showed nothing.
- **"1 block", not "1 blocks",** in the seismograph's and the conductor spool's messages.

### Recipes
- **The stock tank can be made by hand:** it shared its grid with the dry storage canister, which the table gave instead. It is now eight
  steel round a ladder.
- **Every crafting grid gives one thing:** 29 more groups of recipes shared a grid, so the table made only one of each. Each now has its
  own:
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
