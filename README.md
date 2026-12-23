# Babric Seasons

### 1.4.16 | Весна и оставшийся снег

Цвет травы, высокой травы и листвы в Верхнем мире теперь зависит не только от календаря. Весной в естественно снежной местности сохраняются приглушённые зимние оттенки. В тёплом биоме они ослабевают по мере исчезновения настоящего снега. Бесснежная равнина остаётся весенней. В ванильной Бете нет отдельного процесса «роста листьев»; меняется лишь оттенок при отрисовке.

Цвет смешивается после исходной биомной окраски. Для родной растительности рендер читает исходный флаг снежного биома на плавно интерполируемой сетке с шагом четыре блока и реальный снег в соседстве 3×3. Листва учитывает также доступную ей открытую землю до семи блоков ниже: более далёкий снег влияет слабее, сплошное непрозрачное перекрытие задерживает эффект. Обычная тень, дождь, вода и лёд сами по себе не считаются снегом. Рядом с аномально маленьким снежным биомом, попавшим между климатическими узлами, преимущество у фактического снежного покрытия. Высотный предел относится к стандартному миру Беты. В неизвестном BlockView не производится подстановка живого мира ради этой раскраски.

Границы проверки: логика размещения и таяния снежных слоёв, длительность дня, геймплей и сохранения не меняются. Трава в руке не привязывается к координатам персонажа. Проверена одиночка Babric с StationAPI 2.0.0-alpha.6.2 и Babric Weather 1.2.0. Снимки Memento и измерение Aether отдельно в игре не запускались. Процедурного «обследования всей карты» или работы каждый тик нет: маски живут только в области компиляции текущей сетки. В весеннем Верхнем мире обычное уведомление изменения блока, в том числе не-снега, может дополнительно коснуться соседней секции над ним; перерисовываются только затронутые очередью сетки. Не утверждаем, что производительность идентична 1.4.15 на всех машинах.

Сборка: Java 17+, `./gradlew build`. Этот репозиторий не включает бинарные сборки, диагностические кадры или игровой клиент. Человеческая перепроверка: на весеннем солнце сравнить открытые листья в заснеженной тундре с бесснежным лесом; в одном и том же лесу убрать снег под кроной и посмотреть на ту же листву, не меняя времени, положения или настроек.

**1.4.15:** сезонное небо теперь определяет солнечный свет и в симуляции, и на экране. Блоки, предмет в руке и мобы пользуются одним уровнем света; факел и дождь сохраняют свои ванильные правила. [Проверка в игре](docs/solar-1.4.15.md).

A deliberately small seasons mod for **Minecraft Beta 1.7.3** on **Babric/Fabric Loader**.

## Behavior

- Spring -> Summer -> Autumn -> Winter.
- Every season lasts exactly 24 Minecraft days.
- Season changes are immediate.
- Seasonal sky, grass, foliage, water, cloud coverage/color, fog color/density, sun color, sunrise/sunset color, daylight length, visual skylight strength, and weather character.
- In Winter, all precipitation-capable Overworld biomes receive snow. Vanilla cold/snow biomes also keep snow in Spring and Autumn, but receive rain in Summer. Dry biomes stay dry; vanilla snow placement remains authoritative, while a lightweight seasonal surface pass gradually freezes exposed still water in `SNOW` climates and thaws exposed snow/ice in `RAIN` climates.
- Nether and modded dimensions are left untouched.
- No phases, random season length, events, numeric temperature model, seasonal crops, smooth transitions, or ecology simulation.

There is no persisted season state. The season is calculated directly from `world.getTime()`.

## Seasonal visual profile

| Season | Day / night | Sunlight | Sky | Sun | Water | Sunrise / sunset |
| --- | --- | ---: | --- | --- | --- | --- |
| Spring | 12 min / 8 min | 100% | `#82B4F0` | `#FFF2BE` | `#3F76E4` | `#F6A56F` |
| Summer | 15 min / 5 min | 108% | `#6BA8FF` | `#FFD56B` | `#3388D6` | `#FF9A47` |
| Autumn | 10 min / 10 min | 90% | `#88A0BE` | `#F2B15C` | `#466F9C` | `#E87532` |
| Winter | 8 min / 12 min | 78% | `#A9BDD3` | `#DDE7F2` | `#637F91` | `#D38C9E` |

