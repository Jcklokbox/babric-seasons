package babricseasons.mixin;

import babricseasons.season.PrecipitationMode;
import babricseasons.season.Season;
import babricseasons.season.SeasonRules;
import babricseasons.season.SeasonSurfaceDiagnostics;
import babricseasons.season.SeasonSurfaceRules;
import babricseasons.season.SeasonWeatherContext;
import babricseasons.season.SeasonWeatherProfile;
import java.util.Random;
import java.util.Set;
import net.minecraft.block.Block;
import net.minecraft.util.math.ChunkPos;
import net.minecraft.world.LightType;
import net.minecraft.world.World;
import net.minecraft.world.WorldProperties;
import net.minecraft.world.biome.Biome;
import net.minecraft.world.biome.source.BiomeSource;
import net.minecraft.world.chunk.Chunk;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Keeps vanilla precipitation behavior, adds explicit gradual seasonal surface
 * freeze/thaw updates, and gives each season its own weather timing/thunder character.
 */
@Mixin(World.class)
public abstract class WorldMixin {
    @Shadow
    public boolean isRemote;

    @Shadow
    public Random random;

    @Shadow
    public WorldProperties properties;

    @Shadow
    protected float rainGradientPrev;

    @Shadow
    protected float rainGradient;

    @Shadow
    protected float thunderGradientPrev;

    @Shadow
    protected float thunderGradient;

    @Shadow
    protected int ticksSinceLightning;

    @Shadow
    private Set<ChunkPos> activeChunks;

    @Unique
    private Season babricSeasons$lastWeatherSeason;

    /**
     * Runtime-only cadence clock for the explicit seasonal surface pass. The
     * pure SeasonSurfaceRules helpers spread chunks across cadence slots and
     * shuffle each chunk's X/Z traversal without consuming World.random.
     */
    @Unique
    private long babricSeasons$surfaceTick;

    @Inject(method = "method_248()V", at = @At("HEAD"), remap = false)
    private void babricSeasons$enterWeatherTick(CallbackInfo ci) {
        SeasonWeatherContext.push((World) (Object) this);
    }

    /**
     * Runs around World.manageChunkUpdatesAndEvents (intermediary method_248),
     * which is Beta's real active-chunk/weather/random-tick pass. Older
     * Babric Seasons builds accidentally wrapped method_292 (tickChunks), a
     * tiny chunk-source maintenance method that never populates activeChunks;
     * that made the surface mechanic silently inert while all mixins still
     * applied successfully.
     *
     * Keeping the weather context open for method_248 also means vanilla's own
     * snow placement/freezing queries see the seasonal biome precipitation
     * mode. At RETURN the explicit surface pass provides the inverse thawing
     * path and deterministic clear-weather freezing:
     * - RAIN: exposed snow layer -> air and exposed ice -> still water;
     * - SNOW: exposed still source water -> ice when vanilla block-light rules
     *   allow freezing;
     * - DRY: no automatic surface conversion.
     */
    @Inject(method = "method_248()V", at = @At("RETURN"), remap = false)
    private void babricSeasons$finishWeatherTick(CallbackInfo ci) {
        try {
            babricSeasons$updateSeasonalSurface();
        } finally {
            SeasonWeatherContext.pop();
        }
    }

    @Unique
    private void babricSeasons$updateSeasonalSurface() {
        World world = (World) (Object) this;
        if (isRemote || !SeasonRules.isSeasonalWorld(world) || activeChunks == null || activeChunks.isEmpty()) {
            return;
        }

        BiomeSource biomeSource = ((DimensionBiomeSourceAccessor) (Object) world.dimension)
                .babricSeasons$getBiomeSource();
        if (biomeSource == null) {
            return;
        }

        SeasonSurfaceDiagnostics.recordPass(world, activeChunks.size());
        long surfaceTick = babricSeasons$surfaceTick++;

        for (ChunkPos chunkPos : activeChunks) {
            // Only one eighth of active chunks probe on a given tick. For each
            // fixed chunk, eligible probes advance through a shuffled 256-entry
            // permutation, so thaw/freeze appears as scattered patches rather
            // than a row-major monitor-style sweep.
            if (!SeasonSurfaceRules.shouldSample(surfaceTick, chunkPos.x, chunkPos.z)) {
                continue;
            }
            long sampleOrdinal = SeasonSurfaceRules.sampleOrdinal(surfaceTick, chunkPos.x, chunkPos.z);
            int localIndex = SeasonSurfaceRules.localColumnIndex(sampleOrdinal, chunkPos.x, chunkPos.z);
            int localX = localIndex & 15;
            int localZ = localIndex >>> 4;
            int x = chunkPos.x * 16 + localX;
            int z = chunkPos.z * 16 + localZ;

            Biome biome = biomeSource.getBiome(x, z);
            if (biome == null) {
                continue;
            }

            PrecipitationMode mode = babricSeasons$precipitationMode(world, biome);
            if (mode == PrecipitationMode.DRY) {
                continue;
            }

            babricSeasons$updateSurfaceColumn(world, chunkPos, localX, localZ, x, z, mode);
        }
    }

