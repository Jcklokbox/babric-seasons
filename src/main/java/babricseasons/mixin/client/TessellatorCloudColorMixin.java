package babricseasons.mixin.client;

import babricseasons.client.SeasonCloudColor;
import babricseasons.client.SeasonCloudDiagnostics;
import babricseasons.client.SeasonVisualContext;
import babricseasons.season.Season;
import net.minecraft.client.render.Tessellator;
import net.minecraft.world.World;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/** Applies the seasonal tint to cloud vertices only while a WorldRenderer cloud scope is active. */
@Mixin(Tessellator.class)
public abstract class TessellatorCloudColorMixin {
    @ModifyVariable(
            method = "method_1690(FFFF)V",
            at = @At("HEAD"),
            argsOnly = true,
            ordinal = 0,
            remap = false
    )
    private float babricSeasons$cloudRed(float red) {
        Season season = babricSeasons$currentCloudSeason();
        if (season == null) {
            return red;
        }
        SeasonCloudDiagnostics.recordRendererPass(season);
        return SeasonCloudColor.applyRed(red, season);
    }

    @ModifyVariable(
            method = "method_1690(FFFF)V",
            at = @At("HEAD"),
            argsOnly = true,
            ordinal = 1,
            remap = false
    )
    private float babricSeasons$cloudGreen(float green) {
        Season season = babricSeasons$currentCloudSeason();
        return season == null ? green : SeasonCloudColor.applyGreen(green, season);
    }

    @ModifyVariable(
            method = "method_1690(FFFF)V",
            at = @At("HEAD"),
            argsOnly = true,
            ordinal = 2,
            remap = false
    )
    private float babricSeasons$cloudBlue(float blue) {
        Season season = babricSeasons$currentCloudSeason();
        return season == null ? blue : SeasonCloudColor.applyBlue(blue, season);
    }

    private static Season babricSeasons$currentCloudSeason() {
        World world = SeasonVisualContext.cloudWorld();
        return SeasonVisualContext.season(world);
    }
}
