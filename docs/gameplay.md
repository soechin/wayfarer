# Gameplay

What ordinary players do in Minecraft, and which of it the AI can do so far. It is sorted by what a player wants to do and not by tool, so that what is missing shows as well.

- It is a map and not a plan: a line without a tool says that Minecraft has this, not that it will be built. [AGENTS.md](../AGENTS.md#what-comes-next) says how the next feature is chosen.
- How something works, and where its exact limits are, stands on the page of the [tool](tools/README.md). Here is only what a player would miss.

| Mark | Meaning |
|---|---|
| ✅ | The tools do it from beginning to end |
| 🟡 | They do a part of it, or only step by step; the note says what is missing |
| ⬜ | No tool does it |
| 🚫 | A tool refuses it on purpose, as a safety rule |

A mark goes by what the tools can do. It does not say that an AI has already done it in a playthrough.

## The way to the dragon

The stages of a world that begins from nothing, and the first thing in each that a player would miss.

| Stage | What it takes | | First thing missing |
|---|---|---|---|
| Wood and stone | Tools, a shelter, a bed | ✅ | |
| Home | A house, food that grows again, chests | ✅ | |
| Iron | Iron tools, armor, a shield, a bucket | ✅ | |
| Diamonds | A way down, diamonds, obsidian | ✅ | |
| Enchanting | A table with bookshelves, an anvil | ✅ | |
| Nether | A portal, the way there and back | ✅ | |
| Eyes of ender | Blaze rods and ender pearls | ✅ | |
| Stronghold | The way there, the end portal | ✅ | |
| Dragon | End crystals, the ender dragon | ✅ | |
| After the dragon | The outer islands, end cities, elytra | ⬜ | End gateways, and flying |

## Moving

| What a player does | | With | Note |
|---|---|---|---|
| Walk, sprint, jump, climb walls of up to 3 blocks | ✅ | [goto](tools/goto.md) | |
| Put out fire that is in the way | ✅ | [goto](tools/goto.md#fires), [make_path](tools/make_path.md), [break_block](tools/break_block.md) | |
| Go through doors, gates and trapdoors | ✅ | [goto](tools/goto.md), [switch_block](tools/switch_block.md) | |
| Get through rock, up cliffs, over gaps and lava | ✅ | [make_path](tools/make_path.md) | |
| Cross a river or a sea | ✅ | [sail](tools/sail.md), [make_path](tools/make_path.md) | `make_path` builds a bridge. The player swims only to get ashore or after their boat |
| Dive, and work under water | ⬜ | | |
| Climb ladders, vines and scaffolding | ✅ | [goto](tools/goto.md#ladders-vines-and-scaffolding) | |
| Go by boat | ✅ | [sail](tools/sail.md) | Not on ice or flowing water. Onto banks at most one block higher than the water, and from those the boat stays behind |
| Ride a horse, a strider and the like | ⬜ | | |
| Go by minecart | ⬜ | | [place_block](tools/place_block.md) lays the rails |
| Glide with an elytra | ⬜ | | [equip](tools/equip.md) puts it on |
| Throw an ender pearl to get somewhere | ⬜ | | |
| Find a biome or a structure | 🟡 | [find_blocks](tools/find_blocks.md), [find_mobs](tools/find_mobs.md) | They look 64 and 128 blocks far. Only for [strongholds](tools/use.md#finding-a-stronghold) is there a way to find them from farther away |
| Find the way back | ✅ | [find_places](tools/find_places.md), [write_note](tools/write_note.md), [read_notes](tools/read_notes.md) | |
| Use a map or a compass | ⬜ | | [get_status](tools/get_status.md) tells the position |

## Digging and placing

| What a player does | | With | Note |
|---|---|---|---|
| Break a block | ✅ | [break_block](tools/break_block.md) | |
| Mine a vein, fell a tree, gather stone, sand or dirt | ✅ | [mine](tools/mine.md) | |
| Choose the tool, such as one with Fortune or Silk Touch | ✅ | [break_block](tools/break_block.md#a-tool-that-the-ai-chooses), [mine](tools/mine.md#the-tool) | |
| Make the ground flat, hollow out a room | ✅ | [level_ground](tools/level_ground.md) | |
| Place a block, and choose how it stands | ✅ | [place_block](tools/place_block.md) | A chest beside a single one becomes one large chest with it |
| Take and pour water, make obsidian | ✅ | [use](tools/use.md) | |
| Pour lava anywhere, light a fire that spreads | 🚫 | [use](tools/use.md#where-lava-may-be-poured) | |
| Light campfires and candles | ✅ | [use](tools/use.md#campfires-and-candles) | |
| Light tnt | ⬜ | | |
| Strip logs, make paths, wax copper and scrape it | ✅ | [use](tools/use.md) | |
| Brush suspicious sand and gravel | ⬜ | | |

## Making things

| What a player does | | With | Note |
|---|---|---|---|
| Craft from the recipe book | ✅ | [craft](tools/craft.md) | |
| Craft what the recipe book does not have | ⬜ | | Firework stars, rockets with a star, copies of banners and books, dyed leather armor |
| Smelt and cook in all kinds of furnaces | ✅ | [smelt](tools/smelt.md) | |
| Cook on a campfire | ✅ | [use](tools/use.md#cooking-on-a-campfire) | |
| Cut stone | ✅ | [cut_stone](tools/cut_stone.md) | |
| Make netherite gear, put trims on armor | ✅ | [smith](tools/smith.md) | |
| Enchant, repair, join, give a name, take enchantments off | ✅ | [enchant](tools/enchant.md), [anvil](tools/anvil.md), [grindstone](tools/grindstone.md) | |
| Repair with experience, by the mending enchantment | ✅ | [By themselves](tools/README.md#repairing-with-experience) | |
| Brew potions, fill bottles with water | ✅ | [brew](tools/brew.md), [use](tools/use.md) | |
| Make bone meal in a composter | ✅ | [use](tools/use.md#making-bone-meal) | |
| Use a loom or a cartography table | ⬜ | | |

## Farming and animals

| What a player does | | With | Note |
|---|---|---|---|
| Till, plant and harvest a field | ✅ | [farm](tools/farm.md); [use](tools/use.md), [place_block](tools/place_block.md#planting) and [break_block](tools/break_block.md) for a single block | `farm` looks after wheat, carrots, potatoes, beetroots and nether wart, and clears wild grass away where it plants. Everything else that grows takes one call per block |
| Make crops and trees grow with bone meal | ✅ | [use](tools/use.md#growing-with-bone-meal) | |
| Plant trees again | ✅ | [place_block](tools/place_block.md#planting) | |
| Hunt animals | ✅ | [attack](tools/attack.md#hunting) | |
| Shear, milk and breed animals | ✅ | [use](tools/use.md#on-an-animal) | |
| Lead animals into a pen, with food or on a lead | 🟡 | [pen_animal](tools/pen_animal.md) | Only on a lead, one at a time, and none that is wider than a gate, such as a horse |
| Tame wolves, cats and parrots | ✅ | [use](tools/use.md#taming) | |
| Tame horses and the like | ⬜ | | |
| Have a tame wolf, cat or parrot sit down or get up | ✅ | [order_pet](tools/order_pet.md) | |
| Heal a tame wolf or cat with food | ✅ | [use](tools/use.md#healing-a-pet) | |
| Take honey and honeycomb | ✅ | [use](tools/use.md#honey-and-honeycomb) | |
| Fish | ✅ | [fish](tools/fish.md) | |

## Building

| What a player does | | With | Note |
|---|---|---|---|
| Build a house of one's own design, with furniture | ✅ | [build](tools/build.md) | |
| Keep a design to build it again | ✅ | [write_design](tools/write_design.md), [build_design](tools/build_design.md) | |
| Build from a plan that somebody has made | ✅ | [read_design](tools/read_design.md), [build_design](tools/build_design.md) | |
| Take a building down | ✅ | [tear_down](tools/tear_down.md) | |
| Light up a place so that no monsters appear | ✅ | [find_dark_places](tools/find_dark_places.md), [place_block](tools/place_block.md), [build](tools/build.md) | `mine`, `make_path` and `level_ground` put up torches by themselves |
| Write on signs | ✅ | [write_text](tools/write_text.md) | |
| Dye signs, make them glow | ⬜ | | |
| Hang up item frames and paintings, put up armor stands | ⬜ | | |
| Put a flower into a pot, a record into a jukebox | ⬜ | | |
| Set a beacon | ⬜ | | |

## Items and chests

| What a player does | | With | Note |
|---|---|---|---|
| Wear armor and a shield | ✅ | [equip](tools/equip.md) | |
| Hold something else in the off hand, such as a totem | ✅ | [equip](tools/equip.md#the-off-hand) | |
| Pick up what lies around, also after dying | ✅ | [get_surroundings](tools/get_surroundings.md#drops), [goto](tools/goto.md), [respawn](tools/respawn.md) | |
| Throw things away or to somebody | ✅ | [drop](tools/drop.md) | |
| Use chests, barrels, shulker boxes and ender chests | ✅ | [chest](tools/chest.md) | |
| Remember what is in which chest | ✅ | [find_places](tools/find_places.md) | As it was when the player closed it |
| Carry a shulker box around as a chest | 🟡 | [place_block](tools/place_block.md), [chest](tools/chest.md), [break_block](tools/break_block.md) | What is in it shows only when it stands somewhere |
| Use hoppers, dispensers, droppers and crafters | ⬜ | | |
| Use a bundle | ⬜ | | |

## Fighting and staying alive

| What a player does | | With | Note |
|---|---|---|---|
| Fight with a sword or an axe and a shield | ✅ | [attack](tools/attack.md), and [by themselves](tools/README.md#fighting-back) when a mob attacks | |
| Shoot with a bow | ✅ | [attack](tools/attack.md#the-bow), [shoot](tools/shoot.md) | At mobs only where there is no way to them |
| Shoot with a crossbow, throw a trident | ⬜ | | |
| Throw splash potions, snowballs and eggs | ⬜ | | |
| Get away from a fight that is lost | ✅ | [attack](tools/attack.md#when-the-fight-would-kill-the-player) | |
| Dodge arrows, or stop them with a shield | ✅ | [By themselves](tools/README.md#dodging) | |
| Hit fireballs back | ✅ | [By themselves](tools/README.md#fireballs) | |
| Land in water after a deep fall | ✅ | [By themselves](tools/README.md#falls) | |
| Get out of lava, and put out the fire | ✅ | [By themselves](tools/README.md#out-of-lava) | |
| Stay at the surface of water | ✅ | [By themselves](tools/README.md#in-water) | |
| Eat, drink milk and potions | ✅ | [eat](tools/eat.md) | |
| Eat what harms | 🚫 | [eat](tools/eat.md) | |
| Sleep, and come back to life at the bed | ✅ | [sleep](tools/sleep.md), [respawn](tools/respawn.md) | |
| Sleep through the night together with others | ✅ | [sleep](tools/sleep.md) | The AI hears when one goes to bed, and waits for the others in bed |
| Fight the wither, a warden, an elder guardian or a raid | 🟡 | [attack](tools/attack.md) | Only what holds for every mob: it fights by hand, shoots with a bow where there is no way to it, and refuses a fight that would likely kill the player |
| Shoot end crystals | ✅ | [shoot](tools/shoot.md) | |
| Climb up to end crystals and let them explode by hand | ✅ | [attack](tools/attack.md#end-crystals) | |
| Fight the ender dragon | ✅ | [attack](tools/attack.md#the-ender-dragon) | Its end crystals come first |
| Get out of the way of the ender dragon | ✅ | [By themselves](tools/README.md#a-dragon-that-flies-at-the-player) | |
| Get out of dragon's breath and walk around it | ✅ | [By themselves](tools/README.md#dragons-breath) | |
| Keep from looking calm endermen in the eyes | ✅ | [By themselves](tools/README.md#calm-endermen) | |
| Attack players, villagers, golems and tame animals | 🚫 | [attack](tools/attack.md#what-it-does-not-hit) | |

## Redstone

| What a player does | | With | Note |
|---|---|---|---|
| Use doors, levers and buttons | ✅ | [switch_block](tools/switch_block.md) | |
| Lay redstone, place pistons, observers and the like | ✅ | [place_block](tools/place_block.md), [build](tools/build.md) | |
| Set repeaters, comparators and daylight detectors | ✅ | [switch_block](tools/switch_block.md) | |
| Tune note blocks | ⬜ | | |
| Look whether a machine works | 🟡 | [inspect_area](tools/inspect_area.md) | It tells the states of blocks at one moment, but not what is in a hopper or dispenser |

## Nether, End and structures

| What a player does | | With | Note |
|---|---|---|---|
| Build, light and use a nether portal | ✅ | [build](tools/build.md), [use](tools/use.md#lighting-a-nether-portal), [enter_portal](tools/enter_portal.md) | |
| Barter with piglins | ✅ | [barter](tools/barter.md) | |
| Find a fortress, and get blaze rods and nether wart | 🟡 | [find_blocks](tools/find_blocks.md), [find_mobs](tools/find_mobs.md), [attack](tools/attack.md) | It takes a bow and arrows for a blaze to which there is no way, such as one in the air |
| Use a respawn anchor | ⬜ | | |
| Find a stronghold, open the end portal and go through | ✅ | [use](tools/use.md#finding-a-stronghold), [enter_portal](tools/enter_portal.md#getting-to-the-end-portal) | |
| Go through an end gateway | ⬜ | | |
| Open vaults in trial chambers | ⬜ | | |
| Sneak past a warden in an ancient city | ⬜ | | [goto](tools/goto.md#blocks) keeps off sculk sensors and shriekers, but does not sneak |
| Explore ocean monuments and wrecks | ⬜ | | Diving |

## Villagers and other players

| What a player does | | With | Note |
|---|---|---|---|
| Trade with villagers and wandering traders | ✅ | [trade](tools/trade.md) | |
| Cure a zombie villager | ⬜ | | |
| Read signs and books, write books | ✅ | [read_text](tools/read_text.md), [write_text](tools/write_text.md) | |
| Read and write in the chat | ✅ | [say](tools/say.md) | To all players only, not to one alone |
| See where other players are | ✅ | [get_surroundings](tools/get_surroundings.md#players) | Very far away only the direction |
| Notice what happens to other players | ✅ | [Events](tools/README.md#when-something-happens-to-another-player) | Who goes to bed, is attacked near by, dies, comes and leaves. An attack only within 32 blocks |
| Help another player in a fight | ✅ | [attack](tools/attack.md) | |
| Give something to another player | ✅ | [drop](tools/drop.md) | |
| Follow another player | 🟡 | [goto](tools/goto.md) | To where they stood a moment ago, again and again |

## Knowing what is going on

| What a player does | | With | Note |
|---|---|---|---|
| Know one's health, food, effects and items | ✅ | [get_status](tools/get_status.md) | |
| Look around, know the time and the weather | ✅ | [get_surroundings](tools/get_surroundings.md), [inspect_area](tools/inspect_area.md) | |
| Notice what happens meanwhile | ✅ | [Events](tools/README.md#events) | |
| Hear mobs, water and lava | ⬜ | | |
| See how something looks, such as a finished house | ✅ | [take_picture](tools/take_picture.md) | From the eyes or from above |
| See the advancements | ⬜ | | |

## Creative mode

| What a player does | | With | Note |
|---|---|---|---|
| Take any block | ✅ | [By themselves](tools/README.md#blocks-in-creative-mode) | |
| Take other items, such as a bucket of water | ⬜ | | |
| Build with commands | ✅ | [build](tools/build.md#with-commands) | |
| Fly | ⬜ | | |
