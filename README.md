# NeptuneAudio

NeptuneAudio, woldan wno91x xafterman xaeonn. Copyright 2026. All rights reserved.

A client side mod for Fabric, Forge and NeoForge with new water, sea, fire, portal, storm, combat and damage sounds, footprints, lightning arcs and small effects in the air. It is the companion of [Neptune Shader](https://github.com/xAftermann/neptune-shader) and works without it as well.

**[Download](https://github.com/xAftermann/neptune-audio/releases/latest)** | **[Discord](https://discord.gg/6dAdB9UCun)** | **[Neptune Shader](https://github.com/xAftermann/neptune-shader)**

## Features

- **Falling into water:** items, blocks, TNT, arrows and boats sound by speed and weight. Anvils plunge and hit the bottom, sand and gravel scatter.
- **Diving:** calm when you walk in, louder with foam and bubbles when you jump from a height
- **Sea:** waves and breeze at the shore, rougher in a storm, muffled indoors, a deep hum under water
- **Footprints:** in sand, red sand, snow and mud, they fade after 15 seconds and sooner in rain
- **Fire and portals:** new sounds for flint and steel, fire, campfires and Nether portals, sparks from the flint
- **Damage:** own sounds for fire, lava, thorns, falls, drowning, cold, arrows, lightning, explosions, poison, wither and magic
- **Underwater acoustics:** water muffles sounds between the two sides of the surface
- **Lightning:** branching arcs with a white core and a violet blue halo, sparks where the bolt hits. Thunder arrives as late as sound needs to travel, 0.3 to 2 seconds: a crack and a thump close by, a deep rumble far away
- **Explosions:** a ring of pushed air, a flash of heat, embers and a boom that echoes with distance
- **Camera shake:** close lightning, explosions, hard landings, the dragon and the warden. Strength 0 to 2
- **Combat:** sword swings, the creak of a drawn bow, a heavier shield block, chainmail and plate armor while running, arrows that whiz past
- **Elytra:** wind that rises with speed, mist when you fly through the clouds
- **Air:** falling leaves, fireflies on clear nights, desert dust, Nether embers, violet dust in the End, cold breath, spray off a boat, drips in caves

Every part has its own switch under Options, Music & Sounds, NeptuneAudio, and in `config/neptune_client.json`. A `neptune_audio.json` from an older version is taken over once.

## Install

Pick the jar for your loader and Minecraft version from the release, the file name says both, for example `NeptuneAudio-1.3.0+fabric-1.21-1.21.1.jar`. Put it into `.minecraft/mods`. Nothing else is needed, Fabric API is not required.

| Loader | Minecraft |
|---|---|
| Fabric (Loader 0.14 or newer) | 1.14 to 26.4.1 |
| Forge | 1.17 to 26.4.1 |
| NeoForge | 1.20.2 to 26.4.1 |

Forge 1.14 to 1.16.5 is not supported, use the Fabric jar there. On 1.14 there are no footprints, everything else works.

The server does not need the mod and the mod sends no packets. It was tested together with Sound Physics Remastered, AmbientSounds 6, Presence Footsteps, Sodium and Iris in singleplayer. Servers are not tested yet.

## Discord

Questions, bugs, ideas and news about new versions: **https://discord.gg/6dAdB9UCun**

## Türkçe

Yalnızca istemcide çalışan bir Fabric, Forge ve NeoForge modu: suya düşme, dalış, deniz, ateş, portal, fırtına, savaş ve hasar için yeni sesler, kumda ve karda ayak izleri, dallanan yıldırımlar, patlama halkası, kamera sarsıntısı, ateş böcekleri, soğukta nefes ve mağara damlaları. [Neptune Shader](https://github.com/xAftermann/neptune-shader) ile birlikte tasarlandı, onsuz da çalışır.

Fabric'te 1.14 – 26.4.1, Forge'da 1.17 – 26.4.1, NeoForge'da 1.20.2 – 26.4.1 desteklenir. Loader'ına ve sürümüne uyan jar dosyasını (adında yazar) `.minecraft/mods` klasörüne koy, başka bir şey gerekmez. Fabric API şart değildir. Ayarlar Müzik ve Sesler ekranındaki NeptuneAudio düğmesinde ve `config/neptune_client.json` dosyasındadır.

Soru, hata ve öneriler için Discord: **https://discord.gg/6dAdB9UCun**

## Build

```
python tools/buildmod.py              every jar
python tools/buildmod.py forge-1.21   only some
python tools/checkmod.py              checks every jar against every release it is for
```

The source in `src` holds the code of every version, lines starting with `//? if` pick the version and loader, see the top of `tools/buildmod.py`. It needs a JDK 25, the builds for old versions also use the Java runtimes the Minecraft launcher installed and a JDK 17. The jars go into `dist`. All sounds are synthesized by `tools/watersounds.py` (numpy) and `tools/generate_neptune_sounds.py`, both need ffmpeg. No recordings are used.

## License

All rights reserved, see `LICENSE`. The Gradle wrapper files belong to Gradle (Apache 2.0) and are not part of the jar.
