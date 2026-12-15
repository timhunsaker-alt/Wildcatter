# Floodlight (LED area floodlight for yards, substations and pipe racks)

**Approved (Tim, 2026-12-15)** with docs/yard-light-and-flare-light-plan.md, part 1: DECIDED Y1 (a), Y2 (c), Y3 (a), Y4 (a), Y5 (a),
Y6 (a). Not a multiblock: one block, like the street light (docs/street-light.md).

## Real-world counterpart
An LED floodlight on a steel yoke or a tilt arm, bolted to a pole, a wall or structure steel (a substation rack, a pipe rack, an eave),
fed from the plant's lighting circuits and switched dusk to dawn by a photocell. The values come from one product, the Lithonia
Lighting (Acuity Brands) **RSXF2 LED Floodlight**, spec sheet rev. 01/10/23, package **P4** (DECIDED Y1 (a)), 4000 K, wide flood,
MVOLT driver. Sources: https://www.acuitybrands.com/products/detail/854453/lithonia-lighting/rsxf2-led-floodlight/up-to-44000-lumens;
the spec sheet PDF as distributed by Gescan, https://cdn.gescan.com/PIM_Docs/Docs/STEP_ASSETS_PDF/439311023.pdf.

| Value | Figure | Source (RSXF2 spec sheet) |
|---|---|---|
| Input power | 187 W (P4) | "Performance Data, Electrical Load" |
| Input current | 1.55 A at 120 V; 0.90 A at 208 V; 0.78 A at 240 V; 0.68 A at 277 V; 0.53 A at 347 V; 0.38 A at 480 V | same table |
| Power factor | 0.99: 187 W / (277 V x 0.68 A). The sheet: "system power factor >90%" | derived; "Electrical" |
| Lumens | 24,730 lm, 132 lm/W (40K, WFL); beam 116° x 80° | "Lumen Output" |
| Input voltage | MVOLT: any line voltage 120-277 V, 50/60 Hz | ordering note 2 |
| Photocontrol | PE button photocontrol, or PER7 7-wire twist-lock receptacle with a DLL127F cell (120-277 V) | "Options", "Accessories" |
| Mounting | YKC63 steel yoke; AARP / AASP tilt arm to a round / square pole; AAWB wall bracket; IS slipfitter on a 2-3/8 in tenon. Adjustable in 5° steps, up to 90° above horizontal | "Mounting", "Installation" |
| Weight | 33 lb (15.0 kg) | "Specifications" |
| Size | 28.3 x 13.4 in (719 x 340 mm); body 3.0 in (76 mm) high, 7.6 in (193 mm) with the arm; EPA 0.9 ft² | "Specifications" |
| Enclosure | die-cast aluminium, acrylic lenses, IP66, wet location | "Construction", "Optics", "Listings" |

## The block: `floodlight`
- **One cell.** Block states: `face` (floor, wall, ceiling), `facing` (the way it aims), `lit`.
- **Mounting (DECIDED Y4 (a)):**
  - **on a wood pole's side** (the AARP round-pole tilt arm): clicked onto a pole it faces away from it;
  - **on any sturdy face of a solid block**, by its steel yoke (YKC63): a wall, a ceiling, a floor, a steel beam or rack member.
    On a floor or a ceiling it aims the way the player looks; on a wall, away from the wall.
  - It cannot be placed with nothing to hold it. When what holds it goes (the pole, or the block it is bolted to) it drops as an
    item, as a vanilla wall torch does.
