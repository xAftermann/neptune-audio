# NeptuneAudio

NeptuneAudio, woldan wno91x xafterman xaeonn. Copyright 2026. All rights reserved.

A client side Fabric mod with new water, sea, fire, portal and damage sounds and footprints. It is the companion of [Neptune Shader](https://github.com/xAftermann/neptune-shader) and works without it as well.

**[Download](https://github.com/xAftermann/neptune-audio/releases/latest)** | **[Discord](https://discord.gg/6dAdB9UCun)** | **[Neptune Shader](https://github.com/xAftermann/neptune-shader)**

## Features

- **Falling into water:** items, blocks, TNT, arrows and boats sound by speed and weight. Anvils plunge and hit the bottom, sand and gravel scatter.
- **Diving:** calm when you walk in, louder with foam and bubbles when you jump from a height
- **Sea:** waves and breeze at the shore, rougher in a storm, muffled indoors, a deep hum under water
- **Footprints:** in sand, red sand, snow and mud, they fade after 15 seconds and sooner in rain
- **Fire and portals:** new sounds for flint and steel, fire, campfires and Nether portals, sparks from the flint
- **Damage:** own sounds for fire, lava, thorns, falls, drowning, cold, arrows, lightning, explosions, poison, wither and magic
- **Underwater acoustics:** water muffles sounds between the two sides of the surface

Every part has its own switch under Options, Music & Sounds, NeptuneAudio, and in `config/neptune_audio.json`.

## Install

1. Minecraft 1.21 or 1.21.1 with Fabric Loader 0.16 or newer
2. Put [Fabric API](https://modrinth.com/mod/fabric-api) and `NeptuneAudio-*.jar` into `.minecraft/mods`

The server does not need the mod and the mod sends no packets. It was tested together with Sound Physics Remastered, AmbientSounds 6, Presence Footsteps, Sodium and Iris in singleplayer. Servers are not tested yet.

## Discord

Questions, bugs, ideas and news about new versions: **https://discord.gg/6dAdB9UCun**

## Türkçe

Yalnızca istemcide çalışan bir Fabric modu: suya düşme, dalış, deniz, ateş, portal ve hasar için yeni sesler, kumda ve karda ayak izleri. [Neptune Shader](https://github.com/xAftermann/neptune-shader) ile birlikte tasarlandı, onsuz da çalışır.

Jar dosyasını Fabric API ile birlikte `.minecraft/mods` klasörüne koy. Ayarlar Müzik ve Sesler ekranındaki NeptuneAudio düğmesindedir.

Soru, hata ve öneriler için Discord: **https://discord.gg/6dAdB9UCun**

## Build

```
python tools/buildmod.py
```

It needs a JDK 21 or newer and puts the jar into `dist`. All sounds are synthesized by `tools/watersounds.py` (numpy) and `tools/generate_neptune_sounds.py`, both need ffmpeg. No recordings are used.

## License

All rights reserved, see `LICENSE`. The Gradle wrapper files belong to Gradle (Apache 2.0) and are not part of the jar.
