# Street light (pole-mounted LED roadway luminaire)

**Approved (Tim, 2026-12-15)** with docs/film-clock-and-street-light-plan.md, part 2: DECIDED S1 (a), S2 as proposed.
Not a multiblock: one block, hung on a pole as the fused cutout and the cold-shrink termination are.

## Real-world counterpart
An LED cobrahead roadway luminaire on a pipe arm bolted to a distribution pole, fed from the 120/240 V secondary and switched by a
twist-lock photocontrol on its top. The values come from one product, the Cooper Streetworks **Archeon Large (ARCH-L)**, its
smallest light engine **PA3-90**:

| Value | Figure | Source |
|---|---|---|
| Input power | 93 W (label 90 W) | ARCH-L spec sheet, "Power and Lumens (PA3 Light Engine)" |
| Input current | 0.78 A at 120 V; 0.34 A at 277 V | same table |
| Power factor | about 0.99 (93 W / (120 V x 0.78 A)) | derived from the table |
| Input voltage | 120-277 V, 50/60 Hz (universal driver) | sheet, "Electrical" |
| Photocontrol | ANSI C136.10 3-pin (option PR) or C136.41 7-pin (PR7) twist-lock receptacle | sheet, "Options" |
| Weight | 27 lb (12.2 kg) | sheet |
| Effective projected area | 0.86 ft² | sheet |
| Mounting | slipfitter on a pipe arm | sheet, "Mounting" |
| Housing | about 904 x 368 x 124 mm (35.6 x 14.5 x 4.9 in) | ARCH-L spec sheet, dimension drawing |

## The block: `street_light`
- **One cell**, hung on a wood pole's side. It faces away from the pole: the pipe arm runs from the pole's face out through the
  cell, the cobrahead hangs from its end, lens down, and the photocontrol stands on top of the housing.
- **Drawn** (facing north, the pole the next cell south): a 2 in pipe arm (2-3/8 in, 60 mm OD, what the slipfitter takes) from
  the pole's face, rising a little to the slipfitter; the housing 0.9 x 0.37 x 0.12 m, reaching past the cell's front; the lens
  under it (lit while the light is on); the twist-lock photocontrol, about 85 mm across and 65 mm tall, on top. The arm drawn is
  about 1 m from the pole's face to the slipfitter *(proposed: the plan's "Values the build needed")*.
- **Placing:** clicked onto a pole it faces away from it (as the cold-shrink termination); placed with no pole beside it, it faces
  the way the player looks.
- **When the pole goes:** a street light that has hung beside a pole (latched the first time its circuit is solved there) drops as
  an item when no pole stands beside it any more, as the cutout and the termination do. One set down away from a pole is not touched.
- **Light:** light level 15 while lit, as `electric_lamp`.

## Electrical
- **Load:** constant power, 93 W at power factor 0.99, between a hot and the neutral of the LOW tier. Its impedance is sized from
  the voltage it measured last (the voltage across its open contact on the solve before it comes on), as the drives'
  constant-power load is. That voltage is the world's standard's LOW voltage (120 V NA, 230 V IEC; the driver's 120-277 V range
  covers both). No voltage is written in the code.
- **Wiring:** as `electric_lamp`: the LOW tier's hot (either leg) and neutral on any face, by wire or cable touching it, or by
  touching a pole transformer's low-side terminals. There is no low-voltage lead: a lead carries one primary conductor from a line
  insulator to a cutout, a pole unit's H1 or a termination, and a street light needs a hot and the neutral.
- **Energised:** more than half its standard voltage across it (the lamp's rule, `Tuning.BRIGHT_ABOVE`). Below that the driver
  draws nothing.
- **Photocontrol (DECIDED S1 (a)):** it reads dark while the time of day is in the game's night, 13,000 to 23,000 ticks (the moon
  up), on its dimension's clock; daylight otherwise. It is looked at once a second.
- **Lit:** energised AND dark. While it is not lit the photocontrol's contact is open and it draws nothing (the voltage is still
  read across it).
- **Readout** (Power Meter, or a click): `Street light 93 W, 120 V, photocontrol: dark, ON`; by day
  `Street light 0 W, 120 V, photocontrol: daylight, OFF`; unfed, the readout adds what to check.

## Recipe (DECIDED S2)
Shaped: an `electric_lamp` (the light), three iron ingots (the arm and the housing), a copper ingot (the leads) and a glass pane
(the lens).
```
I I I
C L .
. G .
```

## Game tests
- NeoForge `street_light_photocontrol`: on a 30 ft pole on an energised 120/240 V secondary (the 12.47 kV supply, a pole
  transformer, the feeder's breaker ahead of it): off at noon, on at night, drawing 93 W at the standard's LOW voltage, and dark
  when the feeder's breaker opens.
- Fabric client `streetLights`: a row of street lights on a feeder's poles at night, screenshotted.
