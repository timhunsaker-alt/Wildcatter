# Grid performance

How the circuit solve is scheduled, what it costs, and where the limits are.

## When a grid is solved

`CircuitManager` groups every loaded circuit part into connected groups and solves each group with the banded phasor solver.
A level starts a **pass** over all of its groups:

- at once when something changes (a part placed, loaded or removed, a switch or breaker, a wire: `CircuitManager.markDirty`), and
- every `Tuning.SOLVE_INTERVAL` ticks (4) otherwise, because motor loads, generator governors and island frequency move on their own.

On the other ticks nothing is solved. A breaker trip re-solves only its own group, up to 4 times in that pass.

## The per-tick budget

A pass normally finishes in the tick it starts. Once a level has spent `Tuning.SOLVE_BUDGET_NANOS` (10 ms) solving in a tick,
the rest of its groups wait for the next tick. At least one group runs each tick, so a pass always finishes. A deferred group's
simulated time runs from its own last solve, so generators, wire heating and frequency see the true elapsed time. While a pass is
unfinished no new one starts. A change made during it starts the next pass as soon as this one ends.

A single group is never split, so one huge group can still take longer than the budget in its tick. The node cap
(`Tuning.MAX_CIRCUIT_NODES`, 12,000) bounds that. It was 4,000 until 2026-12-02, when it went to 8,000 and then to 12,000, because
long-form worlds grow one radial grid past those sizes: Built From Scratch episode 7 leaves 3,178 nodes, episode 8 reaches 8,042, and
episode 9 adds a potline and a zirconium line. `CircuitManager.deferredTicks` counts the ticks on which work was deferred.

## Measured cost

Here is `PhasorSolver.solve()` alone on synthetic grids, best of 7 runs after warm-up. The setup was JDK 25 on an 8-core cloud VM
(`./gradlew test --tests '*GridSolveBenchmark' -Dwildcatter.bench=true`). Building the circuit from block entities and
finding the groups are not included.

| nodes | three-phase feeders (ms) | square mesh (ms) |
|------:|-------------------------:|-----------------:|
|   100 | 0.2 | 0.2 |
|   250 | 0.3–0.4 | 0.3–0.6 |
|   500 | 0.2–0.3 | 0.7–1.3 |
| 1,000 | 0.3–0.6 | 1.5–1.6 |
| 2,000 | 1.0–1.7 | 6.9–8.8 |
| 4,000 | 1.1–1.2 | 24–28 |
| 8,000 | 2–3 | 80–82 |

The same benchmark on the development Mac (Apple M3 Pro, JDK 25, 2026-11-02):

| nodes | three-phase feeders (ms) | square mesh (ms) |
|------:|-------------------------:|-----------------:|
|   100 | 0.15 | 0.17 |
|   250 | 0.26 | 0.42 |
|   500 | 0.21 | 0.72 |
| 1,000 | 0.33 | 1.2 |
| 2,000 | 0.48 | 4.4 |
| 4,000 | 0.74 | 17 |
| 8,000 | 1.1 | 60 |
| 4,000 (rerun 2026-12-02) | 0.73 | 17 |
| 8,000 (rerun 2026-12-02) | 1.7 | 67 |
| 8,000 (second rerun 2026-12-02) | 1.6 | 62 |
| 10,000 (2026-12-02) | 1.4 | 97 |
| 12,000 (2026-12-02) | 1.6 | 136 |

The first 2026-12-02 rerun checked the 8,000-node cap before it was raised (4,039 and 8,077 feeder nodes, 3,970 and 7,922 mesh nodes).
The second checked the 12,000-node cap (10,099 and 12,118 feeder nodes, 10,001 and 11,882 mesh nodes).

### Floating islands (2026-12-03)

The floating-island rule (ELECTRICAL_MODEL, Solver) adds a union-find over the components on every solve, and for an island with
explicit earth ties a residual and one more forward and back substitution on the same factors. The anchor sits on a diagonal, so the
band is unchanged. Before and after on the Mac (M3 Pro, JDK 25, the benchmark's best of 7, the same session; the floating-delta
column is the feeders plus a wye-delta bank into an ungrounded 13.8 kV delta with `n / 10` pieces of 1 nΩ bus a phase and 1 MΩ PTs at
the far end, `GridSolveBenchmark.feederWithFloatingDelta`):

