# Profet’s Backpack · lid and harness polish

## Rounds 7 to 11 (these replace what the older text below says)

- Lid pivot (0, H+0.75, −3.9), in the middle of the hidden hinge (H = rim height): no gap at any angle. The lid is a full
  box again (no notch). Last clear angle 206.50° leather and iron, 208.90° netherite. The lid corner brushes the rim by
  0.007 of a pixel; `src/sweep.py` allows 0.01.
- Worn straps slope outwards under the arm in small steps (`neck`, `slant`, `elbow`, `sideWeb`, `return`), reach x = 8.25.
- Keepers are leather loops with a metal foot. A dark slot in front made the open bag look like a face with two eyes.
- Iron has corner caps instead of shoes and guards, netherite plain plates; metal is two quiet tones.
- Roll ends are closed rings (the open swirl read as a letter G), darker lid lining, greyer iron caps, back straps in one tone.
- Icons: `src/icons.lua` (run `bash src/icons.sh`), straps in line from roll to keeper, outputs in `icons/`.

Start with **Open**, **Hinge** and **Side return** in [contact.png](contact.png). The [opening sequence](rounds/motion.png) and [closing and landing sequence](rounds/settle.png) use the saved clips played in Blockbench. The teal torso is a fit reference with the supplied jacket dimensions. The last column shows 32 px renders of the models. The lead owns the in-game check.

## Pivots and clearance

Coordinates are absolute Blockbench model units. The lid is one unit thick. A fixed leather hinge fills the notch in the rear edge. The tongue pivots on the lower front edge of the lid.

| Tier | Rim y | flap | tongue | Last clear angle sampled | First contact |
|---|---:|---|---|---:|---|
| Leather | 15 | (0, 16, −4) | (0, 15, 5) | 209.60° | Roll touches slack strap at 209.65° |
| Iron | 15 | (0, 16, −4) | (0, 15, 6) | 209.60° | Roll touches slack strap at 209.65° |
| Netherite | 16 | (0, 17, −4) | (0, 16, 8) | 213.65° | Handle touches back panel at 213.70° |

The limits come from a 0.05° sweep beyond 200° with the tongue hanging vertically, the placed straps visible and the lantern at rest. The authored peak is **205°** on all three. The separate playback sweep sampled the moving boxes against the body, attachments and each other at 2,400 Hz, plus exactly 45°, 90° and 135°. All 1,804 open and 1,444 close samples per tier cleared. These are sampled limits for this rig.

## What changed

- All four walls reach the leather rim. The recessed lining holds a folded cloth on leather, a cloth and rolled map on iron, and an additional tied parcel on netherite. The roll rests on the lid. Both straps are painted continuously across the roll, plate and tongue and meet fixed keepers. The pocket has one stud.
- The leather frame surrounds two padded sections. Placed straps bow out half a unit between the anchors. Worn straps turn at the lower chest and run back to the bag along both sides. All chest faces share the same plane. The iron caps, rails, tongue edging and buckles use stepped greys. The netherite plates use warm greys.
- The closed body and lid bounds stay within one unit of the approved bags. The highest point rose by one unit on each. The backboard remains at z = −4. The placed straps reach z = −5.5. The approved hook, lamp and chain keep their geometry, pivots and face pixels. Their atlas strip now begins at row 113.

## Render notes

Compared all three tiers against the supplied [placed views](rounds/placed.png), [worn views](rounds/worn.png), and vanilla green bundle, lectern, barrel and chest textures in the [comparison](rounds/6/comparison.png).

1. [First pass](rounds/1.png) showed a narrow pocket strap, white iron and an unclear roll end. Widened the painted closure, reduced the brightest iron areas and redrew the spiral.
2. [Second pass](rounds/2.png) made the rolls look square from the front. Restored inset ends and extended the iron corner protection. Seated the shoulder pieces on the jacket.
3. [Third pass](rounds/3.png) revealed daylight under the open pivot in profile. Notched the moving lid around a stationary hinge and deepened the handle.
4. [Fourth pass](rounds/4.png) showed the hinge meeting the rim. Reopening the models exposed a visibility issue with individual worn cubes. Hid them in the placed default and softened the bands across the canvas.
5. [Fifth pass](rounds/5.png) needed deeper contact shadows. Restored the darkest dye key under the overhangs.
6. [Final pass](rounds/6.png) checked all poses and the [front, side and top silhouettes](rounds/silhouettes.png). The narrow rear gaps are the slack straps. The bedroll base stays seated.

## Checks

[Full output](checks.txt) includes the studio texel and palette results, closed and [posed](rounds/posed/) z-fighting scans, motion sweep, strap continuity and dye-layer checks.

| Tier | Texel test | Palette | Closed / open z-fighting | Five dye keys | Silhouette |
|---|---|---|---|---|---|
| Leather | PASS · 440 faces | PASS · 30 colours | clean / clean | PASS | PASS |
| Iron | PASS · 542 faces | PASS · 31 colours | clean / clean | PASS | PASS |
| Netherite | PASS · 584 faces | PASS · 33 colours | clean / clean | PASS | PASS |

Each model uses box UV and one pixel per model unit at 32 units per block. The 128 × 128 embedded image matches the external PNG. All alpha is binary. The canvas layer in each [Aseprite source](src/) exactly matches the dye mask. The remaining layers contain no dye keys.

## Lead integration

- Export the two new parts separately. Parent tongue to flap. In model coordinates the tongue offset from the flap is (0, −1, 9), (0, −1, 10) or (0, −1, 12) respectively. Convert those offsets with the exporter's axis convention. Exclude both strap groups from body bounds.
- Export the worn cubes even though they are hidden in the saved placed pose. Toggle straps for wear and straps_rest for placement. Keep armour depth fitting on straps only. Verify chest and arm clearance in the client.
- Use the signed local X keys from the files. Open holds at −200° on flap and −160° on tongue, a full turn together. Keep the unwrapped angles through the swing. Close starts there. Open lasts 0.75 s, close and set_down last 0.6 s each. The original walk, run and stop tracks still animate only the lantern. Check placement, dye swaps, lantern swing and tier recognition at ten blocks in game.
