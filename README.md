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

For Minecraft 26.4 and 26.4.1, install the same `stackplus-26.4.x-3.2.0.jar` from [GitHub Releases](https://github.com/RoxyCoding/stackplus/releases/tag/3.2.0). Remove any older StackPlus JAR from the mods folder first.

Install [Mod Menu](https://modrinth.com/mod/modmenu) on the client to configure singleplayer stack limits, presets, item rules, and display preferences.

Snapshot versions can run without Mod Menu. The default stack limit is **1,000**.

### Dedicated servers and LAN

Install the **same StackPlus version** on the server or LAN host and every client. A missing or mismatched client version prevents joining. On a server without StackPlus, your local stack rules stay disabled until you disconnect.

On startup, StackPlus creates `config/stackplus.properties` if it is missing. Existing settings are preserved.

To change the default limit of 1,000 items, set `stackLimit=256` for a limit of 256 items. Saving in Mod Menu reloads server rules immediately. Direct edits to `config/stackplus.properties` take effect after the file settles, usually within a second while the server is ticking. Invalid settings leave the active rules unchanged. You can still run `/stackplus reload` manually.

Operators can open StackPlus in Mod Menu to edit the server's stack limit, per-item rules and custom presets. The server checks OP status on every save, writes the changes to its configuration and syncs them to all players. Other players have read-only access. Display preferences remain local to each client.

### Commands

Anyone can run `/stackplus info` to see the current default limit and where it comes from. On dedicated servers and LAN worlds, only operators (OPs) can run the commands below. The dedicated server console and singleplayer world owner can also use them.

| Command | Effect |
| --- | --- |
| `/stackplus reload` | Read the global limit and item rules from `config/stackplus.properties` and sync them with connected players. |
| `/stackplus export` | Write the active item rules to `config/stackplus/item-rules.properties`, replacing any previous export. |
| `/stackplus import` | Preview added, changed and removed item rules without saving. Use `/stackplus import 2` to view the second page. |
| `/stackplus import confirm` | Apply all previewed changes within two minutes. The global limit and display settings stay unchanged. |

Use the revised 3.2.0 JAR on the server or LAN host and every client. **The original 3.2.0 server applies `/stackplus import` immediately.** Check that `/stackplus import confirm` appears in command suggestions before previewing.

To transfer rules, export them in the source world and copy `item-rules.properties` to the destination's `config/stackplus/` directory. The same player or console must preview and confirm. If the rules change in between, start a new preview. To undo the last import, copy `item-rules.previous.properties` over `item-rules.properties`, then preview and confirm again.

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
</table>

## Support

Found a bug or unexpected behavior? Open a [GitHub issue](../../issues) with the Minecraft version, StackPlus version, and steps to reproduce it.
