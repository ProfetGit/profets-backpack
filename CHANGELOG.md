# Changelog

## 1.15.10
For Minecraft 26.4.1, 1.21.1 and 1.20.1.
- Fixed the game not starting with Decocraft, Sodium and Iris installed together with this mod.
- If another mod clashes with the lantern light, the game now starts anyway and the lantern lights the way with light blocks. Before, that did not work with Iris installed.

## 1.15.3.1
For Minecraft 26.3: 1.15.3 with only the two fixes of 1.15.10.

## 1.15.9
For Minecraft 26.4.1, 1.21.1 and 1.20.1.
- The lantern on your backpack swings like a real one. It hangs from the bag as you see it, falls behind when you set off, runs on when you stop, flies out when you whip round, twists on its chain, bumps off the bag, jolts when you land, and settles by itself.
- It follows mods that animate your body, such as Punchy Moves, and moves out of the way of your swinging arm.
- It streams behind you while you swim, and hangs clear of the wings when you fly with an elytra.
- The lantern settings in `config/profets_backpack.json` have new names: `lanternAmount`, `lanternSpeed` and `lanternSettle`. 1 is the normal feel.

## 1.15.7
For Minecraft 26.4.1, 1.21.1 and 1.20.1.
- On Fabric 1.21.1 and newer, update the game and the server together. With only one of them updated, a worn backpack does not show and cannot be opened.
- Fixed "Invalid player data" locking players out of Fabric servers that run Polymer.
- A set-down backpack can now be taken up with sneak and right-click while you hold a shield, torch or anything else in your other hand (your main hand has to be empty).
- If another mod stops the backpack from being drawn, you now get a missing or half-drawn bag and a line in the log, instead of an empty inventory screen or a crash.
- With a first-person body mod, such as First-person Model, setting the backpack down and taking it up no longer shows a second bag and pair of arms.

## 1.15.3
- New server setting: one backpack per player. Set `oneBackpack` to true in `config/profets_backpack_server.json` and a player in survival or adventure can only have one, on the back or in the inventory. A second one stays on the ground, or drops at your feet with everything still inside. Off unless you turn it on.
- With Punchy, your hand now holds a backpack at its side in first person, big enough to see all of it, with the lantern clear of your hand and swinging as you move and look around. It also has its own motions for drawing, using and holding it, and it stays in your hand while you sprint (needs Punchy 3.2 or newer). Tried on Minecraft 26.3 with Fabric.
- Sorting a backpack with Tidy Pockets no longer pulls the lantern, the tool, the gadgets or the crafting grid out of their slots, and its other buttons leave them alone too. With Deep Pockets, stacks over the normal size stay where they are and the rest is sorted.
- Just Enough Items: looking up the backpack now shows how to craft it straight away, instead of pages of dye recipes first. Each dyed leather backpack shows its own dye recipe.
- On Minecraft 26.3 and newer, the iron backpack recipe in JEI and the recipe book now shows all 8 iron ingots. Before, it showed one.
- Fixed a crash on NeoForge and Forge in big modpacks: when another mod failed while loading, the game crashed with an error naming this mod's tool swap key. Now you get to see the loading error from the mod that actually failed.
- Checked with LambDynamicLights on Fabric (26.4, 26.3, 1.21.1 and 1.20.1): the lantern lights the way as before, and the light is not doubled.