A Minecraft day still lasts exactly **24,000 ticks / 20 real minutes**. Babric Seasons remaps the Overworld celestial clock for simulation and rendering; it never speeds up or slows down `worldTime`.

Water uses the same **65% seasonal / 35% vanilla** RGB blend as vegetation. The Overworld applies the seasonal multiplier only to sunlight. The original game computes attenuation by weather, stores ambient darkness once per ordinary world tick, and combines light using max(block, sky minus darkness). Saved sky and block bytes and world time are not modified by the lighting feature.

## Seasonal atmosphere

| Season | Fog target | Fog density | Cloud tint | Weather character | Thunder chance per precipitation event |
| --- | --- | ---: | --- | --- | ---: |
| Spring | `#B8C9D2` | 1.05x | `#DCECF2` | frequent, shorter rain | 22% |
| Summer | `#C8DCF2` | 1.00x (vanilla distance) | `#FFF1D6` | long clear spells, short showers | 60% |
| Autumn | `#9FA9A5` | 1.10x | `#254F82` | long, persistent rain | 12% |
| Winter | `#C9D2D8` | 1.15x | `#6084A8` | regular snow periods | 0% |

Summer uses the untouched vanilla fog distance. The other seasons stay close to vanilla: Spring is about 95.2%, Autumn 90.9%, and Winter 87.0% of the vanilla far distance.

Base fog RGB is **60% seasonal target + 40% Beta's base vanilla fog color**; Beta then performs its own normal sky/render-distance/time/weather blending, preserving the horizon match. Fog density changes only normal atmospheric view distance; underwater/lava fog remains vanilla. Cloud tint is applied to the per-vertex colors that `Tessellator` receives while `WorldRenderer` is drawing clouds. Beta then still applies fixed-function OpenGL fog to those fragments. Since 1.4.9, Autumn/Winter therefore also use a cloud-pass-only fog color derived from the current dynamic sky and darkened with a milder 20% seasonal RGB tint; the normal atmospheric fog color is restored immediately after the cloud pass.

Weather timing uses vanilla `WorldProperties` state, not a custom persisted weather system:

- Spring: clear 5-30 min, rain 5-10 min.
- Summer: clear 40-100 min, rain 4-8 min.
- Autumn: clear 10-40 min, rain about 13-27 min.
- Winter: clear 15-50 min, snow 10-20 min.

When precipitation begins, thunder is rolled once for that event. Winter never starts thunderstorms.

## Seasonal surface climate

Precipitation and surface state use one shared mode derived from the **original vanilla biome precipitation capability + current season**:

| Vanilla biome type | Spring | Summer | Autumn | Winter |
| --- | --- | --- | --- | --- |
| ordinary rain biome | RAIN | RAIN | RAIN | SNOW |
| vanilla snowy/cold biome | SNOW | RAIN | SNOW | SNOW |
| dry biome | DRY | DRY | DRY | DRY |

The mode is seasonal, not the current weather event. Therefore a lake can keep freezing during a clear period of a `SNOW` season, and winter snow/ice can keep thawing during a clear period after the area enters a `RAIN` season.

- `SNOW`: Babric Seasons samples exposed surface water even during clear weather. Still **source water** becomes ice only when Beta's vanilla block-light rule allows freezing; nearby strong block light such as a torch prevents the conversion. Snow layers are still created only while precipitation is actually falling.
- `RAIN`: the same pass gradually turns exposed snow layers into air and exposed ice back into still water, whether or not rain is falling at that exact moment.
- `DRY`: no automatic freeze/thaw operation is added.

Only natural-style surface **snow layers**, **ice**, and exposed still source water participate. Snow blocks are not touched. The surface pass does not consume Beta's world RNG. Since **1.4.6**, each active chunk probes one surface column every 8 ticks and walks the 16x16 surface through a fixed shuffled permutation with chunk-specific phase/mask. The visible conversion is therefore scattered instead of row-by-row, while every continuously active surface column is still guaranteed a visit once per **2048 ticks** (about **102.4 seconds** at 20 TPS). Whole chunks are never rewritten at a season boundary.

