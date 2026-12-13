package babricseasons.mixin.client;

import babricseasons.client.SeasonCloudDiagnostics;
import babricseasons.season.Season;
import babricseasons.season.SeasonCycle;
import babricseasons.season.SeasonRules;
import babricseasons.season.SeasonSurfaceDiagnostics;
import net.minecraft.client.Minecraft;
import net.minecraft.world.World;
import org.lwjgl.input.Keyboard;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Client-only debug conveniences: F3 season info and F7 season cycling. */
@Mixin(Minecraft.class)
public abstract class MinecraftMixin {
    @Unique
    private boolean babricSeasons$f7WasDown;

    @Inject(method = "method_2144()Ljava/lang/String;", at = @At("RETURN"), cancellable = true, remap = false)
    private void babricSeasons$appendSeasonDebug(CallbackInfoReturnable<String> cir) {
        Minecraft client = (Minecraft) (Object) this;
        World world = client.world;

        if (!SeasonRules.isSeasonalWorld(world)) {
            return;
        }

        Season season = SeasonRules.currentSeason(world);
        long day = SeasonCycle.dayInSeason(world.getTime());
        String original = cir.getReturnValue();
        String suffix = " | Season: " + season.displayName() + " " + day + "/" + SeasonCycle.SEASON_DAYS
                + " [F7 next] | Surf " + SeasonSurfaceDiagnostics.debugString(world)
                + " | Cld " + SeasonCloudDiagnostics.debugString(world);
        cir.setReturnValue((original == null ? "" : original) + suffix);
    }

    @Inject(method = "method_2137()V", at = @At("HEAD"), remap = false)
    private void babricSeasons$handleSeasonDebugKey(CallbackInfo ci) {
        Minecraft client = (Minecraft) (Object) this;
        boolean f7Down = Keyboard.isKeyDown(Keyboard.KEY_F7);

        if (f7Down && !babricSeasons$f7WasDown) {
            World world = client.world;
            if (client.currentScreen == null
                    && SeasonRules.isSeasonalWorld(world)
                    && !client.isWorldRemote()) {
                world.setTime(SeasonCycle.nextSeasonTime(world.getTime()));
            }
        }

        babricSeasons$f7WasDown = f7Down;
    }
}