## 1.14.2
- New: setting your backpack down and taking it back up is animated, seen through your own eyes and from outside. The bag swings off your shoulder into your hands and lands with a little thump and dust; a pull on the straps sits it back on your back. Far spots get a toss. On Minecraft 26.3 and newer. To switch it off, set `moves` to false in the config.
- Right-clicking a backpack you just set down now opens it, even if you are still sneaking, instead of putting it back on. Let go of sneak and sneak again to pick it up.
- A backpack with a bedroll now opens when you click its top and you cannot sleep there, such as in daytime.
- The leather backpack recipe is in your recipe book from the moment you join, so you can see how to craft it. Before, it only showed up after you picked up leather.
- The block you mine no longer turns black in the light of your backpack's lantern when Snappy Blocks is installed, with or without Sodium Dynamic Lights.
- Crumbs of a block that end up inside a wall are no longer black.
- Create's cogs and shafts take the lantern's light as you walk past, and lose it when you leave.
- Works with Colorful Lighting on 1.20.1, and next to Traveler's Lantern.
- Where the light is drawn with light blocks, such as with some shader packs, it no longer goes out on ladders, in vines and in tight caves, or for a moment after you land (26.3).

## 1.13.0
- Now also for Minecraft 26.3, 1.21.1 and 1.20.1, and for NeoForge and Forge (26.4, 26.3, 1.21.1, 1.20.1), with the same smooth lantern light everywhere.
- The backpack goes in the back slot of Trinkets (Fabric, and NeoForge on 26.3 and 26.4) or Curios (NeoForge, and Forge on 1.20.1) when one of them is installed.
- Just Enough Items fills the backpack's crafting grid on every version it exists for.
- Abandoned camps and the lost backpacks in them are not in 1.21.1 and 1.20.1, because the game has no camps there.

## 1.11.1
First public release.
- Backpacks in leather, iron and netherite, in all 16 dyes. Wear one on your back, set it down like a chest or hang it on an armour stand. Upgrades keep your items.
- Hang a lantern on it: it swings as you move and lights the way, on your back and in your hand.
- Strap a tool to the side and press V to swap it with the one in your hand.
- Gadgets: Magnet, Refill, Crafting, Snack, Void, Deep Pockets and Bedroll. A netherite backpack fits them all.
- When your inventory is full, things you walk over go into the backpack you wear.
- When you die it drops as one bag with everything inside.
- Works with Trinkets and Just Enough Items, both optional.

## 1.11.0
- New Snack Gadget: feeds you plain food from the backpack when you are hungry. It wastes nothing and leaves golden apples, stews with effects and bad food alone.

## 1.10.1
- The lantern on a backpack in your hand swings as you move and lights the way, like the one on your back.
- Walking swings the lantern back and forth instead of holding it at one angle.

## 1.10.0
- When your inventory is full, things you walk over go into the backpack you wear. No magnet needed.

## 1.9.2
- The lantern hangs from a real iron chain of solid links. The old flat one flickered when it swung.
- Asleep in the bedroll, arms and sleeves no longer poke through the cover when you also use animation or 3D skin mods.

## 1.9.1
- The netherite backpack's bedroll is red on the ground too, like the roll on the bag.
- With shaders, a backpack on the ground no longer looks washed out by its own lantern.

## 1.9.0
- The bedroll rolls out on the ground beside the backpack and you lie in it, under the cover, with your head against the bag. It rolls itself up when you wake. It needs two free blocks next to the bag.
- Sneak and right-click the ground with empty hands to set the backpack down, the same way you pick it up. Servers can turn this off with `sneakSetDown` in `config/profets_backpack_server.json`.

## 1.8.1
- Just Enough Items: the plus button on a crafting recipe fills the crafting grid in your backpack, shift-click fills it with full stacks. It takes from your inventory and from the backpack. Needs the Crafting Gadget.
- The item list of Just Enough Items keeps clear of the backpack's side tabs.

## 1.8.0
- Choose what the magnet picks up: list up to nine items on the bag screen, and switch between "only these" and "all but these".
- Deep Pockets, a new gadget: stacks in the bag grow to four times their normal size.
- Void Gadget: list what you have too much of. Once you carry a full stack, picking up more of it deletes the extra. Nothing you already carry is touched.
- Crafting Gadget: a crafting grid inside the bag.
- Press V to swap the tool in your hand with the one strapped to the bag.
- Iron backpacks have three gadget slots now, netherite six.
- Works with other mods: with Trinkets the backpack sits in its back slot, pipes can fill and empty a backpack on the ground, and tools and lanterns from other mods fit on the bag.
- For modpack makers: rows per backpack, stack size, gadgets on or off and banned items, in `config/profets_backpack_server.json`.

