# Architecture

Babric Seasons 1.4.13 deliberately has no stored season state, manager, networking layer, configuration system, or StationAPI dependency.

```text
world.getTime()
      |
      v
 SeasonCycle
      |
      v
    Season -> SeasonProfile
      |
      +--> WorldMixin + BiomeWeatherMixin: seasonal weather schedule + DRY/RAIN/SNOW surface climate
      +--> SeasonVisualContext + SeasonSnapshot: render-world snapshot propagation
      +--> WorldRendererVisualMixin / WorldVisualQueryMixin: world-bound render scopes
      +--> ChunkBuilderVisualMixin / BlockRenderManagerVisualContextMixin: terrain/view scopes
      +--> BiomeSkyColorMixin: seasonal sky base color
      +--> GrassColorsMixin / FoliageColorsMixin: seasonal vegetation color
      +--> LiquidBlockMixin: seasonal water color from the rendered BlockView/world
      +--> TextureManagerMixin: scoped seasonal cloud textures + sun tint
      +--> DimensionVisualMixin: visual clock + sunrise/sunset tint
      +--> GameRendererMixin: render refresh + fog density + weather context
      +--> WorldAtmosphereMixin: world-bound seasonal base fog
      +--> MinecraftMixin: F3 season line + F7 debug season advance
```

## Calendar

Every season is 24 Minecraft days. A full year is 96 days. The transition is immediate at a season boundary.

- days 0-23: Spring
- days 24-47: Summer
- days 48-71: Autumn
- days 72-95: Winter
- day 96: Spring again

The calculation repeats forever from world time. Saving, loading, multiplayer time synchronization, and ordinary sleep/time advancement therefore need no persisted Babric Seasons-specific state.

## World boundary

Seasonal effects are enabled only when `world.dimension.id == 0`, the vanilla Overworld. Nether and modded dimensions keep their own environment.

## Render-world provenance and snapshot consistency

Version 1.4.13 removes the assumption that client visuals always describe the global live `Minecraft.world`. The visual architecture follows the world/view object carried by the render pipeline itself.

The central object is an immutable `SeasonSnapshot(worldTime, season, profile)`. `SeasonVisualContext` stores nested thread-local render frames containing the actual `World` plus one snapshot captured when that world first enters the current render chain. A nested scope for the **same `World` instance** reuses the existing snapshot. This guarantees that sky, clouds, fog, terrain colors, water, vegetation, sunlight, and rendered precipitation belonging to one view cannot observe different seasons if `worldTime` changes during the pass.

World provenance is resolved at the narrowest standard boundary that actually knows it:

- `WorldRenderer` uses its own `world` field for full world rendering, sky, and clouds. `GameRendererMixin` asks the active `WorldRenderer` for that field through an internal Babric Seasons bridge instead of treating `Minecraft.world` as render authority. The outer `GameRenderer.renderFrame` scope captures one snapshot before Beta computes `updateSkyAndFogColors` and keeps it through the world pass, so atmospheric setup and world rendering share one seasonal state.
- `ChunkBuilder` uses its own `world` field while compiling terrain display lists.
- `BlockRenderManager` opens a scope from its `BlockView`. A `World` resolves directly. Vanilla `WorldRegion` already stores its owning `World`, so a tiny internal mixin exposes that existing relation to the context resolver.
- `World.getSkyColor`, `World.getCloudColor`, and `World.getFogColor` open a scope on their receiver. Direct preview/offscreen callers therefore remain world-correct even when they invoke these visual queries without entering `WorldRenderer` first.
- `LiquidBlock.getColorMultiplier(BlockView, ...)` resolves from the actual `BlockView` passed to the call. Static APIs such as `GrassColors`, `FoliageColors`, and `Biome.getSkyColor` have no world parameter in Beta and therefore consume the surrounding render scope.
- Rendered precipitation receives the same `SeasonSnapshot` from `SeasonVisualContext` through `SeasonWeatherContext`, so `Biome.canSnow()` / `canRain()` cannot re-read a different season partway through one rendered view. Beta's `GameRenderer.renderSnow` normally hardcodes `Minecraft.world`; Babric Seasons redirects only that render-local read to the active renderer world. `GameRenderer.renderRain()` (`method_1846`) is a live-world particle/sound tick called from camera update rather than a render pass, so it deliberately stays bound to `Minecraft.world`.

