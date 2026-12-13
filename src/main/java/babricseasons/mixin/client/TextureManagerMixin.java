package babricseasons.mixin.client;

import babricseasons.client.SeasonVisualContext;
import babricseasons.client.SeasonVisuals;
import babricseasons.season.Season;
import babricseasons.season.SeasonProfile;
import net.minecraft.client.texture.TextureManager;
import net.minecraft.world.World;
import org.lwjgl.opengl.GL11;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(TextureManager.class)
public abstract class TextureManagerMixin {
    private static final String VANILLA_CLOUDS = "/environment/clouds.png";
    private static final String VANILLA_CLOUDS_ASSETS = "/assets/environment/clouds.png";
    private static final String VANILLA_SUN = "/assets/terrain/sun.png";
    private static final String VANILLA_MOON = "/assets/terrain/moon.png";

    @Inject(
            method = "method_1100(Ljava/lang/String;)I",
            at = @At("HEAD"),
            remap = false
    )
    private void babricSeasons$seasonalCelestialTint(
            String path,
            CallbackInfoReturnable<Integer> cir
    ) {
        World world = SeasonVisualContext.skyWorld();
        SeasonProfile profile = SeasonVisualContext.profile(world);
        if (profile == null) {
            return;
        }

        float rainAlpha = 1.0F - world.getRainGradient(SeasonVisualContext.skyTickDelta());
        if (VANILLA_SUN.equals(path)) {
            float brightness = profile.sunlightBrightness();
            int color = profile.sunColor();
            GL11.glColor4f(
                    SeasonVisuals.clampColor(SeasonVisuals.red(color) * brightness),
                    SeasonVisuals.clampColor(SeasonVisuals.green(color) * brightness),
                    SeasonVisuals.clampColor(SeasonVisuals.blue(color) * brightness),
                    rainAlpha
            );
        } else if (VANILLA_MOON.equals(path)) {
            GL11.glColor4f(1.0F, 1.0F, 1.0F, rainAlpha);
        }
    }

    @ModifyVariable(
            method = "method_1100(Ljava/lang/String;)I",
            at = @At("HEAD"),
            argsOnly = true,
            ordinal = 0,
            remap = false
    )
    private String babricSeasons$seasonalCloudTexture(String original) {
        if (!VANILLA_CLOUDS.equals(original) && !VANILLA_CLOUDS_ASSETS.equals(original)) {
            return original;
        }

        World world = SeasonVisualContext.cloudWorld();
        Season season = SeasonVisualContext.season(world);
        if (season == null) {
            return original;
        }

        return switch (season) {
            case SPRING -> "/assets/babricseasons/textures/environment/clouds_spring.png";
            case SUMMER -> "/assets/babricseasons/textures/environment/clouds_summer.png";
            case AUTUMN -> "/assets/babricseasons/textures/environment/clouds_autumn.png";
            case WINTER -> "/assets/babricseasons/textures/environment/clouds_winter.png";
        };
    }
}
