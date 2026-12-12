# AxoGPT

Minecraft Java 1.21.1 / Fabric companion prototype.

## In-game use

Use only this summon command:

`/axobot çağır`

It summons a tamed wolf named **AxoGPT**. The wolf is owned by the player, uses Minecraft's built-in owner-following and owner-defense behavior, and is saved with the world like other entities.

Chat examples:
- Say "selam" or "merhaba" for a greeting.
- Say "odun" for a playful, medium-stubborn reply.
- Say "ev yap" or "ev inşa et" to build a small starter hut near the player.

## Current scope — read before testing

This is an early playable prototype, not yet the complete autonomous AI companion. It does **not** currently mine resources, craft tools, manage hunger, plan complex routes, remember arbitrary coordinates in a separate memory system, or independently design/build any requested structure. The starter hut is a fixed small build triggered by chat text. Those systems need further implementation and in-game testing.

## Build

Requires Java 21, Minecraft 1.21.1, Fabric Loader and Fabric API.

GitHub Actions builds the mod JAR on pushes to main and uploads it as the `AxoGPT-Fabric-1.21.1` artifact.
