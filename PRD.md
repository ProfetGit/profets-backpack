# Profet's Backpack — PRD

Status: draft (2026-12-18). Mod id `profets_backpack`, package `io.github.profetgit.profetsbackpack`. Tracker: `STATUS.md`.

## 1. Summary
Promise: a backpack that feels like a real bag, not a second chest screen.
The moment (5 s): you sprint and jump with the bag swinging, stop, set it on the grass, the flap flops open.
Edge: Traveler's Backpack (about 25M downloads) and Sophisticated Backpacks win on features. This wins on movement and on living in the world, with few clear gadgets.
Platforms: Fabric first, then NeoForge and Forge. Client and server both required. Minecraft 26.4, 1.21.1, 1.20.1.

## 2. Changes from the draft
- The draft said only "Profet's Backpack mod". Everything below comes from the user's choices and the calls in section 3.
- "Works with Curios" cannot cover Fabric (Curios does not exist there): Fabric uses Accessories or Trinkets instead.

## 3. Decisions
| Topic | Choice | Date |
|---|---|---|
| Kind | Living bag: swings, can be set down, flap opens | 2026-12-18 |
| Worn where | Own back slot, also works with Curios-style slots | 2026-12-18 |
| Storage | Three sizes plus gadgets | 2026-12-18 |
| Death | Drops as one bag with everything inside | 2026-12-18 |
| Loaders | Fabric, NeoForge, Forge; Curios, Accessories or Trinkets where they exist | 2026-12-18 |
| Gadgets in 1.0 | Magnet, Refill, Lantern hook, Bedroll | 2026-12-18 |

My calls, open to veto:
- Sizes: leather 1 row, iron 3 rows, netherite 6 rows. Gadget slots: 1, 2, 3 (one per gadget that exists; 4 until 2026-12-22).
- Gadgets are items dragged into gadget slots on the bag screen, and can be taken out again.
- Open key B. If Traveler's Lantern is installed (it uses B), the default is 0. Also a button in the inventory.
- Leather bags can be dyed in the 16 vanilla colours.
- A placed bag opens for anyone, like a chest. Server option `ownerOnly` (default off).
- Backpacks and shulker boxes cannot go inside a backpack, and a backpack cannot go into a shulker box or bundle.
- Magnet fills your inventory first, the bag second.

## 4. Pillars
- Alive: the bag reacts to walking, sprinting, jumping, landing and turning within 2 frames. Measured by a third-person clip and `wb img flicker` clean.
- Nothing is ever lost: 0 items lost or copied across death, rejoin, restart, hopper, explosion and two-player tests. Measured by item counts in scenes and `mp.py`.
- No manual: every gadget explains itself in two tooltip lines. Measured by a user verdict at the feel check.
- Light on the game: under 0.1 ms per tick per wearing player with all gadgets, under 0.3 ms per frame for 20 visible bags (guess, tune at M3).

## 5. Features (1.0)
### The bag (item)
- One per stack. Recipes: leather bag from leather, string and a chest; iron from the leather bag plus iron; netherite by smithing with a netherite ingot.
- Upgrading keeps contents, gadgets, name and colour.
- The dropped item never despawns and survives fire, lava, cactus and explosions.
- Recipes unlock in the recipe book when the player first holds leather.
- Creative copy copies the contents, as with shulker boxes.
### Wearing
- Right-click in the air puts it on the back slot; the slot is also shown in the inventory.
- Chestplate and elytra keep working. With an elytra the bag sits lower and does not cross the wings.
- Swing: a damped spring on three axes driven by the frame delta. The flap bounces on landing (guess, tune at M1).
- Sneaking, swimming, crawling, riding and sleeping have their own rest angle; no clipping through the torso.
- First person: the bag is not drawn. Invisibility hides it like armour.
- Curios, Accessories or Trinkets present: their back slot is used instead of our own, never both. Items move over on first join.
### Set down
- Sneak + open key with a worn bag places it on the block in front. Right-click with the item also places it.
- No room: the bag stays on your back and a message says why.
- It drops into place with a small squash and a leather thud; the flap opens while anyone is looking inside.
- Sneak + right-click with an empty hand puts it back on. Breaking it drops the bag with contents.
- Pistons do not move it, explosions do not break it, water flows around it, a lost support makes it drop as an item.
- Hoppers can insert and extract. Gadget slots are not reachable by hoppers.
### Screen
- Vanilla container look, 1, 3 or 6 rows, gadget slots on a side tab.
- Shift-click moves both ways. Refused items (bags, shulker boxes) shake the slot.
- The screen closes if the bag is moved, broken or more than 8 blocks away.
### Magnet
- Pulls item drops within 5 blocks (guess, tune at M3). Toggle on the screen.
- Respects pickup delay. Ignores items another player threw in the last 10 s and items you dropped until you walk away.
- Stops when inventory and bag are full. No pull for spectators, or through claim protection.
### Refill
- When a held hotbar or offhand stack runs out (placed, eaten, broken tool), the same item comes from the bag next tick.
- Exact same item and components first. Never triggers on dropping (Q) or moving a stack by hand.
### Lantern hook
- Takes a lantern or soul lantern. It hangs from the bag, swings, and lights the way.
- Light method and model copied from Traveler's Lantern. Underwater it goes dark.
- With Traveler's Lantern installed, both can be used; only one light source is added.
### Bedroll
- Rolled on top of the bag. Right-click the roll on a set-down bag: it rolls out on the ground beside the bag and you sleep in it (1.9.0).
- Never changes your spawn point. Counts for the multiplayer sleep percentage.
- Same rules as a bed for night, thunder and monsters. In the Nether and End it refuses with a message; nothing explodes.

