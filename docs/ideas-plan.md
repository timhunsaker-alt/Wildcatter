# Plan for the remaining Ideas (Phase 24 onward)

> **DRAFT (2026-12-12), not approved.** It orders what is still unbuilt in ROADMAP.md's Ideas. ROADMAP.md stays the authority: a phase
> starts only when Tim picks it, and its spec (real counterpart, sourced values, DECISION lines) is written and approved first.
> Sizes and order are judgement, not measurement.
>
> **Numbers (2026-12-17):** Phase 25 is *real nozzles on the later plants* (ROADMAP.md, approved by Tim 2026-12-15). This plan had
> called the grid solve Phase 25; it is **Phase 31** here now. The others keep their numbers: a number is a name, not a place in the
> order.

Size: **S** (no or one new part), **M** (2-5 parts or one new mechanic), **L** (6-9), **XL** (more, or a new system).

## Order

| Phase | Theme | Size | Why here |
|---|---|---|---|
| 24 | What the films showed: ports, terminations, unit substations | M | **DONE** (2026-12-15) |
| 25 | Real nozzles on the later plants (not from the Ideas; see ROADMAP.md) | M | **CURRENT:** 25a done, 25b waits for approval |
| 31 | Grid solve: speed and floating-island fidelity | M | Large grids cost tick time; no new art |
| 26 | Gas and biogas follow-ons | M | Links Farmings' digester to the sales line |
| 27 | Ammonia plant: hazard and products | M-L | Prill and ANFO give Tailings' blasting a supply |
| 28 | Batteries follow-ons | M | Spent modules have no use today |
| 29 | Reactor safety and handling | L | End game: few players reach it |
| 30 | New raw materials | XL | Largest; unlocks the last reactor and fuel items |

### Phase 24: what the films showed (DONE 2026-12-15)
Spec: [phase24-ports-terminations-substations.md](phase24-ports-terminations-substations.md). Left over: the plug for instrument air
tubing and the unplug for network cable (ROADMAP.md, Ideas).
- **24a** real nozzles for the machines that still join a pipe on every face, and terminal faces for the air compressor, 24 V control
  supply and motor-operated valve (docs/ports.md, "Not changed yet"); a plug for instrument air tubing and an unplug for network cable.
- **24b** high-voltage cable termination (pothead) at the riser pole, and a riser guard.
- **24c** delta-wye unit substation, zig-zag grounding transformer, three-lamp ground detector (NEC 250.21(B)). A delta unit would
  unground backfed 4.16 kV buses in existing builds, so it is a new part, not a change to the wye-wye one.

### Phase 31: grid solve (was Phase 25 here)
- **31a** profile a real grid first (docs/grid-performance.md): the solver already uses the reverse Cuthill-McKee ordering this plan had
  proposed, so the cost is in what band it leaves or in building the circuit.
- **31b** earth reference from stray capacitance per metre of conductor. Needs sourced cable and bus duct data before any code.

### Phase 26: gas and biogas
Small (100-250 kW) farm biogas set; biomethane upgrading onto the sales line; line pack and pressure; a delivery station fed from the
set it supplies; condenser fans staged at part load.

### Phase 27: ammonia plant
- **27a** prill and ANFO; an IBC for matrix.
- **27b** the ammonia leak hazard; AN solution setting in a cold pipe; tail-gas N2O abatement.

### Phase 28: batteries
Spent module recycling; a CT part for peak shaving a named feeder; explosion and lightning setting a container off; then NMC and sodium-ion cells (lowest value).

### Phase 29: reactor safety and handling
- **29a** containment spray and fan coolers; the relief tank's cover gas and drain tank.
- **29b** RCCA swaps at the refuelling machine, with pool records; the transfer cask's crawler transporter; the washer as a skid.
- **29c** contamination spreading with water; nuclide-by-nuclide coolant activity.

### Phase 30: new raw materials
One plant per wave, only when wanted: zinc refinery (then Ag-In-Cd rods); rare-earth plant on monazite (then gadolinia absorbers);
niobium ore (Alloy 718); PGM refinery (gauze packs and recovery); titanium metal; a larger ammonia train.

