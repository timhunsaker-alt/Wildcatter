# Substation (APPROVED 2026-10-30)

## Real-world counterpart
A **distribution substation**: 138 kV in, 12.47 kV out (both from the ELECTRICAL_MODEL NA table). Power
transformer, HV breaker, disconnect switches, buswork, low-side breaker and a relay panel in a control enclosure.

## Values (DECISION)
| Item | Value | Real-world basis |
|---|---|---|
| Transformer | 138/12.47 kV, Delta-Y, 20 MVA ONAN | Typical distribution substation transformer |
| Impedance | 8 percent Z | Typical for this class |
| HV breaker | 138 kV, 1,200 A | Standard HV breaker |
| LV breaker | 12.47 kV, 1,200 A | Standard MV breaker |

## Parts
| Char | Block id | Real part |
|---|---|---|
| `T` | `wildcatter:power_transformer` | Power transformer (controller) |
| `H` | `wildcatter:hv_breaker_3p` | HV circuit breaker, three-pole, true size (the one-block `hv_breaker` was removed in 10d2) |
| `L` | `wildcatter:dist_breaker_3p` | Low-side breaker, three-pole, true size (the one-block `mv_breaker` was removed in 10d2) |
| `D` | `wildcatter:disconnect_switch` | Disconnect switch |
| `B` | `wildcatter:bus` | Buswork |
| `K` | `wildcatter:relay_panel` | Relay panel |

## Layout (bottom layer first, NORTH facing)
```
 H D B T B D L
 . . . K . . .
```

## True size (Phase 4.5d, approved 2026-10-31)
Every part is one item that fills its real size (docs/multiblocks/README.md, "Big parts"). 1 block = 1 m. Layout: NORTH
facing, the line along x (138 kV west, 12.47 kV east), z across; each letter is a part's main cell, all on the ground.
```
x: 0123456789012345
z0 H.D.B...K.......
z1 ................
z2 ......T.........
z3 ............bdL.
z4 ................   <- centre line: every part's terminals
z5 ................
z6 ................
z7 ................
z8 ................
```
| Char | Block id | Real part | Size (along x high x across) | Real-world basis |
|---|---|---|---|---|
| `H` | `wildcatter:hv_breaker_3p` | 138 kV breaker, 3-pole dead-tank SF6 | 2 x 5 x 9 | Three tanks and six bushings about 5 m to the tops, with a mechanism cabinet. 138 kV phase spacing is about 3 m. |
| `D` | `wildcatter:disconnect_hv` | 138 kV disconnect, 3-phase centre-break | 2 x 6 x 9 | Galvanized structure about 4 m high. Two rotating insulator stacks per phase, their arms (about 1.4 m) meeting in the middle. |
| `B` | `wildcatter:bus_hv` | 138 kV station bus | 2 x 6 x 9 | Aluminium tube on post insulators on a structure, with droppers |
| `T` | `wildcatter:power_transformer` | Power transformer, 20 MVA, delta-wye, ONAN; **controller** | 6 x 7 x 5 | About 6 x 4 m plan plus radiators, and 7 m to the bushing tops. Conservator, Buchholz relay, tap-changer and control cabinets, arresters. |
| `b` | `wildcatter:bus_dist` | 12.47 kV station bus | 1 x 4 x 3 | 0.9 m phase spacing (15 kV class) |
| `d` | `wildcatter:disconnect_dist` | 12.47 kV disconnect, 3-phase vertical-break | 1 x 5 x 3 | 15 kV class, 0.9 m blades |
| `L` | `wildcatter:dist_breaker_3p` | 12.47 kV feeder breaker, 3-pole | 2 x 4 x 3 | 15 kV outdoor breaker on its stand |
| `K` | `wildcatter:relay_panel` | Relay panel | 2 x 2 x 1 | Outdoor relay cabinet (NEMA 3R): the 50/51 relays, the lockout and the meters |

The yard is 16 x 9 m and 7 high. With a fence round it, it is about 20 x 13 m.

How the yard works:
- **Terminals:**
  - Every part's terminals are on its west and east faces, at the bottom cell of the centre line (z 4). Placed in the
    layout, the parts' terminals touch.
  - The 138 kV line comes in at the breaker's west face. The 12.47 kV feeder leaves at the feeder breaker's east face.
- **Building:** the yard has nothing to snap to. Place the parts freely with the ghost outline. The transformer's
  readout names the next missing part, or a part turned the wrong way, with its x y z.
- **Moving parts:**
  - The 138 kV disconnect's six arms swing open, two per phase.
  - The 12.47 kV disconnect's three blades lift.
- **Fence (decoration):** chain-link fence and a barbed-wire top, each one block. They join like iron bars; stack the top
  on the fence for a 2.1 m substation fence (NESC).
- **Pad-mounts and the unit substation** become true size in wave 4.5e, with the rest of the line and building gear.

## Controller / rotation / formation / breaking
`power_transformer` (`T`) is the controller. Four facings. Forms when the parts touch; the transformer only
energizes when both breakers can see their buses. Removing a part dissolves it and the transformer de-energizes.

## Protection (Phase 4 plan, approved 2026-10-30; feeder relay added 2026-12-05)
The relay panel holds two relays, as a real distribution substation does: a feeder relay on the feeder breaker and a transformer
overcurrent relay. The feeder relay is the primary protection for the feeder; the transformer relay is the backup for a feeder fault
and the primary protection for the transformer and the station bus. Opening a disconnect switch under load draws an arc;
disconnects are opened only after the breakers. The disconnect blades swing open (moving part).

