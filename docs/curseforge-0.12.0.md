<!-- For the CurseForge file pages of 0.12.0: paste everything below this line as Markdown, for all four files. It is CHANGELOG.md's 0.12.0 section;
if that changes, change this too. -->

## Wildcatter 0.12.0: Minecraft 26.4, real ports everywhere, thin wires and lights

Farmings 0.3.2 and Tailings 0.3.2 run with it on Minecraft 26.3. Their versions for Minecraft 26.4 come later.

### In a world from 0.11.2
- **Some pipes and cables need moving.** Most machines now take pipes and cables only at their real nozzles and terminal boxes, and a run on
  any other face stops connecting. Right-click a machine with an empty hand or a Power Meter: most of them name their ports. The lists are
  below, under "Real ports on the remaining machines" and "Real nozzles on the later plants".
- **Decant tower:** towers already placed face north. Tails come in only at the spigot on the front, and the water leaves only out of the
  bottom, on a water pipe down through the liner. If your slurry line comes in from the top or another side, lead it to the spigot, or
  break the tower and place it again facing the line. A tower placed again starts its count at 0 t, whatever the cell already holds, so
  for a cell in use, lead the line round instead.
- **Air compressor and 24 V supply:** ones already placed face north. The compressor's cable goes to the box on its right, the supply's to the
  terminals on its back.
- **MV switchgear feeders** already placed get the new 51N ground element, set to 40 A and 0.5 s.
- **Hot and neutral wires craft with other dyes:** black for every hot, white for every neutral.
- **Wires already placed change colour, not conductor.** In a North American world a hot that was red is now black and a neutral that was
  black is now white, so don't take a black wire for the neutral. In an IEC world the hot is brown and the neutral blue.

### Minecraft 26.4
- **Builds for Minecraft 26.4 and 26.4.1**, on Fabric and NeoForge (NeoForge for 26.4 is still in beta). The mod plays the same as on 26.3.
  Use the jar made for your Minecraft version.

### Thin wires and real conductor colours
- **Thin wires for 120 V and 240 V circuits.** Low-voltage cable, single-phase cable and branch cable carrying one hot are drawn as
  three small wires side by side (the hot, the neutral and the ground); on a North American world a 240 V circuit shows its two hots
  with the neutral between them and the ground. Each wire is 1 to 2.5 pixels by its size, and where three runs meet there is a small
  junction box. A run takes its look from which hots are live; switched off it keeps the look it had. Three-phase runs and the 480 V
  cables stay one round cable. Nothing electrical changed.
- **Single wires of every voltage are thinner too:** 1 to 2.5 pixels by size, where they were 2 to 5.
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

### Finished icons for two tools
- **The pipe wrench and the terminal screwdriver have finished icons:** a red cast-iron wrench with a steel hook jaw, and a stout
  red-and-yellow insulated screwdriver.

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

### Relays wait their full time
- **Overcurrent relays no longer trip early.** A relay counted the moment before a fault as if the fault had already been
  there, longest on a busy server, so a breaker could open sooner than its setting. These elements now count only from when the fault
  appears:
  - MV switchgear: the 51 time-overcurrent curve and the 50BF breaker-failure timer (0.15 s).
  - Generator bus relay panel (13.8 kV): the generators' 51V, the feeders' 51 and the 50BF.
  - Substation transformer: its 51, and the 51 of its feeder relay.
  - Breaker relay cabinet: the 51.
  - Generators: the stator overcurrent trip.
- The breaker relay cabinet's 50 opens its breaker its 5 cycles (0.1 s) after the fault appears, instead of in the same instant, and its
  under-frequency trip (81U) leaves a fault the 50 has picked up to the 50.

### Land rig: easier on its generator
- **A land rig short of power no longer trips its generator when it starts to drill or finishes a connection.** Its load used to jump in an
  instant; now the rig carries on at the power it had and climbs from there, to full power in up to 10 seconds where there is enough.
  With plenty of power that adds about 5 seconds to a hole's first 27 m stand and 2 seconds to each later one. The Field Manual's LAND
  RIG page tells of the climb.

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
- Field Manual: CABLE TERMINATIONS. Quests: "Cable up the pole" (distribution, after "Poles and lines" and "Cables") and "HV cable terminations" (refining, after DIST and HV).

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
  Power Meter): most of them name their ports. Move the run there, or look at the list below.
- **Pipes** now join only at: the firebox's back; the burner's front (bottom west cell); the condenser's two ends; each wellhead's
  front; the mud tanks' water suction (west side, near the south end) and, one cell over, their
  oil-mud diesel fill nozzle; the gas genset engine's gas train (the front of its block at the radiator end); the genset fuel tank's
  fill nozzle (the front, under the cap); the sides of the day tank and tower basin; the inlet and outlet faces
  of the gas plant, refinery, petrochemical, turbine and sales gas parts (a cracking furnace still takes its water on any face); the LPG bullet's bottom-ring sides.
- **Cables:** the air compressor (box on its right) and the 24 V supply (terminals on its back) now have a facing; ones already placed
  face north. A motor-operated valve takes its cable on its actuator: top of a level run, a free side of a riser.
- **Decant tower:** a new model with a facing (spigot on its front; towers already placed face north). Tails come in only at the spigot,
  on steel or slurry pipe; the decant water leaves only out of its bottom, on a water pipe down through the liner (the liner may be
  cut for it under the tower), and no longer goes straight into a machine touching the tower.
- **Fixed:** in a turned blueprint, the water pump, small steam turbine, firebox, and oil and disposal wellheads turn with it, so their
  ports meet the pipes and cables.
- **Fixed:** the sales-gas regulator skid draws its arm; instrument air tubing draws to air-actuated valves.
- **Cap and unplug:** the pipe wrench caps a side of instrument air tubing; the terminal screwdriver unplugs a network cable's port.
- The oil and gas wellhead, mud tank (water suction and diesel fill), genset gas engine, genset fuel tank, burner, compressor, 24 V supply and valve models show where their ports are.
