package babricseasons.client;

import babricseasons.season.Season;
import babricseasons.season.SeasonRules;
import net.minecraft.world.World;

/** F3-visible proof of both cloud vertex tinting and the cloud-only fog override. */
public final class SeasonCloudDiagnostics {
    private static long vertexColorPasses;
    private static long fogPasses;
    private static Season lastSeason;
    private static float lastRedMultiplier;
    private static float lastGreenMultiplier;
    private static float lastBlueMultiplier;
    private static float lastFogRed;
    private static float lastFogGreen;
    private static float lastFogBlue;

    private SeasonCloudDiagnostics() {
    }

    public static void recordRendererPass(Season season) {
        vertexColorPasses++;
        rememberSeason(season);
    }

    public static void recordFogPass(Season season, float red, float green, float blue) {
        fogPasses++;
        rememberSeason(season);
        lastFogRed = red;
        lastFogGreen = green;
        lastFogBlue = blue;
    }

    public static String debugString(World world) {
        if (!SeasonRules.isSeasonalWorld(world)) {
            return "off";
        }
        Season current = SeasonRules.currentSeason(world);
        if (lastSeason != current) {
            return "waiting";
        }
        String base = "v=" + vertexColorPasses
                + " mul=" + pct(lastRedMultiplier)
                + "/" + pct(lastGreenMultiplier)
                + "/" + pct(lastBlueMultiplier);
        if (!SeasonCloudFogColor.overridesFog(current)) {
            return base + " fog=vanilla";
        }
        if (fogPasses == 0) {
            return base + " fog=waiting";
        }
        return base + " fog=" + fogPasses + ":" + hex(lastFogRed, lastFogGreen, lastFogBlue);
    }

    private static void rememberSeason(Season season) {
        lastSeason = season;
        lastRedMultiplier = SeasonCloudColor.redMultiplier(season);
        lastGreenMultiplier = SeasonCloudColor.greenMultiplier(season);
        lastBlueMultiplier = SeasonCloudColor.blueMultiplier(season);
    }

    private static int pct(float value) {
        return Math.round(value * 100.0F);
    }

    private static String hex(float red, float green, float blue) {
        return String.format("%06X", SeasonCloudColor.packRgb(red, green, blue));
    }
}