## Small leftovers (fit into any phase)
Monitor wells completed by the rig; fronts left by unrestored wellfields; a converter speed reference; partly filled cylinders for
blending; water for the HCl absorber; chromate kiln sodium sulfate in bags.

## Waiting
**Mekanism check:** Mekanism's newest release is for 1.21.1 (checked 2026-12-12). Check again at the start of each phase.

## Not in this plan
The "Planned" lists under PROGRESS.md's Known gaps (PLC process models and drawing items, crane erection, spent pot lining, ignition
sources, copper refining and the like) are not Ideas. They can be planned the same way.

## Stale entries in ROADMAP "Ideas"
Struck there on 2026-12-17, with where each was built.

---

# Earlier plan (Phases 14-20, all built or decided)

## Plan for the unscheduled Ideas (Phase 14 onward)

> **Built, and accepted by Tim** (2026-11-13 and 2026-11-19; ROADMAP.md, Phases 14b-20), except 14e, the Mekanism check, which waits
> for Mekanism. Kept as the record. Every choice is in `docs/questions/specs-wildcatter.md`.

Every item in ROADMAP.md's "Ideas (not scheduled)" now has a spec, except the ammonia plant (approved 2026-11-09 and being built for
Tailings' wave P3). This file orders them by **value to the game against size**, groups them into proposed phases and waves, and lists
what each needs first.

## How they were ranked
- **Value** (1-5): how much it serves VISION's pillar 1 (fuel, generation, grid), gives an unused thing a use, or closes a known gap in
  PROGRESS.md; and how much new play it makes (decisions, consequences) rather than one more line of parts.
- **Size:** S (no or one new part, a few days), M (2-5 parts or one new mechanic), L (6-9 parts), XL (more, or a new system across the mod).
- **Order:** high value per size first, then dependencies.

