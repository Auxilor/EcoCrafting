---
title: "How to Make a Recipe"
sidebar_position: 1
---

A **recipe** is a custom way to make an item at a vanilla workstation, from the crafting table to villager trades. Each recipe is one config file that sets the ingredients, the output, and optional prices, limits, locks and effects. This page covers making one from scratch.

## Quick start

1. Open the `recipes/<workstation>/` folder for the workstation you want, e.g. `recipes/crafting_table/`.
2. Copy the folder's example file to a new file and name it after your recipe, e.g. `netherite_sword.yml`. The file name is the recipe's ID.
3. Set the ingredients for the workstation (`recipe` on a crafting table, `input` on a furnace, and so on) and the `output`.
4. Run `/ecocrafting reload` to load the recipe.
5. Use the workstation in game and check the output, or find the item with `/ecocrafting`.

:::tip
Each folder ships an example file named `_example_<workstation>.yml`, such as `recipes/brewing_stand/_example_brewing.yml`. Files starting with `_` are never loaded, so copy or rename it to make a real recipe.
:::

:::info Free version limits
The free version loads at most 10 `crafting_table` recipes and 5 recipes for each other workstation. Recipes past the cap do not load. The in-game recipe creator and EcoShop integration need the premium version.
:::

## Naming and IDs

The file name without `.yml` is the recipe's ID: `netherite_sword.yml` has the ID `netherite_sword`. You use that ID in its permission node, in `/ecocrafting unlock`, `lock` and `resetlimits`, and in the craft limit placeholders. The folder sets the workstation:

| Folder | Workstation |
|---|---|
| `recipes/crafting_table/` | Crafting Table |
| `recipes/furnace/` | Furnace |
| `recipes/blast_furnace/` | Blast Furnace |
| `recipes/smoker/` | Smoker |
| `recipes/campfire/` | Campfire |
| `recipes/smithing_table/` | Smithing Table |
| `recipes/stonecutter/` | Stonecutter |
| `recipes/brewing_stand/` | Brewing Stand |
| `recipes/grindstone/` | Grindstone |
| `recipes/anvil/` | Anvil |
| `recipes/villager/` | Villager Trade |

:::warning ID rules
IDs may only contain lowercase letters, numbers, and underscores (a-z, 0-9, _). No spaces, capitals, or hyphens, or the recipe will not load.
:::

## The structure of a recipe

A recipe config has these parts:

| Part | What it controls |
| --- | --- |
| **Common config** | The output, category, effects, price, permission, locks and conditions. Every recipe type has these. |
| **Craft limits** | How many times a player or the server can craft the recipe. |
| **Permissions** | The node a player needs to see and craft the recipe. |
| **Recipe book** | Whether the recipe is added to the vanilla recipe book. |
| **Workstation config** | The ingredients for the workstation, such as the crafting grid or the furnace input. |

Here is a complete crafting table recipe:

```yaml
# === Common config: output and behaviour ===
type: crafting_table # The workstation, matching the folder.
output: netherite_sword name:"&6Example Sword"
category: combat # Optional. The category to show this recipe in.
permission: "" # Blank means the recipe gets its own node.
locked-by-default: false
crafting-conditions: []

# === Craft limits: how many times it can be crafted ===
craft-limits:
  player: 5
  global: -1

# === Recipe book: vanilla recipe book entry ===
discover-recipe: false

# === Workstation config: the crafting grid ===
recipe:
  - diamond
  - diamond
  - diamond
  - diamond
  - netherite_ingot
  - diamond
  - diamond
  - diamond
  - diamond
shapeless: false
```