Beta's `BlockView` contract has no owning-world or world-time accessor. For an arbitrary custom `BlockView` that does not expose an owner, Babric Seasons cannot infer a world without guessing. Such a view inherits the surrounding standard render scope. This is the general behavior expected for wrappers created inside a renderer/chunk pass.

`ClientSeasonState` is now deliberately only a **contextless fallback store**. It has no public `world()` render-state accessor. The live client world is consulted only when a visual API supplies neither a world/view nor an active render scope, preserving existing vanilla/UI behavior for inherently contextless calls. Normal world rendering does not use this fallback for seasonal state.

No StationAPI API, third-party integration, external override, preview registration, or mod-specific condition is involved. The propagation uses vanilla Beta render objects (`WorldRenderer`, `World`, `ChunkBuilder`, `BlockRenderManager`, `BlockView`, `WorldRegion`) and therefore follows whichever world those objects actually represent.

Two Beta render-local reads need correction at the boundary itself. `GameRenderer.updateSkyAndFogColors` reads `Minecraft.world` even though it is preparing the active `WorldRenderer` pass, and `WorldRenderer.renderSky` / `renderClouds` use `Minecraft.world` only for their Nether early-out despite using `WorldRenderer.world` for the actual colors/geometry. Babric Seasons narrowly redirects those field reads to the renderer-owned world. When the ordinary Minecraft renderer is in use the two world references are identical, so this does not change the normal path; when a standard renderer instance represents another world, all atmospheric components now follow that world consistently.

## Seasonal daylight without changing time

The authoritative day remains 24,000 ticks and the season remains exactly 24 such days. `worldTime` itself is never stretched.

Since 1.4.15 the common World celestial-angle method evaluates the original Beta curve on the seasonal time-of-day. The actual world time and time packets are unchanged. Spring, summer, autumn and winter daylight intervals remain 14,400, 18,000, 12,000 and 9,600 ticks. Non-Overworld dimensions run the original code unmodified.

Beta's own ambient-darkness calculation consumes the celestial angle and applies its normal rain/thunder attenuation. The profile multiplier is applied **once**, on return, and only to sunlight. Vanilla commits the resulting integer to the world at tick time and notifies the sky-dependent chunk rebuild queue. Nothing in the Seasons terrain compiler writes to the world now. The remaining whole-grid invalidation, only on a season change for vegetation tint, queues newly dirty chunks before marking them. Entity/held item, mob spawning and sunlight-burning behavior then consume the same ordinary world samples. There is no per-block reflection, crop of the light field or season-dependent update to saved nibbles.

Memento and Weather can still call `SeasonVisuals.ambientDarkness(World,float)`: it returns the committed integer for the supplied world rather than evaluating a potentially different sub-tick. During replay, reconstruction of historical lighting is the recording mod's job; the compatibility entry point does not mutate the live world.

## Local vegetation tint during spring thaw (1.4.16)

Grass, tall grass and leaves now apply the seasonal palette after the original biome colour interpolation. The optional StationAPI bridge keeps its coordinate cache on base biome colours only. Local snow, height and seasonal state therefore do not become stale entries in that cache. The three-by-three column footprint is anchored to the block being drawn, with a bounded canopy test and climate samples shared across section boundaries. The temporary cache is scoped to mesh construction; direct queries do not reuse cached snow across edits. Spring terrain notifications may refresh an additional section above an edited block if it can contain affected foliage.

This is a client rendering change. It does not change melt/freeze, precipitation, the day/night clock or gameplay light. Native comparison in a forest confirmed that partial snow gives an intermediate colour and removing the snow restores the same foliage colour without a world reload.

## Sun and sunrise/sunset

The sun texture itself is not replaced. When vanilla asks `TextureManager` for `/assets/terrain/sun.png` inside the sky-render scope, the current OpenGL color is changed to the season's sun RGB multiplied by the season sunlight factor. Vanilla rain alpha is preserved. The moon is explicitly reset to white and the renderer resets color state after the sky pass.

