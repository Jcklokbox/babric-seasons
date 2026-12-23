package babricseasons.mixin.client;

import babricseasons.client.SeasonChunkInvalidator;
import babricseasons.client.SeasonRenderWorldProvider;
import babricseasons.client.SeasonCloudDiagnostics;
import babricseasons.client.SeasonCloudFogBuffers;
import babricseasons.client.SeasonCloudFogColor;
import babricseasons.client.SeasonVisualContext;
import babricseasons.season.Season;
import babricseasons.season.SeasonRules;
import java.nio.FloatBuffer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.render.WorldRenderer;
import net.minecraft.client.render.chunk.ChunkBuilder;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;
import org.lwjgl.opengl.GL11;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.objectweb.asm.Opcodes;

/** Opens seasonal render scopes, owns cloud-pass fog state, and exposes chunk invalidation. */
@Mixin(WorldRenderer.class)
public abstract class WorldRendererVisualMixin implements SeasonChunkInvalidator, SeasonRenderWorldProvider {
    @Unique
    private static final int babricSeasons$GL_FOG_COLOR = 2918;

    @Shadow
    private World world;

    @Shadow
    private Minecraft client;

    @Shadow
    private ChunkBuilder[] chunks;

    @Shadow private java.util.List<ChunkBuilder> dirtyChunks;

    @Unique
    private int babricSeasons$cloudRenderDepth;

    @Unique
    private boolean babricSeasons$cloudFogOverridden;

    @Unique
    private FloatBuffer babricSeasons$previousFogColor;

    @Unique
    private FloatBuffer babricSeasons$seasonalCloudFogColor;

    // The sample footprint is one horizontal neighbour (already covered by Beta)
    // and up to seven blocks below a leaf. A snow/obstruction update must also
    // rebuild the canopy above it even when it is in a different 16-high mesh.
    // The vanilla queue coalesces repeatedly notified and already dirty builders.
    @ModifyArg(method = {"method_1149(III)V", "method_1150(IIIIII)V"},
            at = @At(value = "INVOKE", target = "Lnet/minecraft/class_471;method_1543(IIIIII)V"),
            index = 4, remap = false)
    private int babricSeasons$includeCanopyAfterLocalEdit(int expandedTop) {
        if (expandedTop >= 127 || ((expandedTop ^ (expandedTop + 6)) >> 4) == 0) return expandedTop;
        return SeasonRules.isSeasonalWorld(world) && SeasonRules.currentSeason(world) == Season.SPRING
                ? Math.min(127, expandedTop + 6) : expandedTop;
    }

    /**
     * Beta's sky/cloud entry checks incorrectly dereference Minecraft.world
     * even though WorldRenderer already owns the world it renders. Use that
     * renderer-owned world for these render-local checks.
     */
    @Redirect(
            method = "method_1539(F)V",
            at = @At(
                    value = "FIELD",
                    target = "Lnet/minecraft/client/Minecraft;field_2804:Lnet/minecraft/class_18;",
                    opcode = Opcodes.GETFIELD
            ),
            require = 1,
            remap = false
    )
    private World babricSeasons$skyDimensionWorld(Minecraft client) {
        return babricSeasons$rendererWorldForDimensionCheck(client);
    }

    @Redirect(
            method = "method_1552(F)V",
            at = @At(
                    value = "FIELD",
                    target = "Lnet/minecraft/client/Minecraft;field_2804:Lnet/minecraft/class_18;",
                    opcode = Opcodes.GETFIELD
            ),
            require = 1,
            remap = false
    )
    private World babricSeasons$cloudDimensionWorld(Minecraft client) {
        return babricSeasons$rendererWorldForDimensionCheck(client);
    }

    @Unique
    private World babricSeasons$rendererWorldForDimensionCheck(Minecraft client) {
        return world != null ? world : client.world;
    }

    @Inject(method = "method_1539(F)V", at = @At("HEAD"), remap = false)
    private void babricSeasons$enterSky(float tickDelta, CallbackInfo ci) {
        SeasonVisualContext.pushSky(world, tickDelta);
    }

    @Inject(method = "method_1539(F)V", at = @At("RETURN"), remap = false)
    private void babricSeasons$leaveSky(float tickDelta, CallbackInfo ci) {
        GL11.glColor4f(1.0F, 1.0F, 1.0F, 1.0F);
        SeasonVisualContext.popSky();
    }

    @Inject(method = "method_1552(F)V", at = @At("HEAD"), remap = false)
    private void babricSeasons$enterClouds(float tickDelta, CallbackInfo ci) {
        SeasonVisualContext.pushClouds(world);
        babricSeasons$enterCloudFog(tickDelta);
    }