**1.4.9 cloud pipeline fix:** the deeper diagnosis found two later/systemic mismatches that 1.4.8 did not address. First, Beta renders clouds with `GL_FOG` enabled; after texture × vertex color, linear fog blends each cloud fragment toward `GL_FOG_COLOR`, so distant clouds can lose almost all of their dark seasonal RGB and converge toward the brighter atmospheric fog. Second, the sky render was using Babric Seasons' remapped visual day/night clock while the cloud render was not, so a short Autumn/Winter day could make the sky and cloud brightness evaluate different times of day. 1.4.9 makes the cloud scope use the same visual clock as the sky and, for Autumn/Winter only, temporarily replaces the cloud pass's `GL_FOG_COLOR` with the current dynamic `World.getSkyColor(camera, tickDelta)` darkened by the same seasonal multipliers. The prior fog color is restored when the cloud pass ends. F3 reports both `v=...` and `fog=...:RRGGBB`.

**1.4.13 render-context architecture:** seasonal client visuals now follow the `World`/`BlockView` actually carried by the render pipeline. A nested `SeasonVisualContext` captures one immutable `SeasonSnapshot` for a `GameRenderer.renderFrame` and reuses it across atmosphere, sky, clouds, fog, terrain, water, vegetation, sunlight, and rendered precipitation. `WorldRenderer.world`, `ChunkBuilder.world`, direct `World` visual queries, `BlockRenderManager.blockView`, and vanilla `WorldRegion` ownership are the render authorities. Two vanilla Beta inconsistencies are corrected generically: render-frame atmosphere/snow and the `WorldRenderer` sky/cloud dimension guards use the renderer-owned world instead of a hardcoded `Minecraft.world`. The global live client world remains only a contextless fallback for APIs that expose no world/view at all, while the rain particle/sound tick remains live-world state. No StationAPI or third-party compatibility hook is required.

**1.4.11 cloud palette/granularity fix:** Spring and Summer now have visibly separate sky/sun palettes, all four seasons use distinct cloud hues, and the Autumn/Winter cloud-fog tint is reduced to 20% so distant clouds remain darker than the sky without becoming near-black. Seasonal cloud masks were rebuilt from a pixel-granular multi-scale field instead of the old 8x8 cells: Summer 22%, Spring 28%, Autumn 34%, Winter 40% coverage.

**1.4.10 LWJGL compatibility fix:** LWJGL 2.9.4 validates `GL11.glGetFloat(...)` with a conservative 16-float minimum buffer even for `GL_FOG_COLOR` (which returns four components). The cloud-pass fog snapshot now uses a 16-float direct query buffer, then narrows it to RGBA before restoration. This removes the startup/world-render crash introduced by the 1.4.9 cloud-only fog state snapshot without changing the cloud color/fog policy itself.

**1.4.8 cloud vertex fix:** 1.4.4-1.4.7 tinted `World.getCloudColor()` too early. 1.4.8 moved the seasonal multiplier to `Tessellator.color(float,float,float,float)`, which correctly changes cloud vertex color but was later found not to be the final pixel stage because fixed-function fog still runs afterwards.

**1.4.6 pacing/order fix:** 1.4.5 intentionally guaranteed one visit per column every 12.8 seconds, but its sequential 0..255 cursor made the conversion visibly sweep in rows and was too fast. 1.4.6 replaces that traversal with a deterministic shuffled permutation and an 8-tick per-chunk cadence, with neighboring chunks distributed across different cadence slots.

**1.4.5 runtime wiring fix:** versions 1.4.0-1.4.4 incorrectly attached this pass to `World.tickChunks()` (`method_292`). In Beta 1.7.3 that method is only chunk-source maintenance (`while (chunkSource.tick())`) and is not the per-world climate/random-tick loop; in the client it is used during world preparation rather than as the normal per-tick surface-weather pass. The real climate/random-tick pass is `World.manageChunkUpdatesAndEvents()` (`method_248`), which builds `activeChunks` and performs the weather surface checks. Because `method_292` is a valid method, Mixin loaded successfully and no error was logged even though the mechanic was wired to the wrong lifecycle. 1.4.5 moves both the weather context and surface pass to `method_248`. F3 now appends compact `Surf` counters so this wiring is directly observable.

## Requirements