## 6. Controls
| Input | Context | Action |
|---|---|---|
| B (0 with Traveler's Lantern) | world, bag worn | open the bag |
| Sneak + that key | world, bag worn | set the bag down |
| Right-click | item in hand, air | wear it |
| Right-click | item in hand, on a block | place it |
| Right-click | placed bag | open |
| Sneak + right-click, empty hand | placed bag | put it back on |
All keys are rebindable and do nothing while typing. Controlify sees them as normal key bindings.

## 7. Multiplayer and security
- The server owns contents, slots and gadgets. The client sends only "open", "set down", "toggle magnet".
- Every request checks ownership, reach and state; a refused one resyncs the client.
- Other players see the worn bag, its colour, size, lantern and swing (swing is computed on each client).
- Two players in one placed bag see the same live contents.
- Server config: magnet range, magnet on or off, `ownerOnly`. Synced to clients.

## 8. Data and persistence
- Contents and gadgets are data components on the bag item. A placed bag stores that item stack in its block entity.
- 1.20.1 has no components: the same data is stored as item NBT.
- The worn bag is saved with the player. It survives rejoin, restart, dimension change and `/reload`.
- Death: drops as one bag. With keepInventory it stays worn. Death in the void: it stays worn so it is not lost.
- Curse of Vanishing does not apply to the bag.
- A stored item from a removed mod is kept as raw data and returns when the mod does.
- Removing this mod removes the bags and their contents from the world. The store page says to empty bags first.
- Config is versioned; unknown keys are kept, missing ones get defaults.

## 9. Compatibility
| Mod | Expected | Checked by | Milestone |
|---|---|---|---|
| Sodium + Iris | bag renders and shades correctly | test scenes (on by default) | M1 |
| Fresh Animations Player, EMF, Punchy, Skin Layers 3D | bag follows the torso | addon clip | M2 |
| Traveler's Lantern | no key clash, no double light | scene | M4 |
| Tidy Pockets | sort works on the bag screen | scene | M2 |
| Accessories / Trinkets (Fabric) | back slot used | scene, only where a build exists | M2 |
| Curios (NeoForge, Forge) | back slot used, no duplication on death | scene + `mp.py` | M5 |

## 10. Performance
Budgets as in Pillars. Magnet scans once every 4 ticks. Bag meshes are cached per size and colour. Measured in a scene with 20 wearing players or armour-stand copies.

## 11. Technical design
- Template: `mods/HotAirBalloons` for server and client test setup, `mods/BeltLantern` for the extra slot, the accessory adapters and the lantern, `mods/TidyPockets` for the multi-loader Stonecutter layout.
- Parts: item, block + block entity, menu + screen, player slot, client swing model and renderer layer, gadget logic on the server tick.
- Slot adapters live behind one interface so common code never names Curios, Accessories or Trinkets.
- Guessed numbers live in `config/profets_backpack.json`, re-read while the game runs.
- Fabric 26.4 first. Check the scaffold's version and move it to 26.4 at M0.

## 12. Risks and spikes
| Risk | Spike | Milestone | Fallback |
|---|---|---|---|
| Swing looks rubbery or clips the body | spring model on a placeholder bag, clip from three sides | M1 | stiffer, flap-only motion |
| Item lost or copied between slot, block and ground | count-checked move tests | M1 | block actions until the move is atomic |
| Accessory mods missing for a version | check builds | M2, M5 | own slot only there |
| 1.20.1 differs a lot (no components) | compile early | M5 | 1.20.1 follows one release later |

## 13. Milestones
Each milestone: build green, version bump, installed in the test client, committed.

| | Milestone | Exit check |
|---|---|---|
| M0 | Scaffold on 26.4 Fabric | builds; `mt.py ProfetsBackpack quick` boots |
| M1 | Spike: leather bag worn and swinging, set down, flap, 9-slot screen, pick up | scenes `wear`, `place`, `death`: item counts equal before and after; clips pass `wb img flicker`; user says the swing is good |
| M2 | Three sizes, dye, upgrades, hoppers, Fabric accessory slot | scene `storage` plus `mp.py` with two clients PASS |
| M3 | Magnet and Refill, gadget slots | scenes `magnet`, `refill`; tick cost under budget |
| M4 | Lantern hook and Bedroll | scenes `lantern`, `bedroll` (spawn point unchanged asserted); user verdict on a night clip |
| M5 | NeoForge, Forge, Curios; 1.21.1 and 1.20.1 | `release.py test ProfetsBackpack` PASS; `mp.py` Curios death case copies nothing |
| M6 | Art pass, sounds, screen polish, release kit | critic PASS; user approves stills and sounds |

**Stop/go at M1:** go if the user says the worn bag feels alive and nothing was lost or copied. If the swing is rejected twice, switch to a still bag with only flap and set-down motion and ask the user before building more.

Feel check (M1, about 3 minutes):
1. Get a leather backpack and right-click to wear it.
2. Sprint, jump, drop 3 blocks, spin around in third person: does it feel heavy and alive?
3. Set it on grass: does the landing and the flap look good?
4. Open it, put things in, pick it up, die, fetch it: all there?
Tunables: stiffness, damping, bounce (change without restart).

## 14. Release
CurseForge only, after M6 and the user's OK. Icon, banner, description with feature clips, AI disclosure, Ko-fi and BisectHosting. Name "Profet's Backpack" (the user's choice); slug to be checked at release.

## 15. Roadmap
- 1.1: more gadgets (crafting flap, auto-feed, tool roll), filters for the magnet.
- 1.2: bags on armour stands and saddled mounts.

## 16. Cut
Fluid tanks, energy, shared conduits, built-in recipe browser, mob bags, backpack quests and skins. They are the giants' ground and do not serve the promise.

## 17. Prior art
Checked 2026-12-18 by web search.
- Traveler's Backpack: about 25M (Fabric listing); placeable, upgrades, tanks, Trinkets.
- Inmis: about 15M; simple tiered bags.
- Sophisticated Backpacks: most cited leader; deep upgrades.
- Fabricated Backpacks: about 13K, 26.3; many upgrades.
- Backpacked: cosmetic skins through quests.
- Player's Backpack: placed bag with moving hoses; closest on motion.
Gap: none found that makes body-reactive movement the point.

## 18. Coverage
| Dimension | Answered in |
|---|---|
| Sides | 1, 7 |
| Multiplayer | 7 |
| Persistence | 8 |
| Data safety | 4, 5, 8 |
| Uninstall | 8 |
| Updates | 8 |
| Config | 7, 11 |
| Performance | 4, 10 |
| Compatibility | 9 |
| Versions | 1, 13 |
| Controls | 6 |
| Discoverability | 5: recipe unlock and tooltips |
| Accessibility | subtitles for bag sounds; shape and text, not colour alone, show magnet on or off; option to reduce swing |
| Localisation | all text in lang files |
| Game modes | creative copies contents; adventure can wear and open but not place; spectator cannot interact |
| Dimensions | bedroll refuses in Nether and End; everything else works; void death keeps the bag |
| Command bypass | `/give`, `/clone`, `/setblock` handle the bag like a shulker box |

## 19. Open questions
- Name of the slot when no accessory mod is present: default "Back".
- Should the set-down bag be openable by hoppers on servers by default? Default yes.