Season sun colors:

- Spring `#FFF2BE`
- Summer `#FFD56B`
- Autumn `#F2B15C`
- Winter `#DDE7F2`

`Dimension.getBackgroundColor(float, float)`, Beta's existing sunrise/sunset RGBA calculation, is left structurally intact; its RGB result is multiplied by a seasonal tint while preserving vanilla alpha:

- Spring `#F6A56F`
- Summer `#FF9A47`
- Autumn `#E87532`
- Winter `#D38C9E`

There is no separate sunrise/sunset duration. Those transitions remain part of each season's overall day interval.

## Water and vegetation colors

Grass, foliage, and water use the season profile as a 65% tint and preserve 35% of vanilla color variation.

Water targets `LiquidBlock.getColorMultiplier` and checks `Material.WATER`, so lava is never recolored.

Season water colors:

- Spring `#3F76E4`
- Summer `#3388D6`
- Autumn `#466F9C`
- Winter `#637F91`

## Seasonal precipitation and surface climate

The common rule is `PrecipitationMode`: `DRY`, `RAIN`, or `SNOW`. It is calculated from the current season plus the biome's **original vanilla** `canSnow()` / `canRain()` capabilities:

- ordinary rain biome: RAIN in Spring/Summer/Autumn, SNOW in Winter;
- vanilla snowy/cold biome: SNOW in Spring/Autumn/Winter, RAIN in Summer;
- vanilla dry biome: always DRY.

`BiomeWeatherMixin` uses that same mode while vanilla evaluates precipitation. Each weather operation has a world-bound snapshot; client weather rendering receives the current render snapshot, while gameplay/server weather captures from its authoritative `World` at operation entry. Rendering, snow placement and the surface-climate mechanics therefore share one matrix without mutating global biome objects.

### Unified active-chunk surface pass

Babric Seasons performs an explicit seasonal surface pass on the authoritative non-remote Overworld. Since 1.4.5 it runs at the end of `World.manageChunkUpdatesAndEvents()` (`method_248`), which is Beta's actual active-chunk/weather/random-tick pass. Since 1.4.6, a fixed active chunk is sampled only once every **8 ticks**. Chunk hashes distribute those probes across eight cadence slots, so the entire loaded area does not update on the same tick.

The selected local X/Z column is not row-major. `SeasonSurfaceRules` maps each sequential per-chunk sample ordinal through a fixed shuffled 256-entry permutation plus a chunk-specific phase/mask. No values are consumed from `World.random`, every 256 eligible probes still cover all 256 local columns exactly once, and the visible thaw/freeze pattern is spatially scattered instead of a scan line.

The probe intentionally follows Beta's own weather-surface geometry:

1. choose the chunk's next shuffled local X/Z column from the deterministic 256-entry traversal;
2. call `World.getTopSolidBlockY(x, z)` (`method_228`), the solid/liquid surface search used by Beta's weather logic;
3. inspect the returned top position plus the solid/liquid block immediately below it;
4. derive `PrecipitationMode` from the biome's **raw vanilla** snow/rain flags and the current season;
5. apply the conversions allowed by the current mode.

Decisions, cadence, and shuffled column traversal are centralized in the pure `SeasonSurfaceRules` helpers:

- `RAIN` + exposed `Block.SNOW` layer -> air;
- `RAIN` + exposed `Block.ICE` -> still `Block.WATER`;
- `SNOW` + exposed still source `Block.WATER` -> `Block.ICE` when block light at the exposed surface is below 10;
- `DRY` -> no conversion.

Snow blocks are never targeted. If a snow layer sits on ice in a `RAIN` climate, both the layer and the exposed ice are thawed during the same column visit. New snow layers themselves remain vanilla behavior and are created only during actual precipitation.

The block-light condition deliberately mirrors Beta's freeze rule, so a sufficiently bright nearby torch prevents water from freezing. The `SNOW` conversion does **not** require current snowfall: the seasonal climate mode is enough.

At 20 TPS, a continuously active chunk completes a full surface traversal in `256 * 8 / 20 = 102.4` seconds. The shuffled permutation prevents row-wise melting/freezing, while per-chunk cadence phases prevent neighboring chunks from changing in lockstep. This is intentionally much slower than 1.4.5's 12.8-second full traversal.