- **JDK 21+ to run Gradle/Loom 1.15.3**.
- The produced mod bytecode targets **Java 17**.
- Minecraft Beta 1.7.3.
- Fabric Loader 0.17.3 or newer on the Babric toolchain.
- Internet access on the first Gradle build so Gradle/Loom/Minecraft dependencies can be resolved.

**StationAPI is not required by Babric Seasons.** It may coexist with the mod in the same instance.

## Runtime mixin strategy

Babric runs Beta 1.7.3 with BINY intermediary member names. Runtime-sensitive injection selectors therefore use the exact intermediary names from the pinned mapping `b1.7.3+4cbd9c8` with `remap = false`.

Version 1.4.13 keeps weather/biome logic on stable method boundaries and avoids redirects such as "find the `Biome.canSnow()` invocation inside `World.manageChunkUpdatesAndEvents`". It uses narrow field redirects only where Beta itself selects the wrong world for a render-local operation (`GameRenderer` atmosphere/snow and `WorldRenderer` sky/cloud dimension guards). Normal Minecraft has the same object in `Minecraft.world` and `WorldRenderer.world`, so the ordinary path is unchanged. No mixin refmap is used for these runtime-sensitive selectors.

**1.4.13 startup fix:** the field redirects now target the actual pinned BINY `b1.7.3+4cbd9c8` intermediary field, `Minecraft.field_2804:Lnet/minecraft/class_18;`. The previous 1.4.12 source accidentally used `field_26407825` from a different mapping revision, so Mixin correctly found zero bytecode targets. The redirects remain required and now encode the exact expected match counts (1 atmosphere, 2 rendered-precipitation, 1 sky guard, 1 cloud guard).

### 1.4.x precipitation, surface climate and fog pipeline

- Vanilla cold/snow biomes snow in Spring, Autumn, and Winter, and switch to rain only in Summer. Ordinary rain biomes snow only in Winter. Vanilla dry biomes remain dry.
- The same rule is exposed as a `DRY / RAIN / SNOW` surface-climate mode. Babric Seasons performs an explicit, symmetric active-chunk surface pass in both `SNOW` and `RAIN`: still source water freezes in `SNOW`, while exposed snow layers and ice thaw in `RAIN`. `DRY` leaves existing snow/ice alone. The pass is attached to Beta's actual `World.manageChunkUpdatesAndEvents()` (`method_248`), the method that builds `activeChunks` and runs weather/random block updates.
- Seasonal fog tint is applied at `World.getFogColor()` before Beta performs its normal render-distance/time/weather blending toward the current sky color. This keeps the vanilla horizon-matching pipeline intact and avoids the horizontal clear/fog-color seam caused by post-processing the final fog color.
- The experimental lower-sky-plane override from 1.3.1/1.3.2 was removed; it targeted the wrong layer and was not needed.

## Build

```bash
JAVA_HOME=/usr/lib/jvm/java-21-openjdk-amd64 \
PATH=/usr/lib/jvm/java-21-openjdk-amd64/bin:$PATH \
./gradlew clean build
```

The normal Loom output is generated under `build/libs/`. At the end of `build`, the remapped release JAR is also copied to:

```text
dist/
```

Run the lightweight verification tasks without producing a release JAR with:

```bash
./gradlew verifySeasonCycle verifyRenderContext
```

`verifyRenderContext` specifically checks identity-based nested render scopes and immutable snapshot reuse across a season boundary.

## Install

Copy the remapped `babric-seasons-1.4.15.jar` from `dist/` into the instance's `mods/` directory. Remove older Babric Seasons JARs first so only one version is present.

## Source layout

```text
src/main/java/babricseasons/season/       calendar, profiles and weather rules
src/main/java/babricseasons/client/       transient client render contexts/helpers
src/main/java/babricseasons/mixin/        common Minecraft weather integration
src/main/java/babricseasons/mixin/client/ client rendering integration
src/main/resources/                       Fabric metadata, mixin config, cloud textures
src/test/java/                            dependency-free smoke verification
docs/ARCHITECTURE.md                      exact integration boundaries
dist/                                     final release artifact after build
```

## Debug controls

- Open the vanilla F3 debug HUD to see `Season: <name> <day>/24 [F7 next]`.
- In singleplayer Overworld, press **F7** to jump instantly to the first day of the next season while preserving the current time of day.
- The F7 helper only changes vanilla `worldTime`; it does not create persistent mod state.
