package babricseasons.mixin.client;

import babricseasons.client.ClientSeasonState;
import babricseasons.client.SeasonChunkInvalidator;
import babricseasons.client.SeasonRenderWorldProvider;
import babricseasons.client.SeasonVisualContext;
import babricseasons.client.SeasonVisuals;
import babricseasons.season.Season;
import babricseasons.season.SeasonProfile;
import babricseasons.season.SeasonRules;
import babricseasons.season.SeasonWeatherContext;
import net.minecraft.block.material.Material;
import net.minecraft.client.Minecraft;
import net.minecraft.client.render.GameRenderer;
import net.minecraft.world.World;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.objectweb.asm.Opcodes;

@Mixin(GameRenderer.class)
public abstract class GameRendererMixin {
    @Shadow
    private float viewDistance;

    @Unique
    private Minecraft babricSeasons$client;

    /** Renderer-only cache sentinels; authoritative season is still world time. */
    @Unique
    private World babricSeasons$lastRenderWorld;

    @Unique
    private Season babricSeasons$lastRenderedSeason;

    @Unique
    private int babricSeasons$lastVisualAmbientDarkness = Integer.MIN_VALUE;

    @Unique
    private float babricSeasons$originalViewDistance;

    @Unique
    private boolean babricSeasons$fogDistanceChanged;

    @Inject(method = "<init>", at = @At("RETURN"))
    private void babricSeasons$captureClient(Minecraft client, CallbackInfo ci) {
        babricSeasons$client = client;
        ClientSeasonState.setFallbackWorld(client.world);
    }

    @Inject(method = "method_1844(F)V", at = @At("HEAD"), remap = false)
    private void babricSeasons$refreshSeasonVisuals(float tickDelta, CallbackInfo ci) {
        babricSeasons$refreshFallbackWorld();
        World world = babricSeasons$renderWorld();

        if (world != babricSeasons$lastRenderWorld) {
            babricSeasons$lastRenderWorld = world;
            babricSeasons$lastRenderedSeason = null;
            babricSeasons$lastVisualAmbientDarkness = Integer.MIN_VALUE;
        }

        if (!SeasonRules.isSeasonalWorld(world)) {
            return;
        }

        Season currentSeason;
        int currentAmbientDarkness;
        SeasonVisualContext.pushWorld(world);
        try {
            currentSeason = SeasonVisualContext.season(world);
            currentAmbientDarkness = SeasonVisuals.ambientDarkness(world, tickDelta);
        } finally {
            SeasonVisualContext.popWorld();
        }
        boolean rebuild = false;

        if (babricSeasons$lastRenderedSeason == null) {
            babricSeasons$lastRenderedSeason = currentSeason;
        } else if (currentSeason != babricSeasons$lastRenderedSeason) {
            babricSeasons$lastRenderedSeason = currentSeason;
            rebuild = true;
        }

        if (babricSeasons$lastVisualAmbientDarkness == Integer.MIN_VALUE) {
            babricSeasons$lastVisualAmbientDarkness = currentAmbientDarkness;
        } else if (currentAmbientDarkness != babricSeasons$lastVisualAmbientDarkness) {
            babricSeasons$lastVisualAmbientDarkness = currentAmbientDarkness;
            rebuild = true;
        }

        if (rebuild && babricSeasons$client != null
                && babricSeasons$client.worldRenderer instanceof SeasonChunkInvalidator invalidator) {
            invalidator.babricSeasons$invalidateSeasonChunks();
        }
    }

    /**
     * One GameRenderer frame owns one render-world season snapshot. Beta calls
     * updateSkyAndFogColors before renderWorld, so scoping only method_1840
     * would allow atmosphere and the world pass to observe different seasons
     * on a boundary tick. method_1841 encloses both operations.
     */
    @Inject(method = "method_1841(FJ)V", at = @At("HEAD"), remap = false)
    private void babricSeasons$enterRenderFrame(float tickDelta, long time, CallbackInfo ci) {
        babricSeasons$refreshFallbackWorld();
        SeasonVisualContext.pushWorld(babricSeasons$renderWorld());
    }

    @Inject(method = "method_1841(FJ)V", at = @At("RETURN"), remap = false)
    private void babricSeasons$leaveRenderFrame(float tickDelta, long time, CallbackInfo ci) {
        SeasonVisualContext.popWorld();
    }

