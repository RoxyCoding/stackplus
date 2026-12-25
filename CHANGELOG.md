## StackPlus 3.2.0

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
| `/stackplus import` | Replaces item rules from that file while keeping the global limit and display preferences. |

Everyone can use `info`. The other three commands are for dedicated server administrators and world hosts. To transfer rules, copy the exported file into the same folder on the destination before importing. StackPlus saves the previous rules as `item-rules.previous.properties` before replacing them.

### Fixes

- Breaking a chest after lowering the stack limit now preserves the full stack. For example, a stack of 1,000 items still drops all 1,000 if you lower the limit to 256.
- Local stack limits no longer affect container slots on servers without StackPlus or while waiting for server rules. Mod Menu explains when the controls are unavailable.

### Downloads

| Minecraft | Fabric build | Source code |
| --- | --- | --- |
| 26.4 | [stackplus-26.4-3.2.0.jar](https://github.com/RoxyCoding/stackplus/releases/download/3.2.0/stackplus-26.4-3.2.0.jar) | [26.4](https://github.com/RoxyCoding/stackplus/tree/ca72f6f5ac598a9ac72393d9acb1ab612d7c1bd3) |
| 26.4.1 | [stackplus-26.4.1-3.2.0.jar](https://github.com/RoxyCoding/stackplus/releases/download/3.2.0/stackplus-26.4.1-3.2.0.jar) | [26.4.1](https://github.com/RoxyCoding/stackplus/tree/5deaf984c482e4485834b751b95ac466963f6136) |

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