## The specs
| # | Spec | Idea it covers | New parts | Size | Value | Proposed wave |
|---|---|---|---|---|---|---|
| 1 | [multiblocks/sales-gas.md](multiblocks/sales-gas.md) | sales gas pipeline and meter station | 5 | S-M | 5: residue gas gets a buyer; gas moves between sites; closes a known gap | **14b** (built) |
| 2 | [multiblocks/acid-plant-steam.md](multiblocks/acid-plant-steam.md) | acid plant waste-heat steam to a turbine | 1 | S | 4: the acid plant exports about 1.3 MW and can island itself | **14c** (built) |
| 3 | [biogas.md](biogas.md) | biogas as an engine fuel | 0 | S | 3: Farmings' digester joins the grid | **14d** (built) |
| 4 | [mekanism-check.md](mekanism-check.md) | check plugs against real Mekanism | 0 | S | 4 when possible: the "power base" claim; **blocked** (Mekanism for 26.3 not released, checked 2026-11-09) | **14e** (when released) |
| 5 | [salt-dome-oil.md](salt-dome-oil.md) | salt domes trap oil on their flanks | worldgen | M | 4: richer early oil, a reason to survey domes | **15a** (built) |
| 6 | [multiblocks/drilling-mud.md](multiblocks/drilling-mud.md) | drilling mud from barite and bentonite | 5 | M (15b1), M (15b2) | 4: two dead ores get a use; kicks, the BOP and blowouts; closes a known gap | **15b1, 15b2** (built) |
| 7 | [multiblocks/adu-yellowcake.md](multiblocks/adu-yellowcake.md) | the purer yellowcake route | 1 | S | 3: cleaner conversion, uses the ammonia plant | **16a** |
| 8 | [multiblocks/conversion-extensions.md](multiblocks/conversion-extensions.md) | conversion: cathode H2, ash bed, KOH, full size | 3 (+6) | M (16b1), L (16b2) | 3 | **16b1, 16b2** |
| 9 | [multiblocks/enrichment-operations.md](multiblocks/enrichment-operations.md) | enrichment: spin-up, crashes, cooling, sampling, heels, assay | 2 | M | 3: product assay is a real choice; crashes are a consequence | **16c1, 16c2** |
| 10 | [multiblocks/isr-operations.md](multiblocks/isr-operations.md) | ISR: CO2, monitor wells, restoration, disposal, satellites | 5 | M-L | 3 | **16d1, 16d2** |
| 11 | [multiblocks/ferroalloys.md](multiblocks/ferroalloys.md) | ferroalloys (Cr, Mn, Mo, W) | 5 | L | 4: a 10 MVA low-PF grid load, capacitor banks, uses for coke and four ores | **17a** |
| 12 | [multiblocks/nickel-smelter.md](multiblocks/nickel-smelter.md) | a nickel smelter (and real stainless and nickel alloy) | 9 | L-XL | 3: nickel ore, real fuel hardware | **17b1, 17b2** |
| 13 | [multiblocks/zirconium-extensions.md](multiblocks/zirconium-extensions.md) | zirconium: SiCl4, caustic, hafnium, Pidgeon Mg, chromium, scrap, batches | 3 | M | 2 | **17c1, 17c2** |
| 14 | [multiblocks/fertilizer.md](multiblocks/fertilizer.md) | fertilizer from phosphate and potash | 8 | L | 3: two dead ores; Farmings' fertilizer | **18a** (built, branch `phase18`) |
| 15 | [multiblocks/uranium-from-phosphate.md](multiblocks/uranium-from-phosphate.md) | uranium from phosphoric acid | 2 | M | 2: a slow by-product uranium source | **18b** (first cycle built, branch `phase18`; second cycle waits on 16a) |
| 16 | [multiblocks/reactor-extensions.md](multiblocks/reactor-extensions.md) | reactor: containment, LTOP, 55 C/h, OT/OPΔT, relief tank, casks, contamination, fresh fuel, rods, sodium sulfate | 11 | L (19a), L (19b), M (19d) | 4: end-game consequences; closes 8d's and 8e's known gaps | **19a, 19b, 19d** |
| 17 | [multiblocks/fuel-fabrication-extensions.md](multiblocks/fuel-fabrication-extensions.md) | fuel: HF back, lubricant, real hardware, inspection, IFBA, scrap | 6 | M-L | 2 | **19c1, 19c2** |
| 18 | [multiblocks/chlor-alkali-plant.md](multiblocks/chlor-alkali-plant.md) | chlor-alkali from rock salt (full size) | 8 | L | 2: a 7f cell already does it small | **20a** |
| 19 | [multiblocks/titanium-pigment.md](multiblocks/titanium-pigment.md) | titanium pigment from ilmenite and rutile | 5 | M-L | 2 | **20b** |
| 20 | [multiblocks/lithium.md](multiblocks/lithium.md) | lithium from spodumene | 4 | M | 2 now; 4 if grid batteries follow | **20c** |

## Proposed phases
### Phase 14: gas and power quick wins
Small, high value, few dependencies. Phase 14 is already the ammonia plant (**14a**, built), so these are renumbered: **14b** sales line; **14c** acid plant turbine; **14d** biogas (built with 14b); **14e**
the Mekanism check, whenever Mekanism for 26.3 ships (it can drop into any phase).

### Phase 15: the oilfield
**15a** salt domes; **15b1** the mud plant and weighted mud; **15b2** kicks, the BOP and blowouts. Back to pillar 1's first era with
things a player meets early.