    /**
     * These are actual render-pass world reads in Beta. Vanilla obtains them
     * from Minecraft.world even though the active WorldRenderer owns its own
     * World. Redirecting only these reads makes atmosphere and precipitation
     * follow the world that is actually being rendered. In the ordinary game
     * both references are identical, so vanilla behavior is unchanged.
     */
    @Redirect(
            method = "method_1852(F)V",
            at = @At(
                    value = "FIELD",
                    target = "Lnet/minecraft/client/Minecraft;field_2804:Lnet/minecraft/class_18;",
                    opcode = Opcodes.GETFIELD
            ),
            require = 1,
            remap = false
    )
    private World babricSeasons$atmosphereRenderWorld(Minecraft client) {
        return babricSeasons$renderPassWorld(client);
    }

    @Redirect(
            method = "method_1847(F)V",
            at = @At(
                    value = "FIELD",
                    target = "Lnet/minecraft/client/Minecraft;field_2804:Lnet/minecraft/class_18;",
                    opcode = Opcodes.GETFIELD
            ),
            require = 2,
            remap = false
    )
    private World babricSeasons$weatherRenderWorld(Minecraft client) {
        return babricSeasons$renderPassWorld(client);
    }

    @Unique
    private World babricSeasons$renderPassWorld(Minecraft client) {
        World world = babricSeasons$contextOrRenderWorld();
        return world != null ? world : client.world;
    }

    /**
     * Scales only normal atmospheric fog distance. Water/lava fog keeps its
     * dedicated vanilla density and is deliberately untouched.
     */
    @Inject(method = "method_1842(IF)V", at = @At("HEAD"), remap = false)
    private void babricSeasons$enterSeasonalFog(int mode, float tickDelta, CallbackInfo ci) {
        babricSeasons$fogDistanceChanged = false;
        World world = babricSeasons$contextOrRenderWorld();
        SeasonProfile profile = SeasonVisualContext.profile(world);
        if (profile == null || babricSeasons$cameraInFluid()) {
            return;
        }

        babricSeasons$originalViewDistance = viewDistance;
        viewDistance = viewDistance / profile.fogDensity();
        babricSeasons$fogDistanceChanged = true;
    }

    @Inject(method = "method_1842(IF)V", at = @At("RETURN"), remap = false)
    private void babricSeasons$leaveSeasonalFog(int mode, float tickDelta, CallbackInfo ci) {
        if (babricSeasons$fogDistanceChanged) {
            viewDistance = babricSeasons$originalViewDistance;
            babricSeasons$fogDistanceChanged = false;
        }
    }

    @Inject(method = "method_1847(F)V", at = @At("HEAD"), remap = false)
    private void babricSeasons$enterWeatherRender(float tickDelta, CallbackInfo ci) {
        World world = babricSeasons$contextOrRenderWorld();
        SeasonWeatherContext.push(world, SeasonVisualContext.snapshot(world));
    }

    @Inject(method = "method_1847(F)V", at = @At("RETURN"), remap = false)
    private void babricSeasons$leaveWeatherRender(float tickDelta, CallbackInfo ci) {
        SeasonWeatherContext.pop();
    }

    @Inject(method = "method_1846()V", at = @At("HEAD"), remap = false)
    private void babricSeasons$enterRainParticles(CallbackInfo ci) {
        // method_1846 is a live-world tick effect (particle/sound spawning),
        // called from updateCamera rather than the world render pass.
        World world = babricSeasons$client == null ? null : babricSeasons$client.world;
        SeasonWeatherContext.push(world);
    }

    @Inject(method = "method_1846()V", at = @At("RETURN"), remap = false)
    private void babricSeasons$leaveRainParticles(CallbackInfo ci) {
        SeasonWeatherContext.pop();
    }

    @Unique
    private World babricSeasons$contextOrRenderWorld() {
        World world = SeasonVisualContext.world();
        return world != null ? world : babricSeasons$renderWorld();
    }

    @Unique
    private World babricSeasons$renderWorld() {
        if (babricSeasons$client == null || babricSeasons$client.worldRenderer == null) {
            return null;
        }
        if (babricSeasons$client.worldRenderer instanceof SeasonRenderWorldProvider provider) {
            return provider.babricSeasons$renderWorld();
        }
        return null;
    }

    @Unique
    private void babricSeasons$refreshFallbackWorld() {
        ClientSeasonState.setFallbackWorld(babricSeasons$client == null ? null : babricSeasons$client.world);
    }

    @Unique
    private boolean babricSeasons$cameraInFluid() {
        return babricSeasons$client != null
                && babricSeasons$client.camera != null
                && (babricSeasons$client.camera.isInFluid(Material.WATER)
                || babricSeasons$client.camera.isInFluid(Material.LAVA));
    }
}
