---
title: "Plugin Config"
sidebar_position: 4
---

The plugin-wide settings live in `config.yml` in the EcoCrafting data folder (`/plugins/EcoCrafting/config.yml`). It controls the recipe GUIs, sounds, and other plugin-wide behavior. Edit it, then run `/ecocrafting reload` to apply changes.

## Default config.yml

```yaml
#
# EcoCrafting
# by Exanthiax, _OfTeN_ & joogiebear
#

# Designed for Paper/AdvancedSlimePaper 1.21.x and eco 7.x.
debug: false

# Force local storage even when eco uses a database. Disables cross-server sync.
use-local-storage: false

unlock-conditions:
  # When true, recipe unlock-conditions are re-checked about once a second, so a recipe unlocks as soon as they are met.
  # Set to false if this causes lag. Recipes are then checked on join, when a workstation or recipe GUI opens, and when crafting.
  live: true

# Exclude rotated/mirrored duplicates of shaped crafting recipes.
deduplicate-symmetrical: false

# When true, items with no recipe are still shown in categories.
show-items-without-recipes: false

# When true, crafting table, furnace, blast furnace and smoker recipes are added to every player's vanilla recipe book.
# A recipe's own discover-recipe key overrides this.
discover-recipes: false

# When true, recipe lookup matches full item (name/lore/meta), not just base material
# Useful when renamed items should not show vanilla recipes
strict-item-matching: true

# ItemFlags applied to every display item in EcoCrafting GUIs
# Valid values: HIDE_ATTRIBUTES, HIDE_ENCHANTS, HIDE_UNBREAKABLE, HIDE_DESTROYS,
#               HIDE_PLACED_ON, HIDE_POTION_EFFECTS, HIDE_DYE, HIDE_ARMOR_TRIM
item-flags: [ ]

fuel-slot: # The item shown in the fuel slot of furnace/smoker/blast furnace GUIs. Only for display, no interaction.
  item: charcoal
  name: "&7Fuel"
  lore: [ ]

# Workstation Markers
# Pattern marker key (used in mask.pattern of each GUI section):
#   i = ingredient slot - auto-increments left→right top→bottom (all workstation types)
#   o = output slot (all types)
#   u = smelting fuel slot (display only, no interaction)
#   Workstation sidebar markers (configure items in workstation-markers below):
#   C = crafting table   F = furnace        B = blast furnace
#   S = smoker           P = campfire       M = smithing table
#   T = stonecutter      W = brewing stand  G = grindstone
#   A = anvil            V = villager

workstation-markers:
  crafting_table: # The workstation type.
    item:
      active: crafting_table glint # The item shown when viewing this workstation's recipe(s).
      inactive: crafting_table # The item shown when this workstation is available but not currently being viewed.
      not-applicable: gray_dye # The item shown when this workstation has no recipe for the current item.
    name: # The names for the items above. %workstation% is replaced with the workstation name (Crafting Table, Furnace, etc), from the language file.
      active: "&aCrafting Table"
      inactive: "&7Crafting Table"
      not-applicable: "&8%workstation%"
    lore: # The lore for the items above. %workstation% is replaced with the workstation name (Crafting Table, Furnace, etc), from the language file.
      active: [ ] # Lore shown when this workstation is active.
      inactive: # Lore shown when this workstation is available but not active.
        - "&bClick to view %workstation% recipe"
      not-applicable: # Lore shown when this workstation is not applicable for the current recipe.
        - "&7No %workstation% recipe available"
  furnace:
    item:
      active: furnace glint
      inactive: furnace
      not-applicable: gray_dye
    name:
      active: "&aFurnace"
      inactive: "&7Furnace"
      not-applicable: "&8%workstation%"
    lore:
      active: [ ]
      inactive:
        - "&bClick to view %workstation% recipe"
      not-applicable:
        - "&7No %workstation% recipe available"
  blast_furnace:
    item:
      active: blast_furnace glint
      inactive: blast_furnace
      not-applicable: gray_dye
    name:
      active: "&aBlast Furnace"
      inactive: "&7Blast Furnace"
      not-applicable: "&8%workstation%"
    lore:
      active: [ ]
      inactive:
        - "&bClick to view %workstation% recipe"
      not-applicable:
        - "&7No %workstation% recipe available"
  smoker:
    item:
      active: smoker glint
      inactive: smoker
      not-applicable: gray_dye
    name:
      active: "&aSmoker"
      inactive: "&7Smoker"
      not-applicable: "&8%workstation%"
    lore:
      active: [ ]
      inactive:
        - "&bClick to view %workstation% recipe"
      not-applicable:
        - "&7No %workstation% recipe available"
  campfire:
    item:
      active: campfire glint
      inactive: campfire
      not-applicable: gray_dye
    name:
      active: "&aCampfire"
      inactive: "&7Campfire"
      not-applicable: "&8%workstation%"
    lore:
      active: [ ]
      inactive:
        - "&bClick to view %workstation% recipe"
      not-applicable:
        - "&7No %workstation% recipe available"
  smithing_table:
    item:
      active: smithing_table glint
      inactive: smithing_table
      not-applicable: gray_dye
    name:
      active: "&aSmithing Table"
      inactive: "&7Smithing Table"
      not-applicable: "&8%workstation%"
    lore:
      active: [ ]
      inactive:
        - "&bClick to view %workstation% recipe"
      not-applicable:
        - "&7No %workstation% recipe available"
  stonecutter:
    item:
      active: stonecutter glint
      inactive: stonecutter
      not-applicable: gray_dye
    name:
      active: "&aStonecutter"
      inactive: "&7Stonecutter"
      not-applicable: "&8%workstation%"
    lore:
      active: [ ]
      inactive:
        - "&bClick to view %workstation% recipe"
      not-applicable:
        - "&7No %workstation% recipe available"
  brewing_stand:
    item:
      active: brewing_stand glint
      inactive: brewing_stand
      not-applicable: gray_dye
    name:
      active: "&aBrewing Stand"
      inactive: "&7Brewing Stand"
      not-applicable: "&8%workstation%"
    lore:
      active: [ ]
      inactive:
        - "&bClick to view %workstation% recipe"
      not-applicable:
        - "&7No %workstation% recipe available"
  grindstone:
    item:
      active: grindstone glint
      inactive: grindstone
      not-applicable: gray_dye
    name:
      active: "&aGrindstone"
      inactive: "&7Grindstone"
      not-applicable: "&8%workstation%"
    lore:
      active: [ ]
      inactive:
        - "&bClick to view %workstation% recipe"
      not-applicable:
        - "&7No %workstation% recipe available"
  anvil:
    item:
      active: anvil glint
      inactive: anvil
      not-applicable: gray_dye
    name:
      active: "&aAnvil"
      inactive: "&7Anvil"
      not-applicable: "&8%workstation%"
    lore:
      active: [ ]
      inactive:
        - "&bClick to view %workstation% recipe"
      not-applicable:
        - "&7No %workstation% recipe available"
  villager:
    item:
      active: villager_spawn_egg glint
      inactive: villager_spawn_egg
      not-applicable: gray_dye
    name:
      active: "&aVillager"
      inactive: "&7Villager"
      not-applicable: "&8%workstation%"
    lore:
      active: [ ]
      inactive:
        - "&bClick to view %workstation% recipe"
      not-applicable:
        - "&7No %workstation% recipe available"

# Owner tracking for block-based recipes (furnace, brewing, crafter, campfire)
# placed: dispatch effects on the player who placed (or first opened) the block
# nearest: dispatch effects on the nearest online player within owner-nearest-radius blocks
owner-mode: placed
owner-nearest-radius: 32

# Brewing stand ghost recipe behaviour.
brewing-stand:
  # When true, effect recipes fire once per matched base slot (not once total).
  effect-recipes-per-slot: true

# Scan all loaded villagers on plugin reload to remove PDC keys for disabled recipes.
villager-scan-on-reload: true

# Villager trade GUI opened by /ecocrafting open-trade (no villager entity required).
trade-gui:
  title: "&8Trades"

# Category Browser GUI.
category-browser-gui:
  custom-slots: [ ]
  title: "&8EcoCrafting | Page &6%page%&8/&6%max_page%"
  mask:
    items:
      - black_stained_glass_pane
    pattern:
      - "111111111"
      - "100000001"
      - "100000001"
      - "111111111"
  buttons:
    next-page:
      item:
        active: orange_stained_glass_pane
        inactive: black_stained_glass_pane
      name:
        active: "&aNext page"
        inactive: ""
      lore:
        active: [ ]
        inactive: [ ]
      row: 4
      column: 6
      locations: [ ] # Optional list of row/column slots. If set, the button shows in each of them instead of row/column.
    prev-page:
      item:
        active: orange_stained_glass_pane
        inactive: black_stained_glass_pane
      name:
        active: "&aPrevious page"
        inactive: ""
      lore:
        active: [ ]
        inactive: [ ]
      row: 4
      column: 4
      locations: [ ] # Optional list of row/column slots. If set, the button shows in each of them instead of row/column.
    close:
      item: barrier
      name: "&cClose"
      lore: [ ]
      row: 4
      column: 5
      locations: [ ] # Optional list of row/column slots. If set, the button shows in each of them instead of row/column.

# EcoShop Integration.
shop-integration:
  # Enable integration with EcoShop to allow purchasing missing materials.
  enabled: true
  # Show shop prices in the QuickCraft lore for missing materials.
  show-prices: true
  auto-buy-missing-materials: false
  require-shift-click: true

# Recipe Book GUI.
craft-gui:
  title: "&8Crafting Recipe"
  quick-craft-enabled: true
  mask:
    items:
      - black_stained_glass_pane
    pattern:
      - "1111111CF"
      - "1iii111BS"
      - "1iii1o1PW"
      - "1iii111MT"
      - "1111111GA"
      - "11111111V"
  buttons:
    recipe-parts-lore:
      - ""
      - "&bLeft Click&f to see the recipe"
      - ""
    back:
      row: 6
      column: 5
      locations: [ ] # Optional list of row/column slots. If set, the button shows in each of them instead of row/column.
      item: barrier
      name: "&cBack"
      lore: [ ]
    quick-craft:
      row: 6
      column: 1
      locations: [ ] # Optional list of row/column slots. If set, the button shows in each of them instead of row/column.
      item: crafting_table
      name: "&aQuick Craft"
      lore:
        - ""
        - "&7Materials:"
        - "%materials%"
        - ""
        - "&bLeft Click&f to craft"
        - ""
    prev-variant:
      row: 6
      column: 4
      locations: [ ] # Optional list of row/column slots. If set, the button shows in each of them instead of row/column.
      item:
        active: arrow
        inactive: black_stained_glass_pane
      name:
        active: "&aPrevious Method"
        inactive: ""
      lore: [ ]
    next-variant:
      row: 6
      column: 6
      locations: [ ] # Optional list of row/column slots. If set, the button shows in each of them instead of row/column.
      item:
        active: arrow
        inactive: black_stained_glass_pane
      name:
        active: "&aNext Method"
        inactive: ""
      lore: [ ]
    crafter-indicator:
      enabled: false
      row: 5
      column: 7
      locations: [ ] # Optional list of row/column slots. If set, the button shows in each of them instead of row/column.
      item:
        active: crafter
        inactive: gray_dye
      name:
        active: "&aAvailable in Crafter"
        inactive: "&7Not available in Crafter"
      lore:
        active: [ ]
        inactive: [ ]
    shapeless-indicator:
      enabled: false
      row: 5
      column: 7
      locations: [ ] # Optional list of row/column slots. If set, the button shows in each of them instead of row/column.
      item:
        active: slime_ball
        inactive: gray_dye
      name:
        active: "&aShapeless Recipe"
        inactive: "&7Shaped Recipe"
      lore:
        active: [ ]
        inactive: [ ]
  custom-slots: [ ]

furnace-gui:
  title: "&8Smelting Recipe &7[%cook_time%]"
  quick-craft-enabled: true
  mask:
    items:
      - black_stained_glass_pane
    pattern:
      - "1111111CF"
      - "11i1111BS"
      - "11111o1PW"
      - "11u1111MT"
      - "1111111GA"
      - "11111111V"
  buttons:
    recipe-parts-lore: [ ]
    back:
      row: 6
      column: 5
      locations: [ ] # Optional list of row/column slots. If set, the button shows in each of them instead of row/column.
      item: barrier
      name: "&cBack"
      lore: [ ]
    quick-craft:
      row: 6
      column: 1
      locations: [ ] # Optional list of row/column slots. If set, the button shows in each of them instead of row/column.
      item: crafting_table
      name: "&aQuick Craft"
      lore:
        - ""
        - "&7Materials:"
        - "%materials%"
        - ""
        - "&bLeft Click&f to craft"
        - ""
    prev-variant:
      row: 6
      column: 4
      locations: [ ] # Optional list of row/column slots. If set, the button shows in each of them instead of row/column.
      item:
        active: arrow
        inactive: black_stained_glass_pane
      name:
        active: "&aPrevious Method"
        inactive: ""
      lore: [ ]
    next-variant:
      row: 6
      column: 6
      locations: [ ] # Optional list of row/column slots. If set, the button shows in each of them instead of row/column.
      item:
        active: arrow
        inactive: black_stained_glass_pane
      name:
        active: "&aNext Method"
        inactive: ""
      lore: [ ]

blast-furnace-gui:
  title: "&8Blast Furnace Recipe &7[%cook_time%]"
  quick-craft-enabled: true
  mask:
    items:
      - black_stained_glass_pane
    pattern:
      - "1111111CF"
      - "11i1111BS"
      - "11111o1PW"
      - "11u1111MT"
      - "1111111GA"
      - "11111111V"
  buttons:
    recipe-parts-lore: [ ]
    back:
      row: 6
      column: 5
      locations: [ ] # Optional list of row/column slots. If set, the button shows in each of them instead of row/column.
      item: barrier
      name: "&cBack"
      lore: [ ]
    quick-craft:
      row: 6
      column: 1
      locations: [ ] # Optional list of row/column slots. If set, the button shows in each of them instead of row/column.
      item: crafting_table
      name: "&aQuick Craft"
      lore:
        - ""
        - "&7Materials:"
        - "%materials%"
        - ""
        - "&bLeft Click&f to craft"
        - ""
    prev-variant:
      row: 6
      column: 4
      locations: [ ] # Optional list of row/column slots. If set, the button shows in each of them instead of row/column.
      item:
        active: arrow
        inactive: black_stained_glass_pane
      name:
        active: "&aPrevious Method"
        inactive: ""
      lore: [ ]
    next-variant:
      row: 6
      column: 6
      locations: [ ] # Optional list of row/column slots. If set, the button shows in each of them instead of row/column.
      item:
        active: arrow
        inactive: black_stained_glass_pane
      name:
        active: "&aNext Method"
        inactive: ""
      lore: [ ]

smoker-gui:
  title: "&8Smoker Recipe &7[%cook_time%]"
  quick-craft-enabled: true
  mask:
    items:
      - black_stained_glass_pane
    pattern:
      - "1111111CF"
      - "11i1111BS"
      - "11111o1PW"
      - "11u1111MT"
      - "1111111GA"
      - "11111111V"
  buttons:
    recipe-parts-lore: [ ]
    back:
      row: 6
      column: 5
      locations: [ ] # Optional list of row/column slots. If set, the button shows in each of them instead of row/column.
      item: barrier
      name: "&cBack"
      lore: [ ]
    quick-craft:
      row: 6
      column: 1
      locations: [ ] # Optional list of row/column slots. If set, the button shows in each of them instead of row/column.
      item: crafting_table
      name: "&aQuick Craft"
      lore:
        - ""
        - "&7Materials:"
        - "%materials%"
        - ""
        - "&bLeft Click&f to craft"
        - ""
    prev-variant:
      row: 6
      column: 4
      locations: [ ] # Optional list of row/column slots. If set, the button shows in each of them instead of row/column.
      item:
        active: arrow
        inactive: black_stained_glass_pane
      name:
        active: "&aPrevious Method"
        inactive: ""
      lore: [ ]
    next-variant:
      row: 6
      column: 6
      locations: [ ] # Optional list of row/column slots. If set, the button shows in each of them instead of row/column.
      item:
        active: arrow
        inactive: black_stained_glass_pane
      name:
        active: "&aNext Method"
        inactive: ""
      lore: [ ]

campfire-gui:
  title: "&8Campfire Recipe &7[%cook_time%]"
  quick-craft-enabled: true
  mask:
    items:
      - black_stained_glass_pane
    pattern:
      - "1111111CF"
      - "11i1111BS"
      - "11111o1PW"
      - "1111111MT"
      - "1111111GA"
      - "11111111V"
  buttons:
    recipe-parts-lore: [ ]
    back:
      row: 6
      column: 5
      locations: [ ] # Optional list of row/column slots. If set, the button shows in each of them instead of row/column.
      item: barrier
      name: "&cBack"
      lore: [ ]
    quick-craft:
      row: 6
      column: 1
      locations: [ ] # Optional list of row/column slots. If set, the button shows in each of them instead of row/column.
      item: crafting_table
      name: "&aQuick Craft"
      lore:
        - ""
        - "&7Materials:"
        - "%materials%"
        - ""
        - "&bLeft Click&f to craft"
        - ""
    prev-variant:
      row: 6
      column: 4
      locations: [ ] # Optional list of row/column slots. If set, the button shows in each of them instead of row/column.
      item:
        active: arrow
        inactive: black_stained_glass_pane
      name:
        active: "&aPrevious Method"
        inactive: ""
      lore: [ ]
    next-variant:
      row: 6
      column: 6
      locations: [ ] # Optional list of row/column slots. If set, the button shows in each of them instead of row/column.
      item:
        active: arrow
        inactive: black_stained_glass_pane
      name:
        active: "&aNext Method"
        inactive: ""
      lore: [ ]

smithing-gui:
  title: "&8Smithing Recipe"
  quick-craft-enabled: true
  mask:
    items:
      - black_stained_glass_pane
    pattern:
      - "1111111CF"
      - "1111111BS"
      - "1iii1o1PW"
      - "1111111MT"
      - "1111111GA"
      - "11111111V"
  buttons:
    recipe-parts-lore: [ ]
    back:
      row: 6
      column: 5
      locations: [ ] # Optional list of row/column slots. If set, the button shows in each of them instead of row/column.
      item: barrier
      name: "&cBack"
      lore: [ ]
    quick-craft:
      row: 6
      column: 1
      locations: [ ] # Optional list of row/column slots. If set, the button shows in each of them instead of row/column.
      item: crafting_table
      name: "&aQuick Craft"
      lore:
        - ""
        - "&7Materials:"
        - "%materials%"
        - ""
        - "&bLeft Click&f to craft"
        - ""
    prev-variant:
      row: 6
      column: 4
      locations: [ ] # Optional list of row/column slots. If set, the button shows in each of them instead of row/column.
      item:
        active: arrow
        inactive: black_stained_glass_pane
      name:
        active: "&aPrevious Method"
        inactive: ""
      lore: [ ]
    next-variant:
      row: 6
      column: 6
      locations: [ ] # Optional list of row/column slots. If set, the button shows in each of them instead of row/column.
      item:
        active: arrow
        inactive: black_stained_glass_pane
      name:
        active: "&aNext Method"
        inactive: ""
      lore: [ ]

stonecutter-gui:
  title: "&8Stonecutter Recipe"
  quick-craft-enabled: true
  mask:
    items:
      - black_stained_glass_pane
    pattern:
      - "1111111CF"
      - "1111111BS"
      - "11i11o1PW"
      - "1111111MT"
      - "1111111GA"
      - "11111111V"
  buttons:
    recipe-parts-lore: [ ]
    back:
      row: 6
      column: 5
      locations: [ ] # Optional list of row/column slots. If set, the button shows in each of them instead of row/column.
      item: barrier
      name: "&cBack"
      lore: [ ]
    quick-craft:
      row: 6
      column: 1
      locations: [ ] # Optional list of row/column slots. If set, the button shows in each of them instead of row/column.
      item: crafting_table
      name: "&aQuick Craft"
      lore:
        - ""
        - "&7Materials:"
        - "%materials%"
        - ""
        - "&bLeft Click&f to craft"
        - ""
    prev-variant:
      row: 6
      column: 4
      locations: [ ] # Optional list of row/column slots. If set, the button shows in each of them instead of row/column.
      item:
        active: arrow
        inactive: black_stained_glass_pane
      name:
        active: "&aPrevious Method"
        inactive: ""
      lore: [ ]
    next-variant:
      row: 6
      column: 6
      locations: [ ] # Optional list of row/column slots. If set, the button shows in each of them instead of row/column.
      item:
        active: arrow
        inactive: black_stained_glass_pane
      name:
        active: "&aNext Method"
        inactive: ""
      lore: [ ]

brewing-gui:
  title: "&8Brewing Recipe &7[%brew_time%]"
  quick-craft-enabled: true
  mask:
    items:
      - black_stained_glass_pane
    pattern:
      - "1111111CF"
      - "1111111BS"
      - "11i1io1PW"
      - "1111111MT"
      - "1111111GA"
      - "11111111V"
  buttons:
    recipe-parts-lore: [ ]
    back:
      row: 6
      column: 5
      locations: [ ] # Optional list of row/column slots. If set, the button shows in each of them instead of row/column.
      item: barrier
      name: "&cBack"
      lore: [ ]
    quick-craft:
      row: 6
      column: 1
      locations: [ ] # Optional list of row/column slots. If set, the button shows in each of them instead of row/column.
      item: crafting_table
      name: "&aQuick Craft"
      lore:
        - ""
        - "&7Materials:"
        - "%materials%"
        - ""
        - "&bLeft Click&f to craft"
        - ""
    prev-variant:
      row: 6
      column: 4
      locations: [ ] # Optional list of row/column slots. If set, the button shows in each of them instead of row/column.
      item:
        active: arrow
        inactive: black_stained_glass_pane
      name:
        active: "&aPrevious Method"
        inactive: ""
      lore: [ ]
    next-variant:
      row: 6
      column: 6
      locations: [ ] # Optional list of row/column slots. If set, the button shows in each of them instead of row/column.
      item:
        active: arrow
        inactive: black_stained_glass_pane
      name:
        active: "&aNext Method"
        inactive: ""
      lore: [ ]

grindstone-gui:
  title: "&8Grindstone Recipe"
  quick-craft-enabled: true
  mask:
    items:
      - black_stained_glass_pane
    pattern:
      - "1111111CF"
      - "1111111BS"
      - "11i1io1PW"
      - "1111111MT"
      - "1111111GA"
      - "11111111V"
  buttons:
    recipe-parts-lore: [ ]
    back:
      row: 6
      column: 5
      locations: [ ] # Optional list of row/column slots. If set, the button shows in each of them instead of row/column.
      item: barrier
      name: "&cBack"
      lore: [ ]
    quick-craft:
      row: 6
      column: 1
      locations: [ ] # Optional list of row/column slots. If set, the button shows in each of them instead of row/column.
      item: crafting_table
      name: "&aQuick Craft"
      lore:
        - ""
        - "&7Materials:"
        - "%materials%"
        - ""
        - "&bLeft Click&f to craft"
        - ""
    prev-variant:
      row: 6
      column: 4
      locations: [ ] # Optional list of row/column slots. If set, the button shows in each of them instead of row/column.
      item:
        active: arrow
        inactive: black_stained_glass_pane
      name:
        active: "&aPrevious Method"
        inactive: ""
      lore: [ ]
    next-variant:
      row: 6
      column: 6
      locations: [ ] # Optional list of row/column slots. If set, the button shows in each of them instead of row/column.
      item:
        active: arrow
        inactive: black_stained_glass_pane
      name:
        active: "&aNext Method"
        inactive: ""
      lore: [ ]

anvil-gui:
  title: "&8Anvil Recipe"
  quick-craft-enabled: true
  mask:
    items:
      - black_stained_glass_pane
    pattern:
      - "1111111CF"
      - "1111111BS"
      - "11i1io1PW"
      - "1111111MT"
      - "1111111GA"
      - "11111111V"
  buttons:
    recipe-parts-lore: [ ]
    back:
      row: 6
      column: 5
      locations: [ ] # Optional list of row/column slots. If set, the button shows in each of them instead of row/column.
      item: barrier
      name: "&cBack"
      lore: [ ]
    quick-craft:
      row: 6
      column: 1
      locations: [ ] # Optional list of row/column slots. If set, the button shows in each of them instead of row/column.
      item: crafting_table
      name: "&aQuick Craft"
      lore:
        - ""
        - "&7Materials:"
        - "%materials%"
        - ""
        - "&bLeft Click&f to craft"
        - ""
    prev-variant:
      row: 6
      column: 4
      locations: [ ] # Optional list of row/column slots. If set, the button shows in each of them instead of row/column.
      item:
        active: arrow
        inactive: black_stained_glass_pane
      name:
        active: "&aPrevious Method"
        inactive: ""
      lore: [ ]
    next-variant:
      row: 6
      column: 6
      locations: [ ] # Optional list of row/column slots. If set, the button shows in each of them instead of row/column.
      item:
        active: arrow
        inactive: black_stained_glass_pane
      name:
        active: "&aNext Method"
        inactive: ""
      lore: [ ]

villager-gui:
  title: "&8Villager Trade &7[&6%xp% XP&7]"
  quick-craft-enabled: true
  mask:
    items:
      - black_stained_glass_pane
    pattern:
      - "1111111CF"
      - "1111111BS"
      - "11i1io1PW"
      - "1111111MT"
      - "1111111GA"
      - "11111111V"
  buttons:
    recipe-parts-lore: [ ]
    back:
      row: 6
      column: 5
      locations: [ ] # Optional list of row/column slots. If set, the button shows in each of them instead of row/column.
      item: barrier
      name: "&cBack"
      lore: [ ]
    quick-craft:
      row: 6
      column: 1
      locations: [ ] # Optional list of row/column slots. If set, the button shows in each of them instead of row/column.
      item: crafting_table
      name: "&aQuick Craft"
      lore:
        - ""
        - "&7Materials:"
        - "%materials%"
        - ""
        - "&bLeft Click&f to craft"
        - ""
    prev-variant:
      row: 6
      column: 4
      locations: [ ] # Optional list of row/column slots. If set, the button shows in each of them instead of row/column.
      item:
        active: arrow
        inactive: black_stained_glass_pane
      name:
        active: "&aPrevious Method"
        inactive: ""
      lore: [ ]
    next-variant:
      row: 6
      column: 6
      locations: [ ] # Optional list of row/column slots. If set, the button shows in each of them instead of row/column.
      item:
        active: arrow
        inactive: black_stained_glass_pane
      name:
        active: "&aNext Method"
        inactive: ""
      lore: [ ]

# Sound Configuration.
sounds:
  next-page:
    sound: ui.button_click
    pitch: 1.0
    volume: 1.0
    enabled: true
    category: MASTER
  prev-page:
    sound: ui.button_click
    pitch: 1.0
    volume: 1.0
    enabled: true
    category: MASTER
  workstation-switch:
    sound: ui.button_click
    pitch: 1.0
    volume: 1.0
    enabled: true
    category: MASTER
  back:
    sound: ui.button_click
    pitch: 1.0
    volume: 1.0
    enabled: true
    category: MASTER
  close:
    sound: ui.button_click
    pitch: 1.0
    volume: 1.0
    enabled: true
    category: MASTER
  slot-click:
    sound: ui.button_click
    pitch: 1.0
    volume: 1.0
    enabled: true
    category: MASTER
  quick-craft-success:
    sound: entity.player.levelup
    pitch: 1.0
    volume: 1.0
    enabled: true
    category: MASTER
  quick-craft-fail:
    sound: entity.villager.no
    pitch: 1.0
    volume: 1.0
    enabled: true
    category: MASTER
```

Recipe book display of custom ingredients is controlled by `displayed-recipes` in eco's own `config.yml`.

<hr/>

## Where to go next

- **Build a recipe:** [How to Make a Recipe](how-to-make-a-recipe) covers the per-recipe config files.
- **Build a category:** [How to Make a Category](how-to-make-a-category) covers the per-category config files.
- **Commands:** [Commands and Permissions](commands-and-permissions) for the reload and admin commands.
- **Defaults:** the shipped config.yml lives [here](https://github.com/Auxilor/EcoCrafting/blob/master/eco-core/core-plugin/src/main/resources/config.yml).