**Feeder relay (50/51 on the feeder breaker's CTs; Tim, 2026-12-05).** It is the same relay as on the 13.8 kV generator bus's feeders
(docs/multiblocks/gen-bus-protection.md) and the 4.16 kV switchgear: a SEL-351-class feeder relay.
- **Settings:** the defaults follow the feeder breaker's rating, the mod's feeder-relay convention:
  - 51 picks up at the highest pickup step at or under the rating, so a 200 A breaker picks up at 200 A.
  - The curve is IEEE C37.112 moderately inverse at time dial 1.
  - 50 is set at 8 x the pickup.
  - As on the generator bus's feeders, the Power Meter sets them on the feeder breaker's upper cells (its relay and control
    compartment): right-click moves to the next setting, sneak and right-click steps it. Pickup, curve, dial and 50 (off, or 4 to
    20 x) are all settable.
- **What it opens:** it opens the feeder breaker alone. There is no lockout: the relay panel's reset closes the breaker again.
- **50:** it picks up on the solve in which the fault appears and clears in 5 cycles (relay plus breaker, `FAULT_CLEARING_CYCLES`).
  It takes part in the protection race, so a faster device further out (a fuse, a 480 V breaker) clears its own fault alone.
- **51:** it runs its curve on the feeder breaker's largest pole current after each solve.

**Transformer relay (50/51 on the 138 kV CTs).**
- **Settings:** 51 picks up at 150 % of the transformer's full-load current (IEEE moderately inverse, time dial 1), and 50 at 800 %.
- **What it opens:** both breakers, and it locks out until the panel is reset.
- **What it reads:** the 138 kV line current through the HV breaker's poles, which is where its CTs sit. Before 2026-12-05 it read
  the largest delta winding current times sqrt(3). That is right for a balanced load or a three-phase fault, but on a
  phase-to-phase fault on the 12.47 kV side one 138 kV line carries twice the winding current, so the relay read 2/sqrt(3) low
  (13 %).
- **50's race:** it clears in the same 5 cycles and is in the protection race too. On the solve in which both 50s pick up, the
  feeder's acts first; if it opens the fault, the transformer's never sees it.

**Coordination (worked from the settings; nothing is set by hand).** Everything is referred to the 12.47 kV side, for this
20 MVA, 138/12.47 kV transformer:
- **Full-load current:** 20 MVA / (sqrt(3) x 12.47 kV) = 926 A.
- **51s:**
  - The transformer's 51 picks up at about 1,390 A and its 50 at about 7,400 A.
  - A feeder pickup at or under the breaker's largest rating (1,200 A) sits under the transformer's 51 pickup, on the same curve
    and dial, so the feeder's 51 is faster at every current: it trips and the transformer's 51 resets.
  - On a phase-to-phase fault the transformer relay sees 2/sqrt(3) more per unit than the feeder. A 1,200 A feeder pickup then
    runs almost level with it, so keep the pickup at 600 A or under for a clear margin.
- **50s:**
  - The feeder's 50 at 8 x the pickup sits under the transformer's 50 for pickups up to 600 A (4,800 A at 600 A).
  - At a 1,200 A pickup (50 at 9,600 A), a feeder fault between 7,400 and 9,600 A trips the transformer relay as well. Set that
    feeder's 50 at 6 x (7,200 A) or lower.
- **The cable:** at a 200 A pickup the feeder's 51 clears a fault under its 50 long before the yard's cable burns. At 1,500 A on
  500 kcmil MV cable (450 A), the 51 takes 1.4 s and the cable lasts about 21 s.

**Game test (`feeder_fault_trips_breaker`):**
- **Setup:** a 16.5 MW gas turbine feeds the yard through its 25 MVA GSU, and a three-phase fault (protective grounds) goes on the
  feeder cable.
- **With the defaults:** the feeder's 50 opens the feeder breaker alone. The transformer relay does not trip, the 138 kV breaker
  stays closed, and the cable stays whole.
- **A fault further out:** a fault past the pad-mount at the feeder's end is cleared by its 480 V three-pole breaker alone. Neither
  of the yard's relays trips.

## As built (Phase 4e)
- One line of parts, the 138 kV side first, the relay panel in front of the transformer:
```
 H D B T b d L
 . . . K . . .
```
  `H` `hv_breaker_3p`, `D` `disconnect_hv`, `B` `bus_hv`, `T` `power_transformer` (its front faces the 138 kV side), `b` `bus_dist`,
  `d` `disconnect_dist`, `L` `dist_breaker_3p`, `K` `relay_panel`. The breakers are three-pole and relay-operated (no trip elements of
  their own). The two disconnects and two buses are on different voltages: distinct parts, not tiling.
- The transformer is 138 kV delta / 12.47 kV grounded wye (the high side leads by 30 degrees) and is energized only while the line stands.
- The station buses are rated 2,000 A (PROPOSED: tubular aluminium station bus, a typical rating).
- A disconnect opened above 10 A draws an arc that burns anyone within 3 blocks (PROPOSED: disconnects break only magnetizing and charging current).

## Game test
Build it, check it forms, energize the HV side, check 12.47 kV appears on the LV bus, trip a relay and check
the breaker opens.

## Migration
Phase 4 one-block yard parts drop as items with a chat line on load (the layout changed with true size).
The single-block 138/12.47 kV transformer (`distribution_transformer` in the code) is removed. (`substation_transformer` in the code is the 4.16 kV to 138 kV step-up; it stays until Phase 6.)
