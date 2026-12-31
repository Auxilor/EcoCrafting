---
title: "How to Make a Category"
sidebar_position: 2
---

A **category** groups items together in the recipe browser GUI. Each category is a clickable icon in the main category browser, and opens a page of items or a browser of more categories. This page covers making one from scratch.

## Quick start

1. Open the `categories/` folder inside your EcoCrafting config folder.
2. Copy a shipped category, such as `combat.yml`, to a new file and name it after your category, e.g. `magic.yml`. The file name is the category's ID.
3. Set the `icon`, a free `position`, and the `items` to list.
4. Run `/ecocrafting reload` to load the category.
5. Open `/ecocrafting` and check the icon is in place and opens your items.

:::tip
The shipped categories in `categories/` are loaded like any other, so edit or delete them to match your server.
:::

## Naming and IDs

The file name without `.yml` is the category's ID: `magic.yml` has the ID `magic`. You use that ID in `/ecocrafting open`, in a recipe's `category`, and in a `categories` type's list.

:::warning ID rules
IDs may only contain lowercase letters, numbers, and underscores (a-z, 0-9, _). No spaces, capitals, or hyphens, or the category will not load.
:::

## The structure of a category

A category config has five parts:

| Part | What it controls |
| --- | --- |
| **Category type** | Whether it lists items (`items`) or other categories (`categories`). |
| **Icon** | The item shown for it in the category browser. |
| **Position** | Where the icon sits in the category browser. |
| **Items** | The items it lists, for the `items` type. |
| **GUI** | The title, mask and buttons of its own menu. |

Here is a complete `items` category:

```yaml
# === Category type: a list of items ===
type: "items"

# === Icon: shown in the category browser ===
icon:
  item: diamond_sword
  name: "&cCombat"
  lore:
    - ""
    - "&7Weapons, armor, arrows, and combat utilities."
    - ""
    - "&bLeft Click &fto browse recipes"
    - ""

# === Position: where the icon sits ===
position:
  column: 6
  row: 3
  page: 1

# === Items: what the category lists ===
items:
  - item: "#minecraft:swords"
    display-no-perm: false
  - item: "bow"
    display-no-perm: false
  - item: "shield"
    display-no-perm: false

# === GUI: the category menu ===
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
      locations: [ ] # Optional list of row/column slots. If set, the button shows in each of them instead of row/column.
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
      locations: [ ] # Optional list of row/column slots. If set, the button shows in each of them instead of row/column.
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
      locations: [ ] # Optional list of row/column slots. If set, the button shows in each of them instead of row/column.
    slot:
      lore:
        - ""
        - "&bLeft Click&f to see the recipe"
        - ""
```

### Category type

```yaml
type: "items" # Flat list of items - most common type.
# type: "categories" # A group of sub-categories (nested browser).
```

A `categories` type lists its sub-categories by ID. Its browser shows only those categories, each at its own `position`. With no list, it shows every category.

```yaml
type: "categories"
categories: # The IDs of the categories shown in this browser.
  - weapons
  - armor
```

### Icon

```yaml
icon:
  item: diamond_sword # Icon shown in the category browser GUI.
  name: "&cCombat" # Display name of the icon.
  lore:
    - "&7Description shown to players"
```

Uses [eco item lookup format](https://hub.auxilor.io/wiki/eco/the-item-lookup-system-the-item-lookup-system). The older form with the name inline in the item (`item: diamond_sword name:"&cCombat"`) still works.

### Position

```yaml
position:
  column: 6 # Column in the category browser GUI (1-9).
  row: 3 # Row in the category browser GUI (1-5).
  page: 1 # Page in the category browser GUI.
```

Set `page`, even on a one-page browser. A category without it is never placed on any page.

### Items

```yaml
items:
  - item: "diamond_sword" # Exact item.
    display-no-perm: false # If true, show item in GUI even if player lacks recipe permission.
  - item: "#minecraft:swords" # Item tag - expands to all matching items.
    display-no-perm: false
  - item: "ecoitems:my_item" # Custom eco item.
    display-no-perm: false
    no-perm-item: # Optional - shown instead of the locked fallback when display-no-perm is true and the player lacks permission.
      item: gray_dye
      name: "&7???"
      lore: []

pull-vanilla-recipes: false # Optional, top-level - true = auto-add any vanilla-recipe items not already listed above.
```

Items use [eco item lookup format](https://hub.auxilor.io/wiki/eco/the-item-lookup-system-the-item-lookup-system). Tags prefixed with `#` are expanded automatically.

### GUI

```yaml
gui:
  title: "&8My Category | Page &6%page%&8/&6%max_page%"
  mask:
    items:
      - black_stained_glass_pane # Material list (indexed 1, 2, 3...).
    pattern:
      - "111111111" # 9 chars per row, number = material index, i = item slot.
      - "1iiiiiii1"
      - "1iiiiiii1"
      - "1iiiiiii1"
      - "1iiiiiii1"
      - "111111111"
  buttons:
    back:
      row: 6
      column: 5
      locations: [ ] # Optional list of row/column slots. If set, the button shows in each of them instead of row/column.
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
      locations: [ ] # Optional list of row/column slots. If set, the button shows in each of them instead of row/column.
    prev-page:
      item:
        active: orange_stained_glass_pane
        inactive: black_stained_glass_pane
      name:
        active: "&aPrevious page"
        inactive: ""
      row: 6
      column: 4
      locations: [ ] # Optional list of row/column slots. If set, the button shows in each of them instead of row/column.
    slot:
      lore:
        - ""
        - "&bLeft Click&f to see the recipe"
        - ""
  custom-slots: []
```

Buttons set the item with `item` and its display name with `name` (per state for the page buttons). Older files that put the name inline in the item (`name:"..."`) still work; a `name` key wins over it.

The pattern uses `i` for item slots (auto-filled left-to-right, top-to-bottom) and numbers for glass/decorative panes.

A `categories` type browser has no item slots or page buttons. Its `gui` takes `title`, `mask`, `custom-slots` and two buttons:

```yaml
gui:
  buttons:
    back: # Shown when the browser was opened from another menu.
      row: 6
      column: 4
      item: arrow
      name: "&fBack"
    close:
      row: 6
      column: 5
      item: barrier
      name: "&cClose"
```

## Internal placeholders

| Placeholder | What it returns |
| --- | --- |
| `%page%` | The current page, in `gui.title` |
| `%max_page%` | The number of pages, in `gui.title` |

:::tip Troubleshooting
- **Category not showing?** Check the file name is all lowercase letters, numbers, and underscores, and that `position` sets a `page`, `row` and `column` that are free in the browser.
- **Items missing from the category?** Check each item string against the Item Lookup System. Items without a recipe are hidden unless `show-items-without-recipes` is on in [Plugin Config](plugin-config), and items the player has no permission for are hidden unless `display-no-perm` is true.
- **Changes not applying?** Run `/ecocrafting reload` after editing the file.
:::

<hr/>

## Where to go next

- **Build a recipe:** [How to Make a Recipe](how-to-make-a-recipe) to fill categories with recipes.
- **Plugin config:** [Plugin Config](plugin-config) for the GUI and sound settings.
- **Commands:** [Commands and Permissions](commands-and-permissions) to open categories via command.
- **Defaults:** the shipped categories live [here](https://github.com/Auxilor/EcoCrafting/tree/master/eco-core/core-plugin/src/main/resources/categories).