### Why 1.4.0-1.4.4 looked inert

The first 1.4.0 implementation had two concrete defects:

- thawing only attempted a chunk sample once every 16 ticks, giving one isolated block a mean hit time of roughly `16 * 256 / 20 = 204.8` seconds;
- the custom thaw probe used `World.getTopY()` (`method_222`) instead of Beta's solid/liquid surface search `World.getTopSolidBlockY()` (`method_228`).

It also delegated freezing entirely to the indirect seasonal `Biome.canSnow()` context. Version 1.4.1 attempted to remove those weak points, but versions 1.4.1-1.4.4 still had a more fundamental runtime-wiring bug: the pass was injected into `method_292` (`tickChunks`), which in Beta 1.7.3 only performs chunk-source maintenance (`while (chunkSource.tick())`) and is not the normal per-tick active-chunk/weather loop. Version 1.4.5 moves the context and surface pass to `method_248` (`manageChunkUpdatesAndEvents`), the exact method that clears/populates `activeChunks`, runs weather surface checks, and random-ticks blocks. Because `method_292` was a valid method, the old mixin applied without errors, which is why the bug was silent.

`DRY` deliberately performs no automatic surface conversion. This keeps deserts and other dry biomes from becoming an implicit heat source for player-placed or imported snow/ice.

## Fog and atmosphere

Seasonal fog color is injected at the **base fog source**, `World.getFogColor(float)`, not after Beta has calculated its final renderer fog. The base blend is 60% seasonal target and 40% vanilla base fog. Beta's own `GameRenderer.updateSkyAndFogColors` then remains authoritative for render-distance blending toward the current sky color, night/weather darkening, anaglyph conversion, and the framebuffer clear color. Its world input is the world owned by the active `WorldRenderer`, which is identical to `Minecraft.world` in the normal client path.

This ordering is important. Beta relies on its final fog color converging toward the current sky color at the horizon. Recoloring the already-final `fogRed/fogGreen/fogBlue` after that step (the 1.3.0-1.3.2 approach) broke that invariant and exposed a horizontal clear/fog-color seam where distant terrain was absent. Version 1.3.3 removes that post-processing entirely. The experimental `Dimension.hasGround()` lower-sky override from 1.3.1/1.3.2 is also removed because it targeted a different layer and did not fix the cause.

Seasonal fog targets/density multipliers:

- Spring: `#B8C9D2`, 1.05x density
- Summer: `#C8DCF2`, 1.00x density (vanilla fog distance)
- Autumn: `#9FA9A5`, 1.10x density
- Winter: `#C9D2D8`, 1.15x density

The density scalar is implemented as `effectiveViewDistance = vanillaViewDistance / fogDensity`. Summer is the calibration anchor at `1.00`, so it exactly preserves vanilla fog distance. v1.4.5 intentionally keeps the other seasons close to vanilla (Spring 95.2%, Autumn 90.9%, Winter 87.0% of vanilla distance) because larger multipliers made Beta's linear fog visually overwhelming.

Density is implemented by temporarily scaling `GameRenderer.viewDistance` only while Beta applies normal atmospheric fog. The original value is restored immediately. Water and lava fog are detected from the camera entity and left untouched.

## Weather schedule

`WorldMixin` replaces only the vanilla Overworld weather timer scheduler (`World.updateWeatherCycles`) on the authoritative non-remote world. It continues to store rain/thunder booleans and timers in vanilla `WorldProperties`; there is no custom saved weather state. The vanilla 0.01-per-tick rain/thunder gradient remains intact.

Season timing policy:

- Spring: clear 6,000-36,000 ticks; rain 6,000-12,000; 22% thunder chance; thunder 1,800-4,800 ticks.
- Summer: clear 48,000-120,000; rain 4,800-9,600; 60% thunder chance; thunder 2,400-6,000 ticks.
- Autumn: clear 12,000-48,000; rain 16,000-32,000; 12% thunder chance; thunder 1,800-3,600 ticks.
- Winter: clear 18,000-60,000; snow 12,000-24,000; thunder disabled.

