# Phase 24: what the films showed

> **BUILT** (24a 2026-12-13, 24c 2026-12-14, 24b 2026-12-15; written 2026-12-12). All ten DECISIONs are decided (Tim, 2026-12-12): each takes its
> recommended option, (a). Values marked *(to confirm)* have no
> source yet and must get one before the code for that wave.

Raised by viewers and by filming (ROADMAP, Ideas). Three waves, each releasable alone.

## 24a: real ports on the remaining machines

The rule is docs/ports.md's: a pipe joins only at a nozzle, a cable only at a terminal box, and what is drawn is what flows.
Faces are written for the machine facing north (west is left, east is right).

### Pipes
- **Machines that already flow only on their own face lists** (gas plant, refinery, petrochemical, gas turbine, aeroderivative and
  genset parts, decant tower, sales-gas skid): the drawn arm follows the same list. Flow does not change.
- **Machines that flow on every face**, proposed nozzles:

| Machine | Nozzle | Real basis |
|---|---|---|
| Firebox gas inlet | the back face | the burner's gas train enters at the burner, opposite the fire door *(to confirm)* |
| Day tank | the side faces | as the other shop tanks (stock and water tank) |
| Tower basin | the side faces of the bottom cell | suction nozzle at the basin wall |
| Wellheads (oil, gas, disposal) | one side face (the wing valve) | a tree's flowline leaves a wing valve (API 6A) |
| Rig mud tanks | the end faces | suction and return manifolds at the tank ends *(to confirm)* |
| Steam plant condenser | the underside and one side | condensate leaves the hotwell; cooling water enters the waterbox *(to confirm against steam-plant.md)* |
| Steam plant burner | the back face | as the firebox |

**DECIDED 1 (a):** wellheads: (a, recommended) one wing valve, on the face toward the player when placed; (b) either side face.

### Cables
| Machine | Change | Terminal box |
|---|---|---|
| Air compressor | gains a facing | right side, the motor's conduit box |
| 24 V control supply | gains a facing | back |
| Motor-operated valve | the actuator gets its own face, at right angles to the pipe | the actuator's side (top on a level run) |

### Closing tubing and network cable
These push-fit, so the pipe wrench leaves them alone today.
**DECIDED 2 (a):** (a, recommended) the pipe wrench caps a side of instrument air tubing, the terminal screwdriver unplugs a network
port; (b) leave both as they are.

**Existing worlds:** as in 2026-12-02, a run on a face that is no longer a port stops connecting, and the machine's readout names
its ports. **DECIDED 3 (a):** (a, recommended) accept that, listed in the CHANGELOG; (b) a world rule keeps any-face joining in old worlds.

**Tests:** `machine_ports` gains every part above; a scene for the cap and the unplugged port; re-route existing scenes.

## 24b: high-voltage cable termination and riser guard

Today an insulated cable coming up a pole meets the bare jumpers directly, and nothing guards it at the foot.

| Part | Real counterpart | Values |
|---|---|---|
| Outdoor termination, 138 kV | composite-insulator outdoor cable termination, one per phase, 123-145 kV class (IEC 60840) | about 1.9-2.0 m long (NKT TD 123-145 lists 1,955 mm): 2 blocks tall |
| Outdoor termination, 12.47 kV | cold-shrink termination, IEEE 48 Class 1, 15 kV (four skirts; 3M QT-II) | about 0.25 m: drawn within one block |
| Riser guard | U-guard over the cable at the pole's foot | ground to 8 ft (2.44 m) or more (California GO 95 wording; NESC 239D *to confirm*): 3 blocks |

- The termination is the joint between the cable and the bare line: cable in at its base, line off its top.
- It adds no impedance worth solving. It is a connection point and a look.
- **DECIDED 4 (a):** (a, recommended) 138 kV and 12.47 kV; (b) 138 kV only, the voltage the film showed.
- **DECIDED 5 (a):** a bare cable end meeting jumpers in an existing world: (a, recommended) keeps working, the termination is the
  proper way but not forced; (b) no longer joins.
- **DECIDED 6 (b)** (changed by Tim, 2026-12-14; first 6 (a)): the riser guard: (a) stops shock on the guarded length; (b) appearance
  only. Insulated cable never shocks in Wildcatter, so a guard over a cable riser would stop nothing (docs/phase24b-build-plan.md).
- **DECIDED 13 (a)** (Tim, 2026-12-14): the bare line reaches a termination's top by a lead from a spool.

**Tests:** a scene carrying power cable to termination to span; a shock check at a guarded and an unguarded foot.

## 24c: ungrounded systems

### Delta-wye unit substation
| Value | Used |
|---|---|
| Rating | 1,000 kVA, 5.75 %Z, the same as `unit_substation` |
| Voltages | the world standard's 4.16 kV tier to its 480 V tier |
| Connection | delta on the 4.16 kV side, grounded wye on the 480 V side; 30 degree shift, as the dry-type |
| Size and terminals | as `unit_substation` (4 x 3 x 2; docs/multiblocks/padmount.md), so no new grid |

Fed backwards, its 4.16 kV side is ungrounded: that is what the next two parts are for. It must not be paralleled with a wye-wye unit.

**DECIDED 7 (a):** (a, recommended) a new part beside the wye-wye one, so no built 4.16 kV bus changes; (b) replace the wye-wye one.

### Zig-zag grounding transformer
A three-phase auto-transformer with no secondary. It gives an ungrounded bus a neutral: almost no current in normal running, a low
impedance to ground-fault current. Rated by the current it carries for 10 s, with a relay or breaker clearing the fault.
- Tiers: 4.16 kV and 480 V.
- Neutral current, impedance and continuous rating: *(to confirm: IEEE C57.32 and a manufacturer's sheet)*.

**DECIDED 8 (a):** its neutral: (a, recommended) through a resistor that limits the fault to a value a relay sees without damage
(values *to confirm*); (b) solidly grounded.

### Ground detector
Three lamps, each from one phase to ground. Healthy, all glow equally; a ground on one phase dims its lamp and brightens the other
two. NEC 250.21(B) requires detectors on ungrounded systems of 120 V to 1,000 V, sensed near the supply.
- One wall-mounted block on the 480 V tier. The solver already gives each phase's voltage to earth.
- **DECIDED 9 (a):** (a, recommended) 480 V lamps only; (b) also a PT-fed detector for 4.16 kV.
- **DECIDED 10 (a):** (a, recommended) lamps and a PLC contact; (b) lamps only.

**Tests:** form check for the unit; a backfed 4.16 kV bus reads ungrounded, then grounded with the zig-zag; a single ground dims one
lamp and trips nothing without the zig-zag; with it, the fault is cleared.

## Order and release
24a, then 24c, then 24b (24b has the most values still to confirm and the most new art). Each wave ends with the full suites.

## Sources
- NEC 250.21(B): https://www.ecmweb.com/qampa/code-qa-ground-detectors
- Riser cover height: https://ia.cpuc.ca.gov/gos/resmajor/SU40/GO95/su40-go_95_rule_87_7D.html
- 138 kV termination: https://nkt.com/products-solutions/cable-accessories/high-voltage/outdoor-terminations/td-123-145-kv
- 15 kV termination: https://3m.com/3M/en_US/p/dc/v000098698
- Unit substation: docs/phase3-three-phase.md, docs/multiblocks/padmount.md