    @Inject(method = "method_245()V", at = @At("HEAD"), cancellable = true, remap = false)
    private void babricSeasons$seasonalWeatherCycles(CallbackInfo ci) {
        World world = (World) (Object) this;
        if (isRemote || !SeasonRules.isSeasonalWorld(world)) {
            return;
        }

        ci.cancel();

        Season season = SeasonRules.currentSeason(world);
        SeasonWeatherProfile weather = season.profile().weather();

        if (season != babricSeasons$lastWeatherSeason) {
            babricSeasons$lastWeatherSeason = season;
            babricSeasons$rebaseWeather(weather);
        }

        if (ticksSinceLightning > 0) {
            --ticksSinceLightning;
        }

        int rainTime = properties.getRainTime() - 1;
        properties.setRainTime(rainTime);
        if (rainTime <= 0) {
            boolean raining = !properties.getRaining();
            properties.setRaining(raining);

            if (raining) {
                properties.setRainTime(weather.randomPrecipitationTicks(random));
                babricSeasons$rollThunder(weather);
            } else {
                properties.setRainTime(weather.randomClearTicks(random));
                babricSeasons$stopThunder();
            }
        }

        if (properties.getThundering()) {
            if (!properties.getRaining()) {
                babricSeasons$stopThunder();
            } else {
                int thunderTime = properties.getThunderTime() - 1;
                properties.setThunderTime(thunderTime);
                if (thunderTime <= 0) {
                    babricSeasons$stopThunder();
                }
            }
        }

        rainGradientPrev = rainGradient;
        rainGradient = babricSeasons$approachWeatherGradient(
                rainGradient,
                properties.getRaining()
        );

        thunderGradientPrev = thunderGradient;
        thunderGradient = babricSeasons$approachWeatherGradient(
                thunderGradient,
                properties.getThundering()
        );
    }

    @Unique
    private PrecipitationMode babricSeasons$precipitationMode(World world, Biome biome) {
        boolean vanillaSnow;
        boolean vanillaRain;
        SeasonWeatherContext.beginVanillaBiomeQuery();
        try {
            vanillaSnow = biome.canSnow();
            vanillaRain = biome.canRain();
        } finally {
            SeasonWeatherContext.endVanillaBiomeQuery();
        }
        return SeasonRules.precipitationMode(world, vanillaSnow, vanillaRain);
    }

    @Unique
    private void babricSeasons$updateSurfaceColumn(
            World world,
            ChunkPos chunkPos,
            int localX,
            int localZ,
            int x,
            int z,
            PrecipitationMode mode
    ) {
        // Beta's weather pass uses the solid/liquid surface search here, not
        // the height-map-only getTopY(). The returned value is the first block
        // above the top solid/liquid surface. A snow layer can therefore occupy
        // surfaceY, while water/ice normally occupies surfaceY - 1.
        int surfaceY = world.getTopSolidBlockY(x, z);
        if (surfaceY < 0 || surfaceY >= 128) {
            return;
        }

        Chunk chunk = world.getChunk(chunkPos.x, chunkPos.z);
        if (chunk == null) {
            return;
        }

        int topId = chunk.getBlockId(localX, surfaceY, localZ);
        int belowY = surfaceY - 1;
        int belowId = belowY >= 0 ? chunk.getBlockId(localX, belowY, localZ) : 0;
        int belowMeta = belowY >= 0 ? chunk.getBlockMeta(localX, belowY, localZ) : 0;
        int blockLight = mode == PrecipitationMode.SNOW
                ? chunk.getLight(LightType.BLOCK, localX, surfaceY, localZ)
                : 0;

        if (mode == PrecipitationMode.RAIN) {
            // Do both when a snow layer sits on ice; otherwise the old
            // single-action table could make the ice wait for another full
            // sampling cycle after the snow layer disappeared.
            if (SeasonSurfaceRules.shouldMeltSnow(mode, topId == Block.SNOW.id)
                    && world.setBlock(x, surfaceY, z, 0)) {
                SeasonSurfaceDiagnostics.recordSnowMelt(world);
            }
            if (SeasonSurfaceRules.shouldMeltIce(mode, belowId == Block.ICE.id)
                    && world.setBlock(x, belowY, z, Block.WATER.id)) {
                SeasonSurfaceDiagnostics.recordIceMelt(world);
            }
            return;
        }

        if (SeasonSurfaceRules.shouldFreezeWater(
                mode,
                belowId == Block.WATER.id && belowMeta == 0,
                blockLight
        ) && world.setBlock(x, belowY, z, Block.ICE.id)) {
            SeasonSurfaceDiagnostics.recordFreeze(world);
        }
    }

    @Unique
    private void babricSeasons$rebaseWeather(SeasonWeatherProfile weather) {
        if (properties.getRaining()) {
            properties.setRainTime(weather.randomPrecipitationTicks(random));
            babricSeasons$rollThunder(weather);
        } else {
            properties.setRainTime(weather.randomClearTicks(random));
            babricSeasons$stopThunder();
        }
    }

    @Unique
    private void babricSeasons$rollThunder(SeasonWeatherProfile weather) {
        boolean thundering = weather.thunderChance() > 0.0F
                && random.nextFloat() < weather.thunderChance();
        properties.setThundering(thundering);
        properties.setThunderTime(thundering ? weather.randomThunderTicks(random) : 0);
    }

    @Unique
    private void babricSeasons$stopThunder() {
        properties.setThundering(false);
        properties.setThunderTime(0);
    }

    @Unique
    private static float babricSeasons$approachWeatherGradient(float value, boolean active) {
        value += active ? 0.01F : -0.01F;
        if (value < 0.0F) {
            return 0.0F;
        }
        return Math.min(value, 1.0F);
    }
}
