# StackPlus

Break Minecraft's usual stack limit and carry up to **1,000,000,000 items in a single stack**.

StackPlus also keeps huge counts readable, provides per-item rules, and puts every setting in an in-game configuration screen.

## Features

| Feature | Details |
| --- | --- |
| Global stack limit | Choose any value from **1** to **1,000,000,000**. |
| Quick presets | Switch between common limits or save your own presets. |
| Per-item rules | Allow or disable stacking and assign a separate limit to each item. |
| Compact numbers | Display large counts using **K**, **M**, **B**, or **99+**. |
| Exact tooltip count | See the full amount alongside its abbreviated value. |
| Total count above the hotbar | Show the total number of the selected item across your inventory above the hotbar. |
| Display customization | Change the counter position, visibility, and text color. |
| Font customization | Choose the font used for item counts. |
| Update notifications | Enable or disable update notices from the settings screen. |
| Multiplayer version check | Servers running StackPlus require a compatible build of the same mod version. |
| Server rule sync | Players receive the server’s stack limits and per-item rules when they join and whenever the rules change. |
| OP controls in Mod Menu | Operators can edit server limits, per-item rules and presets. Other players can view the rules. |
| Automatic reload | Mod Menu saves take effect immediately. The server also detects edits to `config/stackplus.properties` and keeps the current rules if an edit is invalid. |
| Stack limit commands | Anyone can check the active limit with `/stackplus info`. Operators can reload rules with `/stackplus reload`. |
| Rule export and import | Operators can save rules with `/stackplus export`, preview changes with `/stackplus import` and apply them with `/stackplus import confirm`. |
| Personal display settings | Each player can choose their own number format, text color, font and item count visibility in multiplayer. |

Damageable equipment, including tools, weapons, armor, and shields, follows vanilla behavior and remains unstackable by default.

## Configuration

[Mod Menu](https://modrinth.com/mod/modmenu) is required for all non-snapshot versions. It provides access to every in-game setting, including exact limits, presets, count formatting, and item-specific rules.

Snapshot versions can run without Mod Menu. In that case, the maximum stack size remains at the default value of **1,000**.

## In Game

<table>
  <tr>
    <td><img src="https://raw.githubusercontent.com/ChihaluCoding/stackplus/main/imges/1.png" alt="StackPlus settings"></td>
    <td><img src="https://raw.githubusercontent.com/ChihaluCoding/stackplus/main/imges/2.png" alt="Item-specific stack limits"></td>
  </tr>
  <tr>
    <td><img src="https://raw.githubusercontent.com/ChihaluCoding/stackplus/main/imges/3.png" alt="Large item stacks in a chest"></td>
    <td><img src="https://raw.githubusercontent.com/ChihaluCoding/stackplus/main/imges/4.png" alt="Exact item count in a tooltip"></td>
  </tr>
  <tr>
    <td><img src="https://raw.githubusercontent.com/ChihaluCoding/stackplus/main/imges/5.png" alt="Selected item count above the hotbar"></td>
    <td><img src="https://raw.githubusercontent.com/ChihaluCoding/stackplus/main/imges/6.png" alt="Item count color picker"></td>
  </tr>
  <tr>
    <td><img src="https://raw.githubusercontent.com/ChihaluCoding/stackplus/main/imges/7.png" alt="Font Setting"></td>
  </tr>
</table>

## Support

Found a bug or unexpected behavior? Open a [GitHub issue](../../issues) with the Minecraft version, StackPlus version, and steps to reproduce it.