Thunder is rolled once when a precipitation event begins. This makes summer precipitation comparatively rare but often stormy, while spring is wetter overall and winter has no thunderstorms. On a season boundary the existing vanilla weather state is kept, but its remaining timer is rebased to the new season's ranges so F7/debug jumps and ordinary boundaries take effect immediately.

## Clouds

Each profile declares `cloudDensity`. Four deterministic 256x256 classpath textures use the same tileable multi-scale pixel field with different coverage thresholds. Version 1.4.11 replaces the old 8x8-cell masks (which collapsed into a handful of giant connected slabs) with pixel-granular masks whose coverage remains close to Beta's fragmented cloud language: Summer 22%, Spring 28%, Autumn 34%, Winter 40%. `TextureManagerMixin` substitutes the seasonal path when the renderer asks for either `/environment/clouds.png` or `/assets/environment/clouds.png`; Beta's original cloud geometry and movement are otherwise untouched.

The old 1.4.4-1.4.7 implementation tinted `World.getCloudColor(float)` too early. 1.4.8 moved the seasonal multiplier to the actual cloud `Tessellator.color(float,float,float,float)` (`method_1690`) calls, which correctly changes vertex RGB. A full pipeline audit then found the missing later stage: Beta renders clouds while fixed-function `GL_FOG` is enabled, so after texture × vertex color the fragment is still blended toward `GL_FOG_COLOR`. At long distance that fog color can completely replace the dark vertex color.

`WorldRendererVisualMixin` therefore owns the full cloud-pass state. In 1.4.11 the cloud-only fog tint is deliberately milder (20% seasonal tint strength) than the vertex tint (55%), preventing distant Autumn/Winter fragments from collapsing toward near-black while still keeping them below the current dynamic sky. It opens a cloud-only scope around `WorldRenderer.renderClouds` (`method_1552`) and `renderFancyClouds` (`method_1556`). That cloud scope now also pushes the same visual-time context used by `renderSky`, fixing a second mismatch where Autumn/Winter sky brightness followed the shortened seasonal day while `World.getCloudColor()` still followed vanilla 12/12 time. `TessellatorCloudColorMixin` preserves Beta's time/weather and fancy-face shading while applying the seasonal 55% RGB multiplier to vertices. In Autumn/Winter, the outer cloud scope additionally snapshots the current OpenGL `GL_FOG_COLOR`, computes the current `World.getSkyColor(camera, tickDelta)` under that same visual clock, darkens the dynamic sky RGB with a milder 20% per-channel seasonal tint, installs it as the cloud-only fog target, then restores the previous fog color on exit. A depth counter makes the normal `renderClouds -> renderFancyClouds` nesting save/restore GL state exactly once. Thus near clouds stay seasonally tinted, cloud/sky brightness share one clock, and distant clouds converge toward a darker version of the current sky instead of the brighter atmospheric fog.

LWJGL 2.9.4 note: `GL11.glGetFloat(GL_FOG_COLOR, ...)` performs a conservative buffer-size check and requires at least 16 remaining floats even though `GL_FOG_COLOR` itself returns only four RGBA components. `SeasonCloudFogBuffers` therefore gives the query a 16-float direct buffer, then narrows the saved result to four components before restoring it with `glFog`. The seasonal upload buffer remains four floats.

Seasonal vertex tints in 1.4.11:

- Spring `#DCECF2` — cool white
- Summer `#FFF1D6` — warm ivory
- Autumn `#254F82` — muted slate blue
- Winter `#6084A8` — lighter cold blue-gray

## Mixin mapping strategy

The project pins BINY `b1.7.3+4cbd9c8`. Runtime-sensitive selectors are written directly in that mapping's intermediary namespace and explicitly use `remap = false`. Version 1.4.13 uses boundary injections for state propagation plus two narrowly scoped `@Redirect` groups for Beta's own render-local `Minecraft.world` field reads: `GameRenderer.updateSkyAndFogColors` / `renderSnow`, and the Nether guards in `WorldRenderer.renderSky` / `renderClouds`. There is no call-site redirect into biome/weather logic, no `@ModifyArg`, and no refmap.

