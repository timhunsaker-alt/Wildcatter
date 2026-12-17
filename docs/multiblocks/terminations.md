# Cable terminations and the riser guard (Phase 24b, approved 2026-12-14)

**Approved (Tim, 2026-12-14).** Values and decisions: docs/phase24b-build-plan.md.

## `termination_hv`: 138 kV (132 kV IEC) outdoor termination, one phase
A single column of two distinct parts, bottom to top:
```
y=1   T     T = insulator body (part body_upper): grey composite sheds, the top terminal (lug) on its cap
y=0   B     B = base (part base): the cable entry, the stress-cone housing and the mounting plate   main cell
```
- **Real size:** about 1.955 m (NKT TD 123-145), so two cells; the sheds drawn about 0.4 m across.
- **Controller / main cell:** B.
- **Rotations:** all four (the lug faces the front).
- **Terminals:** the cable comes in on B's bottom face only (its one phase from a `cable_hv` below). The line leaves from T's top:
  a lead from an insulator lands on the lug (a `LeadEnd`, lead height 0.95 of T), or a bare wire of the same phase touching T's top face.
- **Forming:** one item placed upright, filling both cells, with a ghost outline; both cells must be clear.
- **Removing a part:** breaking either cell drops the one item and removes both; its lead is dropped as with a cutout.

## `termination_dist`: 12.47 kV (11 kV IEC) cold-shrink termination, one phase
One block hung on a wood pole's side, as the fused cutout: the cable's stress-relief tube and four skirts, the lug on top.
- **Real size:** about 0.25 m, drawn within the block.
- **Rotations:** the four horizontal facings, away from the pole.
- **Terminals:** the cable on its bottom face only; the lead or a bare wire on its top.
- **Removing:** it drops when broken or when its pole goes.

## `riser_guard`: U-guard at a pole's foot
Not a block of its own: a `guarded` state on three vertical cable cells (`cable_dist`, `cable_mv`, `cable_hv`) at the foot of a
riser, drawn as a grey U-channel over the cable on the side away from the pole, strapped at each cell.
- **Real size:** ground to 8 ft (2.44 m; NESC 239D), so three cells.
- **Fitting:** used on the lowest of three vertical cable cells; all three must be cable in one vertical run.
- **Removing:** breaking any guarded cell, or the wrench, returns the guard item and clears all three.
- Appearance only (DECIDED 6 (b)).

## The phase band (Tim, 2026-12-17)
Both terminations wear a band of phase tape in their phase's colour in the world's standard (docs/thin-wires-plan.md §9): North America
A black, B red, C blue; IEC L1 brown, L2 black, L3 grey. On `termination_dist` it is round the cable below the clamp, on
`termination_hv` round the housing under its flange. Stepping the phase (empty hand) changes it, and the message names it.

## Game test
The Fabric client scene places both terminations and the guard, checks the 138 kV column forms and that breaking one cell removes
both, and screenshots them.