:::info Recipe formats are shared across eco plugins
The ingredient keys below - `recipe`, `input`, `template`/`base`/`addition`, and the rest - are the same ones every eco plugin uses, and are documented in full on the [Recipes](https://hub.auxilor.io/wiki/eco/the-item-lookup-system-recipes) page.

EcoCrafting is the most complete implementation of them. **Villager trading and grindstone recipes are EcoCrafting only**, as are categories, the recipe book GUI, quick-crafting, `effects`, `conditions`, `price`, recipe locking, `give-result-item`, `symmetry`, and Crafter support. Other plugins support the crafting table; EcoItems also supports the remaining workstations.
:::

:::warning Potions
The in-game recipe creator GUI can't capture potion effect data. Recipes with a potion output or ingredient (e.g. `potion effect:...`) must be written directly in YAML instead of built with the GUI. Editing a recipe in the GUI keeps any config it does not show, such as `price`, `effects`, conditions and extra stonecutter outputs.
:::

:::tip Items from other plugins
The in-game recipe creator saves an item from a supported plugin by its ID, such as `nexo:forest_axe`. An item with custom data that a lookup would lose is saved as SNBT instead, including an item from a plugin with no eco integration. SNBT is an exact copy of the item that is not updated if the item changes in that plugin. An item with no eco integration and no custom data is saved as an ordinary lookup. Some plugins also stop their items being used in other plugins' recipes. For the recipe to craft, set `default_allow_in_vanilla_recipes: true` in Nexo, and `cancel-item-craft: false` on the item in ExecutableItems.
:::



### Common config

These fields exist on **every** recipe type.

```yaml
enabled: true # Optional. Omitted means the recipe loads. Set false to turn it off without deleting the file.
# category: main # optional - category ID to assign this recipe to in the GUI.

type: crafting_table # Workstation type (see table above).

output: netherite_sword name:"&6Example Sword" # eco item lookup format.
lore: [] # Optional extra lore on the output item.

give-result-item: true # Defaults to true when omitted. false = no item is given. Effects fire on every craft either way.
# effects:
#   - id: give_xp
#     args:
#       amount: 100

# price: # optional - requires the player to pay a price to craft this recipe
#   value: "100" # expression, supports placeholders
#   type: "coins" # price factory name (coins, xpl, etc.), or an item name to charge an item price instead
#   display: "&a%value% coins" # optional - falls back to the language file's price-display section for this type if omitted

# craft-limits: # Optional. Caps how many times this recipe can be crafted.
#   player: 5 # Crafts each player can make. -1 is unlimited.
#   global: 100 # Crafts the whole server can make. -1 is unlimited.

permission: "" # Optional - see Permissions section below.

locked-by-default: false # Hide recipe until unlocked per-player.
show-when-locked: false # If true, show recipe in GUI even when locked.
locked-lore:
  - "&cUnlock this recipe to craft it."

visibility-conditions: [] # libreforge - hide from GUI if not met.
crafting-conditions: [] # libreforge - block crafting if not met.
unlock-conditions: [] # libreforge - unlock automatically when met. Empty means unlock only by effect or command.
```

Items use [eco item lookup format](https://hub.auxilor.io/wiki/eco/the-item-lookup-system-the-item-lookup-system).

:::info Prices
A player who can't afford `price` is blocked from crafting the same way a failed `crafting-conditions` check is. Cost scales with the craft amount, so shift-clicking a batch charges proportionally. Omitting `price` (or leaving it incomplete) means the recipe is always free. For `stonecutter` recipes, a top-level `price` applies to every output, and an output can set its own - see the Stonecutter section below.
:::

:::info Unlocking recipes
A recipe with `locked-by-default: true` unlocks for a player once they meet all of its `unlock-conditions`. With `unlock-conditions` left empty, the recipe never unlocks by itself. Only the `unlock_recipe` effect or `/ecocrafting unlock` unlocks it.

Unlock conditions are checked about once a second, and also on join, when a workstation or recipe GUI opens, and when crafting. Setting `unlock-conditions.live: false` in `config.yml` turns off the once-a-second check. See [Plugin Config](plugin-config).

A recipe locked with `/ecocrafting lock` or the `lock_recipe` effect stays locked, even when its unlock conditions are met, until it is unlocked again.
:::

:::danger Effects are their own system
Effects, conditions, filters, and mutators (`effects`, `crafting-conditions`, `visibility-conditions`, `unlock-conditions`) are a shared libreforge system, documented in full elsewhere.

- [Configuring an Effect](https://hub.auxilor.io/wiki/libreforge/configuring-an-effect) covers single effects, conditions, and filters.
- [Configuring an Effect Chain](https://hub.auxilor.io/wiki/libreforge/configuring-a-chain) covers stringing multiple effects together under one trigger.
:::


### Craft limits

`craft-limits` caps how many times a recipe can be crafted. `player` is per player, `global` is shared by the whole server. `-1` is unlimited and is the default. `0` means the recipe cannot be crafted.

```yaml
craft-limits:
  player: 5 # Crafts each player can make. -1 is unlimited.
  global: 100 # Crafts the whole server can make. -1 is unlimited.
```

Each craft counts once, so shift-clicking 10 counts 10. A shift-click only crafts what is left. Villager trades with a limit must be made one at a time, since shift-clicking is refused. Furnaces, campfires and Crafter blocks count against the player who owns the block.

Limits only reset with `/ecocrafting resetlimits <player|global|all> [recipe]`. `<player>` resets one player, `global` resets the server count and `all` resets every player, online or not. Leave out the recipe to reset every recipe. To reset on a schedule, run the command from a scheduler plugin. Players with `ecocrafting.limit.bypass` ignore limits, and their crafts are not counted. Ops have it by default through `ecocrafting.*`, so test limits on a player without op.

Both limits can also be set on the options screen of the in-game recipe creator.

:::info Stonecutter
Like `price`, `craft-limits` can be set at the top level for every output or on one output, and each output counts its crafts separately. To reset one output's limit, use its output ID (see [Stonecutter recipe IDs](commands-and-permissions#stonecutter-recipe-ids)).
:::

:::warning Brewing stands are not supported
`craft-limits` is ignored on `brewing_stand` recipes, and a warning is logged when one is set. A brew completes before EcoCrafting can check it, so it cannot be refused.
:::

:::warning Global limits are per server
On a network that shares one database, each server keeps its own global count.
:::

#### Placeholders

| Placeholder | Value |
|---|---|
| `%ecocrafting_limit_<id>_used%` | Crafts the player has made |
| `%ecocrafting_limit_<id>_remaining%` | Crafts the player has left |
| `%ecocrafting_limit_<id>_max%` | Player limit |
| `%ecocrafting_limit_<id>_global_used%` | Crafts the server has made |
| `%ecocrafting_limit_<id>_global_remaining%` | Crafts the server has left |
| `%ecocrafting_limit_<id>_global_max%` | Global limit |

Unlimited values show `limit-unlimited` from your language file.

On a stonecutter recipe, each output has its own placeholders, named by its output ID (see [Stonecutter recipe IDs](commands-and-permissions#stonecutter-recipe-ids)). In `stone_cuts.yml`, with a first output that has no `id` and a second with `id: stairs`:

| Placeholder | Value |
|---|---|
| `%ecocrafting_limit_stone_cuts_0_remaining%` | Crafts the player has left of the first output |
| `%ecocrafting_limit_stone_cuts_stairs_remaining%` | Crafts the player has left of the `stairs` output |
| `%ecocrafting_limit_stone_cuts_stairs_global_remaining%` | Crafts the server has left of the `stairs` output |

The file name on its own, e.g. `%ecocrafting_limit_stone_cuts_remaining%`, shows nothing.


### Permissions

Every recipe is gated by a permission node, whether or not you set one.

- **`permission: ""` (blank/default)** - the recipe auto-gets its own node, `ecocrafting.recipe.<id>` (`<id>` = the yml file name). Stonecutter recipes also have a node per output (see [Stonecutter recipe IDs](commands-and-permissions#stonecutter-recipe-ids)). Plugin ships `ecocrafting.recipe.*` at `default: true`, so every player has every recipe's node out of the box. To lock one recipe down, revoke its specific node (e.g. `ecocrafting.recipe.netherite_sword`) from a group in your permissions plugin - no yml edit needed.
- **`permission: "some.custom.node"`** - overrides the auto node entirely for this recipe. Use this to put several recipes behind one shared node (e.g. `myserver.tier.netherite` on 5 different recipes) so ops grant/revoke the whole tier in one go instead of per-recipe. Not covered by the `ecocrafting.recipe.*` default - you grant it yourself.

:::warning Permission is checked first
A player failing the active node never sees the recipe in the GUI and can't craft it via quick-craft - it behaves as if it doesn't exist. This is independent of `locked-by-default`/`visibility-conditions`/etc., which only apply once permission passes.
:::


### Recipe book

Crafting table, furnace, blast furnace and smoker recipes can be added to the player's vanilla recipe book, so players see them in the workstation without opening an EcoCrafting menu.

- **`discover-recipes`** in `config.yml` (default `false`) turns this on for every recipe.
- **`discover-recipe`** on one recipe overrides it, for example `discover-recipe: false` keeps one recipe out of the book while the rest are in.

```yaml
discover-recipe: true # Optional. Omitted means discover-recipes in config.yml.
```

Recipes are added when a player joins and for online players after `/ecocrafting reload`. Rotated and mirrored copies from `symmetry: true` are not added as extra entries. The recipe book only shows a recipe, it does not change who can craft it: permissions, locks and conditions still apply.

:::info Recipe book entries stay
Recipes stay in a player's recipe book once they are added. Turning `discover-recipes` off later does not remove them.
:::

### Workstation config

Each section below shows only the fields unique to that workstation. All common fields above apply too.

#### Crafting Table

```yaml
type: crafting_table

# 3x3 grid, left-to-right top-to-bottom. Empty slots = "".
recipe:
  - diamond
  - diamond
  - diamond
  - diamond
  - netherite_ingot
  - diamond
  - diamond
  - diamond
  - diamond

shapeless: false # True = any slot order.
symmetry: false # True = register all rotations/mirrors automatically.
support-crafter: false # True = also fires in the vanilla Crafter block.
```

#### Furnace

```yaml
type: furnace

input: raw_iron # Item placed in the smelting slot.
cook-time: 200 # Ticks (200 = 10 seconds). Omit for the workstation default.
experience: 0.7 # XP orbs dropped when result is taken.
required-fuel: coal # Optional: the only fuel this recipe smelts with.
```

`required-fuel` works for furnaces, blast furnaces and smokers. With any other fuel the furnace does not start, and an input added while another fuel is already burning is not smelted until that fuel runs out. The fuel must still be something the furnace accepts: a vanilla fuel, or on 26.3 and newer an item with `cooking_fuel` (for example `ecoitems:star cooking_fuel:3200`).

#### Blast Furnace

```yaml
type: blast_furnace

input: raw_gold
cook-time: 100 # Ticks (blast furnace is 2× faster. Vanilla = 100).
experience: 1.0
```

#### Smoker

```yaml
type: smoker

input: potato
cook-time: 100 # Ticks (smoker is 2× faster for food).
experience: 0.35
```

#### Campfire

```yaml
type: campfire

input: rabbit
cook-time: 600 # Ticks (campfire is slow. Vanilla = 600).
experience: 0.35
```

#### Smithing Table

```yaml
type: smithing_table

template: netherite_upgrade_smithing_template
base: diamond_sword
addition: netherite_ingot
```

#### Stonecutter

```yaml
type: stonecutter

# `input: stone 4` requires four of the item per cut, and consumes four each time.
input: stone

# Defaults for every output. An output that sets its own value uses that instead.
price:
  value: "10"
  type: "coins"

# Multiple outputs supported - each appears as a separate option in the UI.
outputs:
  - item: stone_slab
    lore: []
    give-result-item: true

  # Optional. Names this output, so its ID is `<file name>_stairs` instead of `<file name>_1`.
  - id: stairs
    item: stone_stairs
    lore:
      - "&7Crafted from stone"
    give-result-item: true

  # give-result-item: false on an output means no item is given. Effects fire on every craft either way.
  - item: stone_brick_wall
    lore: []
    give-result-item: false
    effects:
      - id: give_xp
        args:
          amount: 25
    crafting-conditions: []
```

These keys can be set at the top level as a default for every output, or on one output to override it: `price`, `effects`, `lore`, `give-result-item`, `craft-limits`, `visibility-conditions` and `crafting-conditions` (`conditions` on an output also works). `permission`, `category` and the locking keys (`locked-by-default`, `show-when-locked`, `locked-lore`, `unlock-conditions`) apply to the whole recipe. A recipe with one result can use `output: <item>` instead of an `outputs` list.

:::tip Output IDs
Give outputs an `id` if you might reorder them later. An output without one is named by its position in the list, so moving it hands its unlocks and craft counts to whichever output takes its place. How the IDs are used is on [Commands and Permissions](commands-and-permissions#stonecutter-recipe-ids).
:::

#### Brewing Stand

```yaml
type: brewing_stand

base: glass_bottle # Item in the bottle slots (can be an existing potion).
ingredient: nether_wart # Item in the ingredient slot (top).
brew-time: 20 # Ticks to brew (20 = 1 second). 400 when omitted.
fuel-cost: 2 # Optional: fuel used per brew.
required-fuel: magma_cream # Optional: the only fuel this recipe brews with.
```

Custom brews need no fuel unless `custom-brewing-uses-fuel` is turned on in eco's `config.yml`, or the recipe sets `fuel-cost` or `required-fuel`:

- **`fuel-cost`** is taken from the brewing stand's fuel level, as vanilla brewing does. One blaze powder gives 20; on 26.3 and newer, items with `brewing_fuel` give their `uses` and speed up the brew by their `speed_multiplier`.
- **`required-fuel`** only brews with that item in the fuel slot, and takes `fuel-cost` of them (1 by default) per brew. Players can click it into the fuel slot even if vanilla does not count it as fuel.
- **`fuel-cost: 0`** turns fuel off: the recipe brews with any fuel or none, even with `required-fuel` set.

If there is not enough fuel, the brew does not start. Putting fuel into the stand by hand starts it; fuel added by a hopper does not, so the ingredient must be placed again.

:::warning Shift-click into a brewing stand
Shift-clicking only sends an item into the brewing stand's bottle/ingredient slots if vanilla already considers that item valid there (potions/bottles, or a vanilla brewing ingredient). A custom `base`/`ingredient` item that vanilla doesn't recognize won't be picked up by shift-click - players must click it into the slot manually instead.
:::

#### Grindstone

```yaml
type: grindstone

item1: enchanted_book # Left slot (required).
item2: enchanted_book # Right slot (optional - omit for single-item recipes).
```

:::info Grindstone delivery
Grindstone results are delivered straight to the player's inventory (dropped at their feet if full) instead of onto their cursor like vanilla grindstone results.
:::

#### Anvil

```yaml
type: anvil

base: iron_sword # Item in the left slot (required).
material: diamond # Item in the right slot (optional - omit for rename-only).
result-name: "&bDiamond-Edged Sword" # Optional - renames the result.
repair-cost: 3 # Levels shown and consumed.
```

#### Villager Trade

```yaml
type: villager

input1: emerald # First trade ingredient (required).
input2: book # Second trade ingredient (optional).

profession: FARMER # Optional - restrict to this profession. A misspelled one stops the recipe loading.
min-level: 1 # Optional - minimum villager level (1-5. 0 = any).
chance: 100 # Percentage chance this trade appears on a villager (0-100).
wandering-trader: false # True = inject into WanderingTrader instead.
villager-xp: 0 # XP awarded to the villager on trade completion.

max-uses: 0 # /ecocrafting open-trade only - uses per GUI (0 = unlimited).
```

##### Trading without a villager

`/ecocrafting open-trade <recipe-id> [player]` opens a trade GUI containing that recipe, with no villager entity involved - useful for spawn shops and NPC dialogue. Pass a comma-separated list to put several trades in one GUI:

```
/ecocrafting open-trade emerald_book Notch
/ecocrafting open-trade emerald_book,diamond_deal,xp_bottle Notch
```

Trades appear in the order you list them. Everything the trade normally does still applies - `price`, `effects`, `crafting-conditions`, `give-result-item`, and recipe locking all behave exactly as they do at a real villager.

A trade is left out of the GUI entirely when the player lacks its permission, has it locked, or fails its `visibility-conditions`. If nothing is left to show, the GUI doesn't open. `crafting-conditions` and `price` are *not* filtered - those are checked on click, so the player is told why the trade failed.

:::info What doesn't apply
`profession`, `min-level`, `chance`, `wandering-trader`, and `villager-xp` all describe a villager entity, so they're ignored here. `show-when-locked` is ignored too - the trade screen has nowhere to show locked lore.

`max-uses` limits how many times a trade can be used within a single GUI. It resets each time the command opens a new one, and has no effect on real villagers.
:::

:::warning Villager XP display with give-result-item: false
When a villager trade uses `give-result-item: false` and the player does not meet the crafting conditions, the trade is correctly blocked and the villager keeps no XP on the server. The trade screen may still flash the villager gaining XP for a moment, and it resets when the screen is closed.

This is a client-side display quirk only. Minecraft predicts the XP bar as soon as the trade looks valid, and the merchant screen does not refresh until it is reopened. The server never awards the XP and no reward is given. Trades that use `give-result-item: true` are not affected.
:::

:::tip Troubleshooting
- **Recipe not loading?** Check the file name is all lowercase letters, numbers, and underscores, the file is in the folder for its `type`, and the console has no warning for it. On the free version, check the workstation is not over its recipe cap.
- **Players cannot see the recipe?** Check they have its permission node, that it is not locked, and that its `visibility-conditions` are met.
- **Crafting is refused?** Check `crafting-conditions`, `price` and `craft-limits`. Players with `ecocrafting.limit.bypass` are not limited, so test limits without op.
- **Changes not applying?** Run `/ecocrafting reload` after editing the file.
:::

<hr/>

## Where to go next

- **Recipe formats:** [Recipes](https://hub.auxilor.io/wiki/eco/the-item-lookup-system-recipes) for the shared reference on ingredient keys and which plugins support what.
- **Build a category:** [How to Make a Category](how-to-make-a-category) to group recipes in the browser GUI.
- **Plugin config:** [Plugin Config](plugin-config) for the GUI and sound settings.
- **Commands:** [Commands and Permissions](commands-and-permissions) for locking/unlocking recipes.
- **Defaults:** the shipped example recipes live [here](https://github.com/Auxilor/EcoCrafting/tree/master/eco-core/core-plugin/src/main/resources/recipes).
