# Profet’s Backpack · final polish

Start with the three-quarter views and the small previews in [contact.png](contact.png). Compare [the originals](work/before.png), [silhouettes](work/final_silhouettes.png) and [icons](work/icons.png). The icon strip shows the new trio, the previous trio, a green bundle and leather.

## Two atlas passes and a final icon pass

- **Leather** — The small pocket had alternating bright stitches and the roll ends had dark stripes. Grouped the stitches into a fold, softened the stripes and changed the brass-coloured stud and compass to muted grey. The icon now picks up the cream roll and grey stud.
- **Iron** — The two rails and feet caught light on the same side of each piece. Mirrored the highlights, grouped the pouch shading and kept the brightest icon pixels inside the rim.
- **Netherite** — Mirrored the plates, simplified the pocket and removed a stray dark paper pixel on the chart case. Two parchment tones keep the lantern atlas within 36 colours. The icon now has the red roll and a netherite stud in place of gold.
- **All six** — Replaced diagonal speckling with broader folds, matched the lid straps and shaded the handle and back panel. The separate lantern PNGs had stale attachment pixels. Re-exported from the approved embedded textures and verified the vanilla lamp and crossed chain against 26.4.

## Checks

| Tier | Bag zfight | Lantern zfight | Dye pixels retained per atlas |
| --- | --- | --- | ---: |
| Leather | clean | clean | 1,784 |
| Iron | clean | clean | 2,240 |
| Netherite | clean | clean | 3,224 |

[Check output](checks.txt) covers all six models and nine PNGs. Texel density passed at one pixel per model unit before 0.5× rendering. Palette, mirrored pairs and icons passed. The five dye colours occupy exactly the original canvas area. Each pair shares the same bag geometry and pixels. All groups, pivots, inflates and animation keys match the supplied models.

Blockbench previews show the placed bag, straps on the back view, a 32 px preview and the 16 px icon at 1× and 5×. The z-fighting scan covers the rest pose. The lead still needs to wire the assets and verify wear, placement, dyes, opening and lantern swing in game.