| nodes | feeders before (ms) | feeders after (ms) | mesh before (ms) | mesh after (ms) | floating delta before (ms) | floating delta after (ms) |
|------:|----:|----:|----:|----:|----:|----:|
| 1,009 | 0.34 | 0.43 | 1.4 | 1.5 | 0.45 | 0.91 |
| 2,017 | 0.55 | 0.59 | 4.3 | 4.7 | 0.54 | 1.1 |
| 4,039 | 0.84 | 1.1 | 17 | 17 | 1.4 | 1.4 |
| 8,077 | 1.6 | 1.9 | 60 | 66 | 2.4 | 3.5 |
| 10,099 | 2.1 | 3.0 | 94 | 97 | 2.1 | 2.7 |
| 12,118 | 1.6 | 1.7 | 131 | 140 | 2.7 | 3.2 |

Best-of-7 runs of sub-millisecond solves on a shared Mac scatter by 20-40 %. Timed interleaved instead (the old and new solver
alternately on the same circuits, median of 61, after warm-up), the feeders cost 9-10 % more at 8,000 and 12,000 nodes and the floating
delta 27-29 % more (its extra substitution). Before the fix the floating delta's answer was wrong (megavolts to earth); a grid
with no floating island skips everything but the union-find.

In game a solve costs more than the benchmark's feeders, about 1 µs a node on the Mac: the NeoForge scene `big_radial_grid_solves`
(a 480 V comb of cable, no loops) took 5.7 ms at 5,536 nodes, and 8.0–16.6 ms per solve at 9,036 nodes (medians of five consecutive
solves 8.6–11.0 ms). The scene checks that median against 15 ms, a regression guard rather than the budget: the budget never splits one
group, so one group this size past 10 ms is allowed. Why the in-game solve costs about 6x the benchmark's feeders (node ordering and band
width) is in ROADMAP Ideas.

There, twenty 2,000-node meshes took 79 ms in one tick before the budget, and 13 ms in the worst tick after, over 7 ticks.

Radial feeders, the usual shape of a Wildcatter grid, stay cheap well past the node cap because the matrix band stays narrow. A
dense mesh grows much faster: about 25 ms at 4,000 nodes, 60-80 ms at 8,000 and about 135 ms at the 12,000-node cap, more than
two 50 ms ticks. The cap guards against one huge mesh; real grids are radial and stay near 1-2 ms in the benchmark (about 10 ms in
game at 10,000 nodes).

With twenty 2,000-node meshes on one level, a pass used to take **112–118 ms in one tick**. With the budget the worst tick is
**13–15 ms** and the pass is spread over 10 ticks, so each group is solved about every 10 ticks instead of every 4.

So a part's control that acts on each solve has to count in time, not in solves.

A relay's timer has one more rule: an interval counts only as far as the solves at both its ends show the fault. The seconds a solve is
told of are those since the group's last solve, and the circuit may have changed at any moment in them. A fault placed between two solves,
or just before a solve the budget put off, was not there for all of that time; a fault that a breaker cleared at the last solve was gone
for all of it. So `circuit/RelayTimer` (51N, 50's operate time, 62BF) counts nothing on the first solve that shows its condition and starts
over on the first that does not, and the inverse-time elements (`RelaySettings.Element`, `BusProtection.TimeElement`) run each interval at
the smaller of the currents those two solves found, as does the generators' stator overcurrent trip (`StatorHeating`), which the feeders'
51s are coordinated with. A relay or a stator now trips at the first solve at or after its set time, never before it, and never on a fault
that is already cleared.

- Before 2026-12-17 they counted the whole interval at the new current: a feeder's 51N set to 0.5 s tripped after 0.40 s when its group's
  solve was deferred across the fault (`ungrounded_51n_deferred_solve`).
- Counting it at the last solve's current instead is wrong the other way: a feeder's 51 opened its breaker, the next solve was put off,
  and the generator tripped for those ticks of a fault that was gone (`feeder_51_then_deferred_solve`).
- The cost: a load that pulses on and off within a few solves heats a stator less than a real one, because the ends of each pulse are not
  counted (up to one solve interval at each end, more when a solve is put off).
- `CircuitManager.deferPos` is the tests' hook that puts one group off as a busy server would.

For example, the land rig's power management (`DriveLoad.nextLimit`) sheds load in steps of one solve interval, and it picks up at most one interval's worth per solve. It used to shed 15 % per solve. With solves 0.6 s apart, that shed too slowly against its 10 % a second pick-up, and a 500 kW set under the rig tripped on under-frequency. This was the client test's flaky landRig, 2026-12-06.

## Practical limits

- Up to a few thousand nodes of ordinary feeders: no measurable load.
- Large meshed grids (lots of cross-ties between busses) are the expensive shape. Keep each connected group under about 2,000
  nodes, or split it with open disconnects, if its updates should stay at every 4 ticks.
- Raising `MAX_CIRCUIT_NODES` lets one group cost more than a whole tick. Raise `SOLVE_BUDGET_NANOS` only on a fast,
  dedicated server.