For this pinned mapping, `Minecraft.world` is exactly `field_2804:Lnet/minecraft/class_18;`. `GameRenderer` is `class_555`; `updateSkyAndFogColors` is `method_1852(F)V` and contains one matching `GETFIELD`, while `renderSnow` is `method_1847(F)V` and contains two. The redirects declare `require = 1` and `require = 2` respectively. `WorldRenderer.renderSky` (`method_1539(F)V`) and `renderClouds` (`method_1552(F)V`) each contain one matching read and declare `require = 1`. These selectors deliberately bypass refmap translation with `remap = false`; seeing `No refMap loaded` in an injection failure is therefore diagnostic context, not an expected dependency. A selector must match the pinned intermediary bytecode directly.
 `MixinSelectorSmokeTest` is wired into `check` and guards this exact pinned selector contract, including the four `field_2804` targets and the absence of the stale 1.4.12 field name.

Important additional 1.3.x/1.4.x selectors:

- `BlockRenderManager.render(Block, int, int, int)` -> `method_57(Lnet/minecraft/class_17;III)Z`
- `World.getSkyColor(Entity, float)` -> `method_279(Lnet/minecraft/class_57;F)Lnet/minecraft/class_26;`
- `World.getCloudColor(float)` -> `method_282(F)Lnet/minecraft/class_26;`
- `WorldRenderer.renderSky` -> `method_1539(F)V`
- `WorldRenderer.renderClouds` -> `method_1552(F)V`
- `GameRenderer.renderFrame` -> `method_1841(FJ)V`
- `GameRenderer.renderSnow` -> `method_1847(F)V`
- `GameRenderer.updateSkyAndFogColors` -> `method_1852(F)V`
- `Minecraft.world` -> `field_2804:Lnet/minecraft/class_18;` (only the audited render-local redirects above)
- `Dimension.getTimeOfDay` -> `method_1771(JF)F`
- `Dimension.getBackgroundColor` -> `method_1761(FF)[F`
- `ChunkBuilder.rebuild` -> `method_296()V`
- `LiquidBlock.getColorMultiplier` (override of Block method) -> `method_1600(Lnet/minecraft/class_14;III)I`
- `World.updateWeatherCycles` -> `method_245()V`
- `World.getFogColor` -> `method_284(F)Lnet/minecraft/class_26;`
- `WorldRenderer.renderFancyClouds` -> `method_1556(F)V`
- `Tessellator.color(float,float,float,float)` -> `method_1690(FFFF)V`
- `GameRenderer.applyFog` -> `method_1842(IF)V`
- `World.manageChunkUpdatesAndEvents` / active weather + random-tick pass -> `method_248()V`
- `World.tickChunks` / chunk-source maintenance only -> `method_292()V` (not a weather pass)
- `World.getTopSolidBlockY` / solid-liquid surface probe -> `method_228(II)I`
- `Chunk.getBlockId` -> `method_859(III)I`
- `Chunk.getBlockMeta` -> `method_875(III)I`
- `Chunk.getLight` -> `method_864(Lnet/minecraft/class_56;III)I`
- `Dimension.biomeSource` -> `field_2174` (exact accessor for common surface logic)

## Debug support

`MinecraftMixin` appends a compact season marker to the vanilla world-debug string that is already displayed by F3:

```text
Season: Spring 1/24 [F7 next] | Surf p=... c=... sm=... im=... fr=... | Cld v=... mul=... fog=...:RRGGBB
```

`Surf` is a runtime wiring diagnostic: `p` is completed seasonal surface passes in the current season, `c` is the most recent active-chunk count, `sm`/`im` are snow/ice melts, and `fr` is water freezes. Counters reset on a season change. `Cld v` counts cloud vertex-color interceptions; in Autumn/Winter `fog` counts cloud-pass fog overrides and prints the actual darkened dynamic-sky fog RGB. Spring/Summer report `fog=vanilla`.

In singleplayer Overworld, F7 advances `worldTime` to the first day of the next season while preserving the current time-of-day tick. The key is edge-triggered, disabled while a GUI screen is open, disabled in multiplayer, and disabled outside dimension 0. This is a testing convenience only; it creates no saved Babric Seasons state.
