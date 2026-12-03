---
title: How to make a Category
sidebar_position: 2
---

## Categories

Categories group items together in the recipe browser GUI. Each category appears as a clickable icon in the main category browser. There are two category types: `items` (a flat list of items) and `categories` (a nested group of sub-categories).

## How to add categories

Each category is its own YAML config file, placed in the `/categories/` folder. The ID of the category is the file name (without `.yml`).

:::warning ID rules
IDs may only contain lowercase letters, numbers, and underscores (a-z, 0-9, _). No spaces, capitals, or hyphens, or the category will not load.
:::

## Example Items Category Config

```yaml
type: "items"

icon:
  item: diamond_sword
  name: "&cCombat"
  lore:
    - ""
    - "&7Weapons, armor, arrows, and combat utilities."
    - ""
    - "&bLeft Click &fto browse recipes"
    - ""

position:
  column: 6
  row: 3
  page: 1

items:
  - item: "#minecraft:swords"
    display-no-perm: false
  - item: "bow"
    display-no-perm: false
  - item: "shield"
    display-no-perm: false

gui:
  custom-slots: []
  title: "&8Combat Recipes | Page &6%page%&8/&6%max_page%"
  mask:
    items:
      - black_stained_glass_pane
    pattern:
      - "111111111"
      - "1iiiiiii1"
      - "1iiiiiii1"
      - "1iiiiiii1"
      - "1iiiiiii1"
      - "111111111"
  buttons:
    back:
      row: 6
      column: 5
      locations: [ ] # Optional list of row/column slots; if set, the button shows in each of them instead of row/column
      item: barrier
      name: "&cBack"
      lore: []
    next-page:
      item:
        active: orange_stained_glass_pane
        inactive: black_stained_glass_pane
      name:
        active: "&aNext page"
        inactive: ""
      lore:
        active: []
        inactive: []
      row: 6
      column: 6
      locations: [ ] # Optional list of row/column slots; if set, the button shows in each of them instead of row/column
    prev-page:
      item:
        active: orange_stained_glass_pane
        inactive: black_stained_glass_pane
      name:
        active: "&aPrevious page"
        inactive: ""
      lore:
        active: []
        inactive: []
      row: 6
      column: 4
      locations: [ ] # Optional list of row/column slots; if set, the button shows in each of them instead of row/column
    slot:
      lore:
        - ""
        - "&bLeft Click&f to see the recipe"
        - ""
```

## Understanding all the sections

### The Category Type

```yaml
type: "items" # Flat list of items - most common type
# type: "categories" # A group of sub-categories (nested browser)
```

A `categories` type lists its sub-categories by ID. Its browser shows only those categories, each at its own `position`. With no list, it shows every category.

```yaml
type: "categories"
categories: # The IDs of the categories shown in this browser.
  - weapons
  - armor
```

### The Icon Section

```yaml
icon:
  item: diamond_sword # Icon shown in the category browser GUI
  name: "&cCombat" # Display name of the icon
  lore:
    - "&7Description shown to players"
```

Uses [eco item lookup format](https://hub.auxilor.io/wiki/eco/the-item-lookup-system-the-item-lookup-system). The older form with the name inline in the item (`item: diamond_sword name:"&cCombat"`) still works.

### The Position Section

```yaml
position:
  column: 6 # Column in the category browser GUI (1-9)
  row: 3 # Row in the category browser GUI (1-5)
  page: 1 # Page in the category browser GUI
```

### The Items Section (type: items)

```yaml
items:
  - item: "diamond_sword" # Exact item
    display-no-perm: false # If true, show item in GUI even if player lacks recipe permission
  - item: "#minecraft:swords" # Item tag - expands to all matching items
    display-no-perm: false
  - item: "ecoitems:my_item" # Custom eco item
    display-no-perm: false
    no-perm-item: # optional - shown instead of the locked fallback when display-no-perm is true and the player lacks permission
      item: gray_dye
      name: "&7???"
      lore: []

pull-vanilla-recipes: false # optional, top-level - true = auto-add any vanilla-recipe items not already listed above
```

Items use [eco item lookup format](https://hub.auxilor.io/wiki/eco/the-item-lookup-system-the-item-lookup-system). Tags prefixed with `#` are expanded automatically.

### The GUI Section

```yaml
gui:
  title: "&8My Category | Page &6%page%&8/&6%max_page%"
  mask:
    items:
      - black_stained_glass_pane # Material list (indexed 1, 2, 3...)
    pattern:
      - "111111111" # 9 chars per row, number = material index, i = item slot
      - "1iiiiiii1"
      - "1iiiiiii1"
      - "1iiiiiii1"
      - "1iiiiiii1"
      - "111111111"
  buttons:
    back:
      row: 6
      column: 5
      locations: [ ] # Optional list of row/column slots; if set, the button shows in each of them instead of row/column
      item: barrier
      name: "&cBack"
      lore: []
    next-page:
      item:
        active: orange_stained_glass_pane
        inactive: black_stained_glass_pane
      name:
        active: "&aNext page"
        inactive: ""
      row: 6
      column: 6
      locations: [ ] # Optional list of row/column slots; if set, the button shows in each of them instead of row/column
    prev-page:
      item:
        active: orange_stained_glass_pane
        inactive: black_stained_glass_pane
      name:
        active: "&aPrevious page"
        inactive: ""
      row: 6
      column: 4
      locations: [ ] # Optional list of row/column slots; if set, the button shows in each of them instead of row/column
    slot:
      lore:
        - ""
        - "&bLeft Click&f to see the recipe"
        - ""
  custom-slots: []
```

Buttons set the item with `item` and its display name with `name` (per state for the page buttons). Older files that put the name inline in the item (`name:"..."`) still work; a `name` key wins over it.

The pattern uses `i` for item slots (auto-filled left-to-right, top-to-bottom) and numbers for glass/decorative panes.

<hr/>

## Default configs

The default category configs can be found in `eco-core/core-plugin/src/main/resources/categories/`.

<hr/>

## Where to go next

- **Build a recipe:** [How to Make a Recipe](how-to-make-a-recipe) to fill categories with recipes.
- **Plugin config:** [Plugin Config](plugin-config) for the GUI and sound settings.
- **Commands:** [Commands and Permissions](commands-and-permissions) to open categories via command.
