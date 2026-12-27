# OpenArc additions

Everything here is optional. Menus written for UIcore keep working, except that displays are now always at full brightness and the default cursor range is different (see [Cursor](#cursor)).

The plugin is named `OpenArc`, so its folder is `plugins/OpenArc`. To keep an existing setup, stop the server and rename `plugins/UIcore`. Plugins that depend on `UIcore` still find it, and `/openarc` is an alias of `/uicore`.

## Example

Save it as `plugins/OpenArc/menu/hello.yml` and run `/uicore run hello`.

```yaml
hello:
  camera-position: { type: player, anchor: eyes, distance: 1.5 }
  view-scale: 0.08
  npc: { enabled: false }
  layout:
    card:
      type: panel
      x: 0
      y: 0
      z: 3.55
      width: 1.2
      height: 0.8
      color: "#23263A"
      border: { color: "#2E3350", thickness: 0.02 }
      hover-color: "#3F5D55"
      hover-border-color: "#AEF2A8"
      hover-style: { transition: { type: smooth, duration: 3 } }
      pressed-style: { scale: 0.97 }
      entrance-animation: { scale: 0.9, fade: true, duration: 5 }
      exit-animation: { scale: 0.9, fade: true, duration: 3 }
      command: ["[actionbar] <green>Hello!"]
    label:
      name: "<white>Click me"
      parent: card
      x: 0
      y: -0.05
      z: -0.03
      text-size: 0.4
      pointer-events: false
      entrance-animation: { scale: 0.9, fade: true, duration: 5, delay: 2 }
      exit-animation: { scale: 0.9, fade: true, duration: 3 }
```

A complete screen with tabs, cards, and a close button is in [demo_shop.yml](../uicore-plugin/src/main/resources/menu/demo_shop.yml). It is not installed automatically: copy it to the menu folder.

## Panels

`type: panel` draws a flat rectangle centered on its `x` and `y`.

| Field | Meaning |
| --- | --- |
| `width`, `height` | Size in blocks. Required. |
| `color` | `"#RRGGBB"` or `"#AARRGGBB"`. Required. Quote it: YAML reads an unquoted `#` as a comment. |
| `border` | `{ color, thickness }`, drawn around the panel. |
| `hover-color`, `hover-border-color` | Colors while the cursor is over the panel. |
| `states.<name>.color` | Color of an element state. |

- The hitbox is the size of the panel unless `hitbox` changes it. Commands, `next-menu`, `stop-menu`, `click-requirements`, and the other element fields work as usual.
- Give `pointer-events: false` to backgrounds, and to the text and items on top of a panel, so that the click reaches the panel.
- Colors with an alpha below about `1A` (10%) are not drawn by the client.

## Order

An element with a smaller `z` is always in front, whatever its type and whenever it was added. With the same `z`, the later of two panels is on top; give a text or an item a smaller `z` than its panel. Elements with `position-space: world` stay where they are in the world and are not part of this order. To keep the order on every client, the plugin places the elements behind a little farther away and enlarges them to match, so the menu looks the same.

With ImmediatelyFast, a translucent panel that was added before the panel behind it does not show that panel through it. Add them from back to front, or use opaque colors.

## Text and items

| Field | Meaning |
| --- | --- |
| `brightness` | `0` to `15`, for any element. Default `15`. |
| `line-width` | Pixels before a text wraps. The block of text stays centered on `x`. |
| `text-alignment` | `left`, `center`, or `right`, for texts with several lines. |
| `item-data` | A whole item for `type: item`, as Base64 of `ItemStack.serializeAsBytes()`. It replaces `material` and `custom-model-data`, but a state with its own `material` wins. |

Give a clickable text with several lines its own `hitbox`.

From Java, `MenuElementSpec.builder("slot").item(stack)` sets `type` and `item-data`.

## View

| Field | Meaning |
| --- | --- |
| `view-scale` | `0.05` to `1`, at the top of the menu. Draws the menu closer to the eyes and smaller, so it looks the same but rain, mobs, and walls do not cover it. |
| `camera-position.anchor` | `feet` (default) or `eyes`, for `type: player`. With `feet` the camera is 0.765 blocks above `y: 0` and the menu shifts when it opens while looking up or down. With `eyes`, `x: 0, y: 0` is the center of the screen at any angle. |

`view-scale` does not change NPCs, schematics, the `text-displays` in the configuration, or elements with `position-space: world`.

With `camera-position.type: player` the player stays where they are, unless the menu has a `cutscene`. Because of that, the menu does not open, and `openMenu` returns `false`, while the player is riding, gliding, swimming, under water, sleeping, using a riptide trident, crawling, or sneaking under a low ceiling. On Folia, `openMenu` can only tell when it is called from the player's region.

## Animations

The client draws them, so the server only sends a few changes per element. A panel's border moves with the panel; elements with a `parent` need their own fields.

| Field | Meaning |
| --- | --- |
| `entrance-animation.scale` | Size at the start, from `0.05` to `5`. |
| `entrance-animation.fade` | `true` to fade in. |
| `exit-animation` | `{ scale, fade, duration }` when the menu closes. `duration` is `1` to `20` ticks, `3` by default. Changing pages does not play it, and it is only seen when the view does not move on closing: with `type: player`, `anchor: eyes`, and no cutscene. |
| `pressed-style.scale` | Size right after a click, for `pressed-style.duration` ticks. |
| `hover-style.transition` | `{ type: smooth, duration: 3 }` also blends `hover-color` and `hover-border-color`. |

- The existing `duration` and `delay` of `entrance-animation` apply to `scale` and `fade`. Raise `delay` row by row for a cascade.
- With `scale` or `fade`, `distance` is `0` unless you set it.
- Items cannot be transparent, so `fade` does nothing on them. A text that leaves fades to half and then disappears.
- A text with `floating-animation` ignores `scale` and `fade` when it enters.

## Cursor

In `config.yml`, `cursor-item.text` draws the cursor as text instead of an item. It accepts MiniMessage, including fonts from a resource pack:

```yaml
cursor-item:
  text: "<font:example:cursor>A</font>"
  scale: 0.5
  offset-x: 0
  offset-y: 0
```

The upper-left corner of the glyph is the click point. The offsets are font pixels, right and up. The default fits a glyph 8 pixels wide with ascent 7; for width `W` and ascent `A` use `offset-x: (W - 8) / 2` and `offset-y: 7 - A`. `hover-cursor` only changes item cursors.

New installations use `max-x: 3`, `max-y: 3`, and a `movement-range` that reaches the edges of a 16:9 screen with a field of view of 70, for menus with `anchor: eyes` and a cursor plane 2.5 blocks away (`distance` plus `cursor-item.z-offset`). An existing `config.yml` keeps its values. A player who opens a menu while looking almost straight up or down cannot reach the edge on that side, because the client stops turning at 90 degrees.

## Commands

`/uicore stop [player]` closes the menu of another player and works from the console. Closing the menu of someone else needs `uicore.stop`.

## Messages, sound, and cutscenes

- `messages.command_blocked: ""` in `config.yml` blocks commands during a menu without writing anything.
- The music in `sound.name` replaces the music of the game; closing the menu stops only that sound. With `sound.name: ""` the menu plays and stops nothing.
- A cutscene with `policy.cursor: false` shows no cursor until it ends.