- **Drawn** (aiming north): the head 719 x 340 mm and 76 mm thick (the sheet), its lens on the face that aims, tilted 45° below
  horizontal on a wall or a ceiling and 45° above it on a floor *(proposed: the sheet allows any aim in 5° steps)*. On a wall the tilt
  arm runs from a wall plate to the head's trunnion (193 mm, the sheet's arm height); on a floor or a ceiling a steel yoke holds the
  head by both ends *(yoke drawn about 0.45 m tall, proposed: the sheet's text gives no yoke drawing)*. A twist-lock photocell, about
  85 mm across and 65 mm tall *(proposed, as the street light's)*, on the head's top. Lit and unlit lens. Existing materials only.
- **Light (DECIDED Y6 (a)):** light level 15 while lit, at its own cell, as `electric_lamp` and `street_light`. Block light cannot
  throw a beam: a yard needs about one floodlight every 15 blocks.

## Electrical
- **Load:** constant power, 187 W at power factor 0.99, between one hot and the neutral, its impedance sized from the voltage it
  measured last (the voltage across its open contact on the solve before it comes on), as the street light's and the drives'
  constant-power loads are. LED drivers are constant-power loads, not resistive ones: this is the street light's model, kept in the
  luminaires' own docs (the settled table of docs/ELECTRICAL_MODEL.md is not touched).
- **Two tiers (DECIDED Y2 (c)):** the MVOLT driver runs on any line voltage from 120 to 277 V, so it takes either
  - the LOW tier, a hot and the neutral (120 V NA, 230 V IEC): a station-service or pole transformer's secondary; or
  - the INDUSTRIAL tier, one phase and the neutral (277 V NA from 480Y/277 V, 230 V IEC from 400Y/230 V): a plant's lighting branch.
  The two tiers land on **separate** node pairs, so a light touching both never joins them; ports only meet a conductor of their own
  tier. It draws from one pair only: the INDUSTRIAL pair while that is energised, otherwise the LOW pair *(proposed rule)*. The
  readout says which. No voltage is written in the code: each tier's `Voltage.nominal()` gives it.
- **Wiring:** as `electric_lamp`: a hot and the neutral on any face by wire or cable (a LOW single-phase cable or wool wires; an
  INDUSTRIAL three-phase cable, whose first phase it meets is its hot, or industrial wires).
- **Energised:** more than half the tier's line-to-neutral voltage across it (`Tuning.BRIGHT_ABOVE`, the lamp's rule). Below that
  the driver draws nothing.
- **Photocontrol (DECIDED Y3 (a)):** the street light's rule, DECIDED S1 (a): dark while the time of day on the dimension's clock is
  13,000 to 23,000 ticks, looked at once a second.
- **Lit:** energised AND dark. Not lit, its contact is open and it draws nothing (the voltage is still read across it).
- **Readout** (Power Meter, or a click): `Floodlight 187 W, 277 V (480 V tier), photocontrol: dark, ON`; by day
  `Floodlight 0 W, 277 V (480 V tier), photocontrol: daylight, OFF`. The bracket is the tier it is on. Unfed, it adds what to bring to it.

## Recipe (DECIDED Y5 (a))
Shaped: an `electric_lamp` (the light), three iron ingots (the body), a copper ingot (the leads), a glass pane (the lens) and a steel
ingot (the yoke).
```
I I I
C L S
. G .
```

## Game tests
- NeoForge `floodlight_photocontrol` (a batch of its own: it sets the clock): one floodlight on a 120/240 V secondary (a 12.47 kV
  feeder's breaker and a pole transformer, as `street_light_photocontrol`), one on a 480 V set's three-phase cable (277 V), one
  touching both. Off at noon; at night each lit at 187 W at its tier's line-to-neutral voltage; the one on both draws from the 277 V
  side and the 120 V system still reads 120 V (the tiers stay apart); with the feeder's breaker open the 120 V light goes dark and
  the one on both stays lit on 277 V.
- NeoForge `floodlight_iec` (a batch of its own: it sets the world's standard): the same 277 V light on an IEC world reads 230 V and
  draws 187 W; the standard is put back.
- NeoForge `floodlight_mounts`: on a pole's side it drops when the pole goes; on a block's wall it drops when that block goes; on a
  floor it stays when a block beside it goes.
- Fabric client `floodlights`: a small yard (a pipe rack of steel, a substation-like rack) lit by floodlights at midnight,
  screenshotted.
