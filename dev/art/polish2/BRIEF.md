# Profet's Backpack: final polish of the three bags (geometry, texture, rig)

Minecraft mod, 26.4. The three backpacks (leather, iron, netherite) are the only thing players see of this mod, so they
must look like Mojang shipped them. The player sees them (1) on their own back in third person and on other players,
(2) set down on the ground as a block, closed, from 2-4 blocks away and looking down, (3) set down and OPEN.

## Start from
`dev/art/designs/final/{leather,iron,netherite}_lantern.bbmodel` (what is in the game today; approved by the user).
Look at how they look in the real game first: `dev/art/polish2/before/look-*.png` (placed front/angle/back/top,
open front/angle/back, worn back/side/front). Work in copies, never overwrite `designs/`.

## Approved: keep
- Design language: olive canvas rucksack, brown leather trim, bedroll across the top front, grab handle, one front pocket
  with a leather strap and small stud, side pouches on iron and netherite, chart tube with paper roll on netherite,
  red bedroll on netherite, dark plates and rails on netherite, lantern hook bracket on the bag's left.
- The overall silhouette and size of each tier when CLOSED (same outer bounds within 1 unit). Tiers read as small, medium, large.
- 32 model units = 1 block (pixels half the size of a block's), box UV, 128x128 atlas, 1 px per unit.
- No gold or brass anywhere. The user said "too detailed, tone it down" about an earlier version and now "don't go
  overboard with the detail, it should belong to vanilla Minecraft": fewer, bigger, cleaner shapes. When in doubt remove.
- The lantern, chain (vanilla textures) and hook bracket: geometry unchanged (small texture cleanup of the bracket is fine).

## What is wrong today (fix all of it)
1. **Open bag looks broken.** The body stops at y 12 while the back panel goes up to y 18, and the "flap" is the whole top
   third of the bag with the roll. Open, that chunk floats behind on a stalk and the bag looks beheaded.
   Fix: build the BODY up (canvas walls on all four sides, to about y 15-16 for leather and iron, about y 16-17 for
   netherite) with a clean leather rim round the mouth, level with the back panel. The lid becomes a real thin rucksack lid (1-2 units thick) with a
   front tongue. Closed it must look like today (a bit cleaner). Inside: a dark lining, a floor a few units down so it
   doesn't look bottomless, and at most one or two simple things in it (leather: a folded cloth; iron: plus a rolled map; netherite: plus one more).
2. **The lid's rig: two joints.** Group `flap` (child of root `bag`) = lid plate, bedroll, handle if it sits on the lid. Its origin (the hinge) at the TOP
   REAR edge of the lid, so that when it is turned back by about 200 degrees the lid lies upside down over the back edge with the roll hanging
   behind the bag, clear of the back panel. Group `tongue` (child of `flap`) = the front flap that hangs down over the front with the two lid straps, origin at the
   lid's front edge, so it can hang and lag behind on its own. Its underside/inside faces get a proper lining colour, since
   you see them when it is open. Nothing may poke through the body closed, open (flap about 200 deg, tongue hanging straight down in the world), or in between (check 45, 90, 135 deg; the
   tongue may lift up to 60 deg away from the body on the way).
3. **Front reads muddled**: the two lid straps with the bar under the roll make a "pi" sign that lines up with nothing.
   Make the two straps ONE line each: over the roll, down the tongue, ending in a buckle or keeper on the bag, at the same x
   on the roll, the tongue and the body. Remove the loose dark 1 px dots at the pocket corners.
4. **Back panel is a blank dark slab.** Set down, players see it often. Give it a padded back: two or three simple soft pads
   and a leather frame, mid-dark brown, not near-black. New group `straps_rest` (child of `bag`): the shoulder straps lying slack
   against the back panel (max 1.5 units behind z = -4), shown only when the bag is set down.
5. **Worn shoulder straps end in mid-air on the chest.** Group `straps` (child of `bag`, shown only when worn). Rebuild them on the
   torso: in model units the player's torso is x -8..8, its front face at z = -12.6 (jacket) and its back face at z = -4.6, its top (the shoulder)
   at y = 23 for all three tiers. A padded strap 3 wide at x 4..7 (mirrored) goes from the top of the back panel up and over the shoulder, down the chest to about
   y 11, narrows into 1-2 wide webbing with a small buckle, turns outward at about y 8-9 to the torso's side (x just past 8.2) and runs back along the side to the bag.
   Thin: about 0.5 unit off the body (use inflate -0.25 on 1-unit cubes as now). All cubes unrotated. The front parts must all share one front plane, because the
   game stretches the group in z to fit armour.
6. **Iron parts are flat white cubes.** Give iron the vanilla iron ramp (iron block / iron ingot greys, light top-left), and make iron visible and useful: corner caps, the two back rails, the
   buckles, a lip on the tongue. Netherite the same way with vanilla netherite's dark warm greys, with a hint of the block's pattern, no purple cast. A player must tell the tiers apart from
   behind at 10 blocks: leather = plain, iron = grey metal corners/buckles, netherite = dark metal plates, red roll.
7. **Texture**: broad calm folds, 3-4 tones per material, light from the top left, a darker row under every overhang (roll, tongue, pocket lid) so parts
   separate; sides only one step darker than the front (the game adds its own shading; today the tops look far too bright and the undersides too dark). No noise, no dither, no single stray pixels, no gradients, binary alpha.
   Subtle stitches at most on the pocket edge. The bedroll's end spiral stays, clean.
8. Gaps: from the side the roll and the lid leave holes you can see through. The roll must rest on the lid or the body.

## Hard technical rules (the exporter and the dyeing depend on them)
- Files: `dev/art/polish2/{leather,iron,netherite}.bbmodel` (format modded_entity, box UV, texture embedded and also saved as `dev/art/polish2/<tier>.png`, 128x128), Aseprite sources in
  `dev/art/polish2/src/`. Use tools/Assets/bb.py for Blockbench (BLOCKBENCH.md, ASEPRITE.md, examples/INDEX.md in tools/Assets) and don't touch other open tabs.
- Outliner: root group `bag` (origin 0,0,0; every loose cube in it is static body) containing groups `flap` (containing group `tongue`), `straps`, `straps_rest`, `hook`, `lantern` (with `chain_low` > `lamp`) as in the start files.
  Bag front is +z, back panel's rear face stays exactly at z = -4, ground at y = 0. Lantern origins unchanged.
- Cubes unrotated except the existing chain planes. Fractional positions only through `inflate`, or whole/half unit positions with whole sizes.
- Dye: canvas (and only canvas) uses exactly these five colours, dark to light: 343d24 505c30 738144 8c984e a7b25f. The game swaps exactly these for the 16 dyes, so no other
  material may use them and canvas may use no other. All five must still be used in every tier.
- No z-fighting: `python3 -I ~/Tools/zfight/zfight.py <file>` must say clean, for the closed pose and also with the flap posed open.
- `python3 tools/Assets/texel.py`, at most ~36 colours per tier (`palette.py check` with the refs in `designs/final/work/check.sh`).
- Animations in every bbmodel (the user watches them in a 3D viewer): `open` (0.75 s, hold: straps let go and the tongue lifts first, the lid swings over to about 200 deg, lands on the back edge, small bounce, tongue whips over and settles hanging),
  `close` (0.6 s, once, starts from the open pose), `set_down` (0.6 s, once: lands, small squash and settle), and the existing lantern `walk`, `run`, `stop`. The bag itself never wiggles in walk/run/stop: only the lantern moves.

## How to work
At least three rounds: render each tier (front, back, side, three-quarter, top, open three-quarter, open back, worn straps view), compare with `before/` and with vanilla things next to it (bundle, lectern, barrel, chest),
write down what still looks off, fix it. Deliver a contact sheet `dev/art/polish2/contact.png` and `dev/art/polish2/CHANGES.md` with: per tier the hinge and tongue origins, the largest flap angle that is free of
clipping, and which checks passed. Write only inside `dev/art/polish2/`. Icons come later; don't do them now.
