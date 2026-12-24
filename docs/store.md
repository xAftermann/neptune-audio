# Store page

NeptuneAudio, woldan wno91x xafterman xaeonn. Copyright 2026. All rights reserved.

The one text for Modrinth, CurseForge and the README. Change it here first, then copy it. The version notes come from `CHANGELOG.md` on their own.

| Field | Value |
|---|---|
| Name | NeptuneAudio |
| Summary | Water, sea, fire, storm and damage sounds, underwater acoustics and footprints, client side only. |
| License | All Rights Reserved |
| Environment | Client |
| Dependencies | none |
| Source | https://github.com/xAftermann/neptune-audio |
| Issues | https://github.com/xAftermann/neptune-audio/issues |
| Discord | https://discord.gg/6dAdB9UCun |

## Description

**NeptuneAudio** gives water, fire, storms and combat new sounds and changes how sound travels through the surface of water. It is the companion of [Neptune Shader](https://github.com/xAftermann/neptune-shader) and works without it as well.

### Features

- Items, blocks, arrows, TNT and boats sound by speed and weight when they fall into water
- Sea, storm and underwater ambience, muffled sounds between the two sides of the surface
- New sounds for fire, flint and steel, portals and every kind of damage
- Lightning with branching arcs, thunder that arrives later when it is far away, explosions with a shock ring and echo
- Sword, bow, shield and armor sounds, elytra wind
- Footprints, fireflies, falling leaves, desert dust, cold breath and cave drips
- With Neptune Shader every animal gets a coat of its own
- Every part has its own switch under Options, Music & Sounds, NeptuneAudio

### Install

1. Pick the file for your loader and Minecraft version, the file name says both
2. Put it into `.minecraft/mods`, nothing else is needed

### Compatibility

| Loader | Minecraft |
|---|---|
| Fabric (Loader 0.14 or newer, no Fabric API) | 1.14 to 26.4.1 |
| Forge | 1.17 to 26.4.1 |
| NeoForge | 1.20.2 to 26.4.1 |

Played on Fabric 1.21.1, together with Sound Physics Remastered, AmbientSounds 6, Presence Footsteps, Sodium and Iris. The other versions are built and checked against the game code, but not played yet. There are no footprints on 1.14.

### Network

The mod sends nothing to game servers. Once per start it asks Modrinth, or GitHub when Modrinth does not answer, whether a newer version is out and tells only you in the chat. It downloads nothing. `enableUpdateChecker` in `config/neptune_client.json` or Update Notice in the settings turns this off, then no request is made.

Questions, bugs and ideas: https://discord.gg/6dAdB9UCun