    @Inject(method = "method_1552(F)V", at = @At("RETURN"), remap = false)
    private void babricSeasons$leaveClouds(float tickDelta, CallbackInfo ci) {
        babricSeasons$leaveCloudFog();
        SeasonVisualContext.popClouds();
    }

    @Inject(method = "method_1556(F)V", at = @At("HEAD"), remap = false)
    private void babricSeasons$enterFancyClouds(float tickDelta, CallbackInfo ci) {
        SeasonVisualContext.pushClouds(world);
        babricSeasons$enterCloudFog(tickDelta);
    }

    @Inject(method = "method_1556(F)V", at = @At("RETURN"), remap = false)
    private void babricSeasons$leaveFancyClouds(float tickDelta, CallbackInfo ci) {
        babricSeasons$leaveCloudFog();
        SeasonVisualContext.popClouds();
    }

    /**
     * Beta draws clouds with GL_FOG enabled. At long distance the cloud fragment
     * therefore converges to GL_FOG_COLOR and can completely lose its dark
     * vertex tint. Autumn/Winter override only that fog color for the duration
     * of the cloud pass, making distant clouds converge toward a darkened copy
     * of the current dynamic sky instead of the much brighter atmospheric fog.
     *
     * renderClouds() calls renderFancyClouds() internally when fancy graphics
     * are enabled, hence the depth counter: GL state is saved/restored exactly
     * once for both the normal and nested fancy paths.
     */
    @Unique
    private void babricSeasons$enterCloudFog(float tickDelta) {
        if (babricSeasons$cloudRenderDepth++ != 0) {
            return;
        }

        babricSeasons$cloudFogOverridden = false;
        if (!SeasonRules.isSeasonalWorld(world) || client == null || client.camera == null) {
            return;
        }

        Season season = SeasonVisualContext.season(world);
        if (!SeasonCloudFogColor.overridesFog(season)) {
            return;
        }

        Vec3d sky = world.getSkyColor(client.camera, tickDelta);
        if (sky == null) {
            return;
        }

        float red = SeasonCloudFogColor.red((float) sky.x, season);
        float green = SeasonCloudFogColor.green((float) sky.y, season);
        float blue = SeasonCloudFogColor.blue((float) sky.z, season);

        babricSeasons$ensureCloudFogBuffers();
        // LWJGL 2.9.4 conservatively requires 16 remaining floats for every
        // glGetFloat call, even though GL_FOG_COLOR itself returns only RGBA.
        // Keep the query buffer at 16 for the read, then narrow it to four
        // components before restoring it with glFog.
        GL11.glGetFloat(
                babricSeasons$GL_FOG_COLOR,
                SeasonCloudFogBuffers.prepareForQuery(babricSeasons$previousFogColor)
        );
        SeasonCloudFogBuffers.prepareQueriedColor(babricSeasons$previousFogColor);

        GL11.glFog(
                babricSeasons$GL_FOG_COLOR,
                SeasonCloudFogBuffers.putColor(
                        babricSeasons$seasonalCloudFogColor, red, green, blue, 1.0F
                )
        );

        babricSeasons$cloudFogOverridden = true;
        SeasonCloudDiagnostics.recordFogPass(season, red, green, blue);
    }

    @Unique
    private void babricSeasons$leaveCloudFog() {
        if (babricSeasons$cloudRenderDepth <= 0) {
            babricSeasons$cloudRenderDepth = 0;
            return;
        }
        if (--babricSeasons$cloudRenderDepth != 0) {
            return;
        }

        if (babricSeasons$cloudFogOverridden) {
            GL11.glFog(
                    babricSeasons$GL_FOG_COLOR,
                    SeasonCloudFogBuffers.prepareQueriedColor(babricSeasons$previousFogColor)
            );
            babricSeasons$cloudFogOverridden = false;
        }
    }

    @Unique
    private void babricSeasons$ensureCloudFogBuffers() {
        if (babricSeasons$previousFogColor == null) {
            babricSeasons$previousFogColor = SeasonCloudFogBuffers.newQueryBuffer();
        }
        if (babricSeasons$seasonalCloudFogColor == null) {
            babricSeasons$seasonalCloudFogColor = SeasonCloudFogBuffers.newColorBuffer();
        }
    }


    @Override
    public World babricSeasons$renderWorld() {
        return world;
    }

    @Override
    public void babricSeasons$invalidateSeasonChunks() {
        if (chunks == null) {
            return;
        }

        for (ChunkBuilder chunk : chunks) {
            if (chunk != null && !chunk.dirty) {
                dirtyChunks.add(chunk);
                chunk.invalidate();
            }
        }
    }
}