### Phase 16: uranium routes and plant operations
**16a** ADU (once Tailings' P3 has built the ammonia plant); **16b1** conversion's cathode hydrogen, ash bed and KOH; **16c1** product
assay, spin-up and cooling; **16d1** ISR CO2, bleed and satellites. Then **16b2** (full-size conversion), **16c2** (crashes, sampling,
heels), **16d2** (monitor rings, restoration), which can wait.
*Built 2026-11-10 (branch `phase16`): 16a, 16b1, 16c1, 16d1; see ROADMAP and `docs/questions/phase16-uranium.md`. 16b2, 16c2, 16d2 stay
plans.*

### Phase 17: metals
**17a** ferroalloys (the furnace transformer, the SAF, the capacitor bank, the moly roaster, the aluminothermic vessel); **17b1** the
nickel smelter and refinery; **17b2** the alloy melt shop; **17c1** zirconium batches, scrap and hafnium; **17c2** Pidgeon magnesium,
chromium and fumed silica.

### Phase 18: phosphate
**18a** fertilizer (phosphoric acid, TSP and DAP, potash); **18b** uranium from phosphoric acid.

### Phase 19: reactor and fuel
**19a** containment, PARs and igniters, LTOP, the heat-up limit, the relief tank, OTΔT and OPΔT; **19b** dry casks, contamination,
fresh-fuel inspection; **19c1** fuel inspection, scrap and lubricant; **19c2** HF recovery, IFBA and real hardware; **19d** hafnium rods,
helium in B4C, sodium sulfate bags.

*Alternative order (questions file, item 97):* 19a and 19b are high value and depend on nothing in 16-18; they could move up to follow
Phase 15 if Tim wants end-game depth before the metals.

### Phase 20: chemicals
**20a** the chlor-alkali plant; **20b** titanium pigment; **20c** lithium.

## Dependencies
```
ammonia plant (approved, Tailings P3) --> 16a ADU --> 18b uranium from phosphate
                                     \--> 18a DAP (TSP needs none)            ^
18a fertilizer (phosphoric acid) ---------------------------------------------+
17a furnace transformer, SAF, aluminothermic vessel --> 17b1 nickel smelter --> 17b2 melt shop --> 19c2 real hardware
                     |                          \--> 17c2 Pidgeon (FeSi), chromium metal
                     \--> 20b Ti slag
17c1 hafnium --> 19d hafnium rods
19c1 inspection (leaking rods) --> 19b contamination (coolant activity)       (either order works; 19b reads leaks if present)
14b sales line <-- biogas refused there (14d)                                 (independent)
15a salt domes --> 15b1 salt washout; 20a brine wells
16d1 CO2 liquefier --> 18b ammonium carbonate; 20a brine carbonate
20a chlor-alkali (chlorine, caustic, rectifier_mv) --> 20b titanium, 20c lithium, 16b1 first KOH (or the small 7f cell), 16b2 rectifier_mv
Tailings concentrate (assayed slurry) --> 17a molybdenum and tungsten; optional for 17b1 nickel
```

## What each phase adds to the electrical grid
| Wave | New loads or sources | Voltage tier (from the world's standard) |
|---|---|---|
| 14b | 2 kW a meter station | residential |
| 14c | **+1.6 MW** generation | generator terminals, through the 13.8/4.16 kV unit auxiliary transformer |
| 14d | gas sets derated to 850 kW | industrial LV |
| 15b | mills 150 kW and 75 kW, mixing hopper 37 kW, accumulator 15 kW | industrial LV |
| 17a | **SAF 8 MW at PF 0.80**; a **3 Mvar** capacitor bank | distribution |
| 17b | furnace 1 MW; converter blower 250 kW; **0.78 MW DC** tankhouse; induction furnace 1.5 MW | distribution, industrial MV, DC |
| 18a | about 1 MW of mills, filter vacuum pump and agitators | industrial MV and LV |
| 19a | igniters | residential (vital service) |
| 20a | **2.4 MW DC** cell room on `rectifier_mv` | distribution, DC |

## New Ideas these specs raised (for ROADMAP, if Tim agrees)
A grid battery storage system; a zinc refinery (indium and cadmium, so Ag-In-Cd rods); a rare-earth plant on monazite (gadolinia); a
niobium ore (Alloy 718); a larger ammonia train; a small biogas set; titanium metal; containment spray; gas storage in salt caverns.
(questions file, item 100.)

## Testing
Per the house rule, each wave runs only its own scenes plus screenshots; the full client suite runs at the end of each phase.