## 1.7.0
- A backpack in your hand, dropped on the ground or in an item frame is the real 3D backpack, with its colour, lantern and strapped tool. The inventory keeps the flat icon.

## 1.6.0
- Hang a backpack on an armour stand: right-click the stand with the backpack in your hand. It keeps its lantern light and strapped tool, and fits over armour.
- Take it back with an empty hand from behind, or sneak and right-click to move it straight between the stand and your back.

## 1.5.0
- Tame cats nap on a backpack that stands on the ground while you are near. Open the bag and the cat hops off.
- Parrots ride on the backpack instead of your shoulders, and hold on when you jump.

## 1.4.0
- Open a backpack that stands on the ground and the first few things inside poke out of the top.

## 1.3.1
- The strapped tool hangs by its head, from a strap right under it, and sits closer to the bag.

## 1.3.0
- Strap a tool to the side of your backpack: a new slot under the lantern takes a pickaxe, axe, shovel, hoe, sword, spear, bow, crossbow, trident, mace, fishing rod or brush. Everyone sees it, on your back and on the ground.

## 1.2.0
- Lost backpacks: about half of the abandoned camps out in the world have a backpack by the campfire, with travel supplies inside. Wear it and it is yours. Only in land nobody has visited yet.

## 1.1.3
- Backpacks are 30% bigger, on your back and on the ground.

## 1.1.2
- The lantern on your back swings calmly when you run, turn, jump and stop. It no longer whips around or jumps when you open your inventory.
- Lantern light glides with you instead of stepping from block to block, and walls stop it. The graphics card draws it, so moving no longer makes the game rebuild the ground around you.
- With a shader pack that lights held items, your lantern lights the ground just as smoothly.

## 1.1.1
- Every gadget slot now has a use: the netherite backpack has three, one for each gadget. A gadget in the old fourth slot moves to a free one.
- Hover an empty slot to see what goes in it and what it does.

## 1.1.0
- The backpack has a real slot in your inventory, above the shield slot. Drag a bag in or out, shift-click to wear it or take it off, or use the number keys. Right-click it to open the bag. It is in the creative inventory too.
- New bag screen: one slim tab with the lantern and gadget slots. Empty slots show an outline of what goes in them.
- The magnet switch is now a small button: red when on, grey when off.

## 1.0.1
- All three backpacks redrawn: a proper open bag with a lining and things inside, a padded back, shoulder straps that run under your arms, and calmer iron and netherite fittings.
- The lid now swings open and shut with weight, and a bigger bag has a heavier lid. Setting a bag down lands softer.
- The lantern swings calmly and no longer flies up when you stop.
- New item icons that match the bags, and dye colours closer to the game's own.

## 1.0.0 — 2026-12-21
First release.
- Three backpacks: leather (1 row), iron (3 rows) and netherite (6 rows). Upgrading keeps everything inside. Iron is a leather bag plus 8 iron ingots; netherite is a smithing upgrade.
- Wear it on your back, set it down on the ground, pick it back up. A set-down bag opens like a chest and its flap flops open while you look inside. It drops as one bag with everything in it when you die.
- Dye it in any of the 16 colours; only the canvas changes. Wash the colour off in a cauldron.
- A lantern slot on the bag screen hangs a lantern from your bag. It swings loosely as you move, lights the way (dark under water) and keeps glowing when the bag is set down.
- Gadget slots (1, 2 and 4): Magnet pulls dropped items to you, Refill puts the same item back in your hand when a stack runs out, Bedroll lets you sleep on a set-down bag without changing your spawn point.
- Hoppers can fill and empty a set-down bag. An inventory button puts the bag on, takes it off and opens it.
- Server options: magnet range, magnet on or off, owner-only set-down bags.
