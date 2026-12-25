## StackPlus 3.2.0

### Installation

- **Minecraft 26.4 and 26.4.1** share one download, `stackplus-26.4.x-3.2.0.jar`. Requires Fabric Loader 0.20.1 or later, Fabric API and Java 25 or later. Install Mod Menu for in-game settings.
- **Already using 3.2.0?** Replace the JAR on the server or LAN host and every client. Earlier 3.2.0 builds use an incompatible network protocol and may apply imports without a preview.

### Multiplayer

- Servers require matching StackPlus versions and sync stack limits and per-item rules when players join.
- OPs can edit server limits, per-item rules and presets in Mod Menu. Saving applies changes to everyone immediately. Other players can view the rules.
- The server automatically reloads valid changes to `config/stackplus.properties`. Invalid edits leave the current rules in place.
- Each player controls their own number format, text color, font and item count display.

### Commands

- Everyone can use `/stackplus info`. Only OPs can use `/stackplus reload`, `/stackplus export` and `/stackplus import` in multiplayer.
- `/stackplus import` previews added, changed and removed rules. Run `/stackplus import confirm` within two minutes to apply them.

### Fixes

- Fixed server limits reverting after saving in Mod Menu.
- Fixed OP-only commands appearing in suggestions for other players.
- Moved the selected item count above the experience and locator bars.
- Fixed a missing texture warning when no custom font was installed.
- Fixed item loss when breaking a chest after lowering the stack limit.
- Fixed local stack limits affecting container slots on servers without StackPlus.
- Fixed update checks so stable releases take priority over matching betas.

## StackPlus 3.1.4

### Fixes

- Dedicated servers now create `config/stackplus.properties` on startup if the file is missing. Existing settings are preserved. [Issue #27](https://github.com/RoxyCoding/stackplus/issues/27)
- While connected to a server that manages stack rules, Mod Menu now disables the stack limit and item rule controls and explains why. You can still change display preferences locally.

### Minecraft 26.4.1 support

- Added a Fabric build for Minecraft 26.4.1 alongside the updated 26.4 build.

### Server setup

Install StackPlus on the server and each client. To change the default limit of 1,000 items, stop the server, edit `stackLimit` in the server's `config/stackplus.properties`, then restart it. For example, `stackLimit=256` sets a limit of 256 items.

### Downloads

| Minecraft | Fabric build | Source code |
| --- | --- | --- |
| 26.4 | [stackplus-26.4-3.1.4.jar](https://github.com/RoxyCoding/stackplus/releases/download/3.1.4/stackplus-26.4-3.1.4.jar) | [26.4](https://github.com/RoxyCoding/stackplus/tree/b69c90c77c5a5a41282ad40485721fba375567da) |
| 26.4.1 | [stackplus-26.4.1-3.1.4.jar](https://github.com/RoxyCoding/stackplus/releases/download/3.1.4/stackplus-26.4.1-3.1.4.jar) | [26.4.1](https://github.com/RoxyCoding/stackplus/tree/629e25c659c80113200cddbc38ad456f1c26bc58) |

Choose the JAR that matches your Minecraft version. Both builds require Fabric Loader 0.20.1 or later, Fabric API, and Java 25 or later.

## StackPlus 3.1.3

### Fixes

- **Minecraft 26.3:** Fixed items in the per-item limit screen not being selectable. Minecraft 26.3 changed mouse button numbering, so left clicks were ignored.
- **Minecraft 26.3:** Fixed clicking and dragging in the color picker screen for the same reason.

### Notes

- This release only affects the Minecraft 26.3 build. Other versions are unchanged (3.1.2).
- Requires Fabric API. Mod Menu is recommended for opening the settings screen.
