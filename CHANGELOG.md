## StackPlus 3.2.0

### Revised 3.2.0 builds for Minecraft 26.4 and 26.4.1

**Already using 3.2.0? Download the JAR again for the server or LAN host and every client.** The original and revised JARs report the same version, so the version check cannot tell them apart. The original server applies `/stackplus import` immediately. Before previewing, check that `/stackplus import confirm` appears in command suggestions.

- On dedicated servers and LAN worlds, only operators (OPs) can reload, export or import rules. The dedicated server console and singleplayer world owner can also use these commands. Everyone can use `/stackplus info`.
- Preview additions, changes and removals before importing. Only the player or console that requested the preview can confirm it. The preview expires after two minutes. If the rules change, start a new preview.

### Multiplayer upgrade

**Update the server or LAN host and all players to StackPlus 3.2.0 together.** When the host runs StackPlus, players need the same StackPlus version to join. Players can still join servers that do not use StackPlus.

- LAN hosts can change stack limits and item rules in Mod Menu. Connected players receive the changes without reconnecting.
- Server rules stay separate from your local settings. Disconnecting restores your own rules, and display preferences remain local.

### New commands

| Command | What it does |
| --- | --- |
| `/stackplus info` | Shows the default stack limit and who controls it. |
| `/stackplus reload` | Applies the limit and item rules from `config/stackplus.properties` without restarting. |
| `/stackplus export` | Writes item rules to `config/stackplus/item-rules.properties`, replacing the previous export. |
| `/stackplus import` | Shows the proposed changes without saving. Use `/stackplus import 2` to see the next six changes. |
| `/stackplus import confirm` | Applies all previewed item rules. The global limit and display preferences stay unchanged. |

To transfer rules, copy the exported file into the same folder on the destination, then preview and confirm. StackPlus saves the previous rules as `item-rules.previous.properties` before replacing them.

### Fixes

- Breaking a chest after lowering the stack limit now preserves the full stack. For example, a stack of 1,000 items still drops all 1,000 if you lower the limit to 256.
- Local stack limits no longer affect container slots on servers without StackPlus or while waiting for server rules. Mod Menu explains when the controls are unavailable.
- The update checker now recognizes a stable release as newer than its beta with the same version number.

### Downloads

| Minecraft | Fabric build | Source code |
| --- | --- | --- |
| 26.4 | [stackplus-26.4-3.2.0.jar](https://github.com/RoxyCoding/stackplus/releases/download/3.2.0/stackplus-26.4-3.2.0.jar) | [26.4](https://github.com/RoxyCoding/stackplus/tree/adad7ffe89b10a11f5022e07e9e9ed3ce1003f75) |
| 26.4.1 | [stackplus-26.4.1-3.2.0.jar](https://github.com/RoxyCoding/stackplus/releases/download/3.2.0/stackplus-26.4.1-3.2.0.jar) | [26.4.1](https://github.com/RoxyCoding/stackplus/tree/a579ab7fe3caaff9105ed06f0c60de0042405a28) |

You can identify the revised JARs by the first 12 characters of their SHA-256 checksums. Look for `a5c9aacf606c` on 26.4 and `b3cbc424746f` on 26.4.1.

Choose the JAR for your Minecraft version. Both builds require Fabric Loader 0.20.1 or later, Fabric API, and Java 25 or later.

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
