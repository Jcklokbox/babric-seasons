package babricseasons.season;

import babricseasons.client.SeasonCloudColor;
import babricseasons.client.SeasonCloudFogBuffers;
import babricseasons.client.SeasonCloudFogColor;
import java.nio.FloatBuffer;

public final class SeasonCycleSmokeTest {
    private SeasonCycleSmokeTest() {
    }

    public static void main(String[] args) {
        testCalendar();
        testSeasonSnapshot();
        testDebugSeasonAdvance();
        testSeasonProfiles();
        testVisualClock();
        testSunlightBrightness();
        testColorBlend();
        testAtmosphereProfiles();
        testCloudVertexTint();
        testCloudFogPipeline();
        testCloudFogBuffers();
        testWeatherProfiles();
        testPrecipitationMatrix();
        testSurfaceClimateMatrix();
        testSurfaceActions();
        testSurfaceColumnTraversal();
        System.out.println("SeasonCycleSmokeTest: OK");
    }

    private static void testCalendar() {
        expect(Season.SPRING, SeasonCycle.fromWorldTime(0L));
        expect(Season.SPRING, SeasonCycle.fromWorldTime(23L * SeasonCycle.DAY_TICKS));
        expect(Season.SUMMER, SeasonCycle.fromWorldTime(24L * SeasonCycle.DAY_TICKS));
        expect(Season.AUTUMN, SeasonCycle.fromWorldTime(48L * SeasonCycle.DAY_TICKS));
        expect(Season.WINTER, SeasonCycle.fromWorldTime(72L * SeasonCycle.DAY_TICKS));
        expect(Season.SPRING, SeasonCycle.fromWorldTime(96L * SeasonCycle.DAY_TICKS));

        expectLong(1L, SeasonCycle.dayInSeason(0L));
        expectLong(24L, SeasonCycle.dayInSeason(23L * SeasonCycle.DAY_TICKS));
        expectLong(1L, SeasonCycle.dayInSeason(24L * SeasonCycle.DAY_TICKS));

        if (SeasonCycle.YEAR_DAYS != 96L) {
            throw new AssertionError("Expected a 96-day year, got " + SeasonCycle.YEAR_DAYS);
        }
    }

    private static void testSeasonSnapshot() {
        long springLastTick = 24L * SeasonCycle.DAY_TICKS - 1L;
        SeasonSnapshot snapshot = SeasonSnapshot.at(springLastTick);

        expectLong(springLastTick, snapshot.worldTime());
        expect(Season.SPRING, snapshot.season());
        if (snapshot.profile() != Season.SPRING.profile()) {
            throw new AssertionError("Snapshot profile must belong to the captured season");
        }

        // A later observation may be Summer; the already captured render state
        // must remain Spring for every component using that snapshot.
        expect(Season.SUMMER, SeasonSnapshot.at(springLastTick + 1L).season());
        expect(Season.SPRING, snapshot.season());
    }

    private static void testDebugSeasonAdvance() {
        long noon = 6_000L;
        long next = SeasonCycle.nextSeasonTime(5L * SeasonCycle.DAY_TICKS + noon);
        expectLong(24L * SeasonCycle.DAY_TICKS + noon, next);
        expect(Season.SUMMER, SeasonCycle.fromWorldTime(next));
        expectLong(1L, SeasonCycle.dayInSeason(next));
        expectLong(noon, Math.floorMod(next, SeasonCycle.DAY_TICKS));

        long winterNoon = 80L * SeasonCycle.DAY_TICKS + noon;
        long springNextYear = SeasonCycle.nextSeasonTime(winterNoon);
        expect(Season.SPRING, SeasonCycle.fromWorldTime(springNextYear));
        expectLong(noon, Math.floorMod(springNextYear, SeasonCycle.DAY_TICKS));
    }

    private static void testSeasonProfiles() {
        expectInt(14_400, Season.SPRING.profile().daylightTicks());
        expectInt(18_000, Season.SUMMER.profile().daylightTicks());
        expectInt(12_000, Season.AUTUMN.profile().daylightTicks());
        expectInt(9_600, Season.WINTER.profile().daylightTicks());

        expectFloat(1.00F, Season.SPRING.profile().sunlightBrightness(), 0.0001F);
        expectFloat(1.08F, Season.SUMMER.profile().sunlightBrightness(), 0.0001F);
        expectFloat(0.90F, Season.AUTUMN.profile().sunlightBrightness(), 0.0001F);
        expectFloat(0.78F, Season.WINTER.profile().sunlightBrightness(), 0.0001F);

        expectInt(0x82B4F0, Season.SPRING.profile().skyColor());
        expectInt(0x6BA8FF, Season.SUMMER.profile().skyColor());
        expectTrue(Season.SPRING.profile().skyColor() != Season.SUMMER.profile().skyColor(),
                "Spring and Summer skies must be visibly distinct");

        expectFloat(0.28F, Season.SPRING.profile().cloudDensity(), 0.0001F);
        expectFloat(0.22F, Season.SUMMER.profile().cloudDensity(), 0.0001F);
        expectFloat(0.34F, Season.AUTUMN.profile().cloudDensity(), 0.0001F);
        expectFloat(0.40F, Season.WINTER.profile().cloudDensity(), 0.0001F);

        expectInt(0xFFF2BE, Season.SPRING.profile().sunColor());
        expectInt(0xFFD56B, Season.SUMMER.profile().sunColor());
        expectInt(0xF2B15C, Season.AUTUMN.profile().sunColor());
        expectInt(0xDDE7F2, Season.WINTER.profile().sunColor());

        expectInt(0x3F76E4, Season.SPRING.profile().waterColor());
        expectInt(0x3388D6, Season.SUMMER.profile().waterColor());
        expectInt(0x466F9C, Season.AUTUMN.profile().waterColor());
        expectInt(0x637F91, Season.WINTER.profile().waterColor());

        expectInt(0xF6A56F, Season.SPRING.profile().sunriseSunsetColor());
        expectInt(0xFF9A47, Season.SUMMER.profile().sunriseSunsetColor());
        expectInt(0xE87532, Season.AUTUMN.profile().sunriseSunsetColor());
        expectInt(0xD38C9E, Season.WINTER.profile().sunriseSunsetColor());
    }

    private static void testVisualClock() {
        expectDouble(0.0D, SeasonCycle.visualTickOfDay(0L, 0.0F, 14_400), 0.0001D);
        expectDouble(6_000.0D, SeasonCycle.visualTickOfDay(7_200L, 0.0F, 14_400), 0.0001D);
        expectDouble(12_000.0D, SeasonCycle.visualTickOfDay(14_400L, 0.0F, 14_400), 0.0001D);
        expectDouble(18_000.0D, SeasonCycle.visualTickOfDay(19_200L, 0.0F, 14_400), 0.0001D);

        expectDouble(6_000.0D, SeasonCycle.visualTickOfDay(9_000L, 0.0F, 18_000), 0.0001D);
        expectDouble(12_000.0D, SeasonCycle.visualTickOfDay(18_000L, 0.0F, 18_000), 0.0001D);
        expectDouble(18_000.0D, SeasonCycle.visualTickOfDay(21_000L, 0.0F, 18_000), 0.0001D);

        expectDouble(6_000.0D, SeasonCycle.visualTickOfDay(6_000L, 0.0F, 12_000), 0.0001D);
        expectDouble(18_000.0D, SeasonCycle.visualTickOfDay(18_000L, 0.0F, 12_000), 0.0001D);

        expectDouble(6_000.0D, SeasonCycle.visualTickOfDay(4_800L, 0.0F, 9_600), 0.0001D);
        expectDouble(12_000.0D, SeasonCycle.visualTickOfDay(9_600L, 0.0F, 9_600), 0.0001D);
        expectDouble(18_000.0D, SeasonCycle.visualTickOfDay(16_800L, 0.0F, 9_600), 0.0001D);

        // Autumn is exactly vanilla 12/12, so its visual angle must be identity.
        float expected = vanillaSkyAngle(6_000L, 0.5F);
        float actual = SeasonCycle.visualSkyAngle(6_000L, 0.5F, 12_000);
        expectFloat(expected, actual, 0.000001F);
    }

    private static void testSunlightBrightness() {
        expectInt(5, SeasonCycle.applySunlightBrightness(5, 1.00F));
        expectInt(4, SeasonCycle.applySunlightBrightness(5, 1.08F));
        expectInt(6, SeasonCycle.applySunlightBrightness(5, 0.90F));
        expectInt(7, SeasonCycle.applySunlightBrightness(5, 0.78F));
        expectInt(0, SeasonCycle.applySunlightBrightness(0, 1.08F));
    }

    private static void testColorBlend() {
        int vanilla = 0x204060;
        int seasonal = 0x80A0C0;
        int blended = SeasonColor.blendWithSeason(vanilla, seasonal);
        int expected = SeasonColor.blend(vanilla, seasonal, SeasonColor.SEASON_WEIGHT);
        expectInt(expected, blended);
    }


    private static void testAtmosphereProfiles() {
        expectInt(0xB8C9D2, Season.SPRING.profile().fogColor());
        expectInt(0xC8DCF2, Season.SUMMER.profile().fogColor());
        expectInt(0x9FA9A5, Season.AUTUMN.profile().fogColor());
        expectInt(0xC9D2D8, Season.WINTER.profile().fogColor());

        expectFloat(1.05F, Season.SPRING.profile().fogDensity(), 0.0001F);
        expectFloat(1.00F, Season.SUMMER.profile().fogDensity(), 0.0001F);
        expectFloat(1.10F, Season.AUTUMN.profile().fogDensity(), 0.0001F);
        expectFloat(1.15F, Season.WINTER.profile().fogDensity(), 0.0001F);

        expectInt(0xDCECF2, Season.SPRING.profile().cloudColor());
        expectInt(0xFFF1D6, Season.SUMMER.profile().cloudColor());
        expectInt(0x254F82, Season.AUTUMN.profile().cloudColor());
        expectInt(0x6084A8, Season.WINTER.profile().cloudColor());

    }


    private static void testCloudVertexTint() {
        // Spring and Summer keep light but visibly different cool/warm tints.
        // Autumn/Winter remain darker than their skies, with distinct slate-blue shades.
        expectTrue(SeasonCloudColor.redMultiplier(Season.SPRING) > 0.90F,
                "Spring cloud red multiplier should stay close to vanilla");
        expectTrue(SeasonCloudColor.redMultiplier(Season.SUMMER) > 0.98F,
                "Summer cloud red multiplier should stay essentially vanilla");

        expectTrue(SeasonCloudColor.redMultiplier(Season.AUTUMN) > 0.50F
                        && SeasonCloudColor.redMultiplier(Season.AUTUMN) < 0.55F,
                "Autumn red multiplier should sit just below the autumn sky red");
        expectTrue(SeasonCloudColor.greenMultiplier(Season.AUTUMN) > 0.60F
                        && SeasonCloudColor.greenMultiplier(Season.AUTUMN) < 0.63F,
                "Autumn green multiplier should retain the blue-gray cloud hue");
        expectTrue(SeasonCloudColor.blueMultiplier(Season.AUTUMN) > 0.72F
                        && SeasonCloudColor.blueMultiplier(Season.AUTUMN) < 0.74F,
                "Autumn blue multiplier should be visibly stronger than red/green");

        expectTrue(SeasonCloudColor.redMultiplier(Season.WINTER) > 0.65F
                        && SeasonCloudColor.redMultiplier(Season.WINTER) < 0.67F,
                "Winter red multiplier should be lighter than autumn");
        expectTrue(SeasonCloudColor.greenMultiplier(Season.WINTER) > 0.73F
                        && SeasonCloudColor.greenMultiplier(Season.WINTER) < 0.75F,
                "Winter green multiplier should keep the cold blue-gray tint");
        expectTrue(SeasonCloudColor.blueMultiplier(Season.WINTER) > 0.80F
                        && SeasonCloudColor.blueMultiplier(Season.WINTER) < 0.82F,
                "Winter blue multiplier should be the strongest channel");

        float autumnRed = SeasonCloudColor.applyRed(0.80F, Season.AUTUMN);
        float winterRed = SeasonCloudColor.applyRed(0.80F, Season.WINTER);
        expectTrue(autumnRed < winterRed, "Autumn clouds should remain darker than winter clouds");
        expectTrue(SeasonCloudColor.blueMultiplier(Season.SPRING)
                        > SeasonCloudColor.redMultiplier(Season.SPRING),
                "Spring clouds should have a cool tint");
        expectTrue(SeasonCloudColor.redMultiplier(Season.SUMMER)
                        > SeasonCloudColor.blueMultiplier(Season.SUMMER),
                "Summer clouds should have a warm tint");

        assertWhiteCloudDarkerThanProfileSky(Season.AUTUMN);
        assertWhiteCloudDarkerThanProfileSky(Season.WINTER);
    }

    private static void testCloudFogPipeline() {
        expectTrue(!SeasonCloudFogColor.overridesFog(Season.SPRING),
                "Spring cloud fog should stay vanilla");
        expectTrue(!SeasonCloudFogColor.overridesFog(Season.SUMMER),
                "Summer cloud fog should stay vanilla");
        expectTrue(SeasonCloudFogColor.overridesFog(Season.AUTUMN),
                "Autumn must use the cloud-only fog target");
        expectTrue(SeasonCloudFogColor.overridesFog(Season.WINTER),
                "Winter must use the cloud-only fog target");

        assertCloudPipelineDarkerThanSky(Season.AUTUMN);
        assertCloudPipelineDarkerThanSky(Season.WINTER);
    }

    private static void testCloudFogBuffers() {
        FloatBuffer query = SeasonCloudFogBuffers.newQueryBuffer();
        expectInt(16, query.capacity());
        expectInt(16, SeasonCloudFogBuffers.prepareForQuery(query).remaining());

        // Simulate GL_FOG_COLOR writing RGBA into the first four slots.
        query.put(0, 0.1F);
        query.put(1, 0.2F);
        query.put(2, 0.3F);
        query.put(3, 1.0F);
        SeasonCloudFogBuffers.prepareQueriedColor(query);
        expectInt(4, query.remaining());
        expectFloat(0.1F, query.get(0), 0.0001F);
        expectFloat(1.0F, query.get(3), 0.0001F);

        FloatBuffer upload = SeasonCloudFogBuffers.newColorBuffer();
        expectInt(4, upload.capacity());
        SeasonCloudFogBuffers.putColor(upload, 0.4F, 0.5F, 0.6F, 1.0F);
        expectInt(4, upload.remaining());
        expectFloat(0.4F, upload.get(0), 0.0001F);
        expectFloat(1.0F, upload.get(3), 0.0001F);
    }

    private static void assertCloudPipelineDarkerThanSky(Season season) {
        int sky = season.profile().skyColor();
        float[] skyRgb = {
                ((sky >> 16) & 0xFF) / 255.0F,
                ((sky >> 8) & 0xFF) / 255.0F,
                (sky & 0xFF) / 255.0F
        };
        float[] vertex = {
                SeasonCloudColor.applyRed(1.0F, season),
                SeasonCloudColor.applyGreen(1.0F, season),
                SeasonCloudColor.applyBlue(1.0F, season)
        };
        float[] fogTarget = {
                SeasonCloudFogColor.red(skyRgb[0], season),
                SeasonCloudFogColor.green(skyRgb[1], season),
                SeasonCloudFogColor.blue(skyRgb[2], season)
        };

        for (int channel = 0; channel < 3; ++channel) {
            expectTrue(fogTarget[channel] < skyRgb[channel],
                    season + " cloud fog target must be below seasonal sky");
            for (float fogFactor : new float[]{0.0F, 0.25F, 0.50F, 0.75F, 1.0F}) {
                float fragment = SeasonCloudFogColor.fogged(
                        vertex[channel], fogTarget[channel], fogFactor
                );
                float framebuffer = SeasonCloudFogColor.alphaBlend(
                        fragment, skyRgb[channel], 0.80F
                );
                expectTrue(framebuffer < skyRgb[channel],
                        season + " cloud framebuffer channel must stay below sky at fog factor " + fogFactor);
            }
        }
    }

    private static void assertWhiteCloudDarkerThanProfileSky(Season season) {
        int sky = season.profile().skyColor();
        float skyRed = ((sky >> 16) & 0xFF) / 255.0F;
        float skyGreen = ((sky >> 8) & 0xFF) / 255.0F;
        float skyBlue = (sky & 0xFF) / 255.0F;
        expectTrue(SeasonCloudColor.applyRed(1.0F, season) < skyRed,
                season + " white-cloud vertex red must be below profile sky red");
        expectTrue(SeasonCloudColor.applyGreen(1.0F, season) < skyGreen,
                season + " white-cloud vertex green must be below profile sky green");
        expectTrue(SeasonCloudColor.applyBlue(1.0F, season) < skyBlue,
                season + " white-cloud vertex blue must be below profile sky blue");
    }

    private static void testWeatherProfiles() {
        expectWeather(Season.SPRING.profile().weather(), 6_000, 36_000, 6_000, 12_000, 0.22F);
        expectWeather(Season.SUMMER.profile().weather(), 48_000, 120_000, 4_800, 9_600, 0.60F);
        expectWeather(Season.AUTUMN.profile().weather(), 12_000, 48_000, 16_000, 32_000, 0.12F);
        expectWeather(Season.WINTER.profile().weather(), 18_000, 60_000, 12_000, 24_000, 0.0F);

        java.util.Random random = new java.util.Random(0xB173L);
        for (Season season : Season.values()) {
            SeasonWeatherProfile weather = season.profile().weather();
            for (int i = 0; i < 1_000; ++i) {
                expectInRange(weather.randomClearTicks(random), weather.clearMinTicks(), weather.clearMaxTicks());
                expectInRange(weather.randomPrecipitationTicks(random), weather.precipitationMinTicks(), weather.precipitationMaxTicks());
                if (weather.thunderChance() > 0.0F) {
                    expectInRange(weather.randomThunderTicks(random), weather.thunderMinTicks(), weather.thunderMaxTicks());
                } else {
                    expectInt(0, weather.randomThunderTicks(random));
                }
            }
        }
    }

    private static void testPrecipitationMatrix() {
        // Ordinary rain-capable biome: rain except in Winter.
        expectPrecipitation(Season.SPRING, false, true, false, true);
        expectPrecipitation(Season.SUMMER, false, true, false, true);
        expectPrecipitation(Season.AUTUMN, false, true, false, true);
        expectPrecipitation(Season.WINTER, false, true, true, false);

        // Vanilla snowy/cold biome: snow in every season except Summer.
        expectPrecipitation(Season.SPRING, true, false, true, false);
        expectPrecipitation(Season.SUMMER, true, false, false, true);
        expectPrecipitation(Season.AUTUMN, true, false, true, false);
        expectPrecipitation(Season.WINTER, true, false, true, false);

        // Dry biome: no precipitation in any season.
        for (Season season : Season.values()) {
            expectPrecipitation(season, false, false, false, false);
        }
    }


    private static void testSurfaceClimateMatrix() {
        // Ordinary rain biome thaws outside Winter and freezes in Winter.
        expectMode(Season.SPRING, false, true, PrecipitationMode.RAIN);
        expectMode(Season.SUMMER, false, true, PrecipitationMode.RAIN);
        expectMode(Season.AUTUMN, false, true, PrecipitationMode.RAIN);
        expectMode(Season.WINTER, false, true, PrecipitationMode.SNOW);

        // Vanilla snowy biome keeps a frozen surface except during Summer.
        expectMode(Season.SPRING, true, false, PrecipitationMode.SNOW);
        expectMode(Season.SUMMER, true, false, PrecipitationMode.RAIN);
        expectMode(Season.AUTUMN, true, false, PrecipitationMode.SNOW);
        expectMode(Season.WINTER, true, false, PrecipitationMode.SNOW);

        for (Season season : Season.values()) {
            expectMode(season, false, false, PrecipitationMode.DRY);
        }
    }

    private static void testSurfaceActions() {
        expectTrue(
                SeasonSurfaceRules.shouldMeltSnow(PrecipitationMode.RAIN, true),
                "RAIN climate must remove an exposed snow layer"
        );
        expectTrue(
                !SeasonSurfaceRules.shouldMeltSnow(PrecipitationMode.SNOW, true),
                "SNOW climate must retain snow layers"
        );
        expectTrue(
                SeasonSurfaceRules.shouldMeltIce(PrecipitationMode.RAIN, true),
                "RAIN climate must melt exposed ice"
        );
        expectTrue(
                !SeasonSurfaceRules.shouldMeltIce(PrecipitationMode.DRY, true),
                "DRY climate must retain ice"
        );

        expectTrue(
                SeasonSurfaceRules.shouldFreezeWater(PrecipitationMode.SNOW, true, 0),
                "Dark exposed source water must freeze in SNOW climate"
        );
        expectTrue(
                SeasonSurfaceRules.shouldFreezeWater(PrecipitationMode.SNOW, true, 9),
                "Block light 9 must still allow freezing"
        );
        expectTrue(
                !SeasonSurfaceRules.shouldFreezeWater(PrecipitationMode.SNOW, true, 10),
                "Block light 10 must prevent seasonal freezing"
        );
        expectTrue(
                !SeasonSurfaceRules.shouldFreezeWater(PrecipitationMode.RAIN, true, 0),
                "RAIN climate must never freeze water"
        );
        expectTrue(
                !SeasonSurfaceRules.shouldFreezeWater(PrecipitationMode.DRY, true, 0),
                "DRY climate must never freeze water"
        );
    }

    private static void testSurfaceColumnTraversal() {
        int chunkX = 7;
        int chunkZ = -11;
        boolean[] seen = new boolean[SeasonSurfaceRules.LOCAL_COLUMN_COUNT];
        int samples = 0;
        long previousSampleTick = Long.MIN_VALUE;
        int rowMajorSteps = 0;
        int previousIndex = -1;

        for (long tick = 0; tick < SeasonSurfaceRules.FULL_TRAVERSAL_TICKS; ++tick) {
            if (!SeasonSurfaceRules.shouldSample(tick, chunkX, chunkZ)) {
                continue;
            }

            if (previousSampleTick != Long.MIN_VALUE) {
                expectLong(
                        SeasonSurfaceRules.SAMPLE_INTERVAL_TICKS,
                        tick - previousSampleTick
                );
            }
            previousSampleTick = tick;

            long ordinal = SeasonSurfaceRules.sampleOrdinal(tick, chunkX, chunkZ);
            int index = SeasonSurfaceRules.localColumnIndex(ordinal, chunkX, chunkZ);
            if (index < 0 || index >= seen.length) {
                throw new AssertionError("Surface local index out of range: " + index);
            }
            if (seen[index]) {
                throw new AssertionError("Surface traversal repeated local index " + index);
            }
            seen[index] = true;
            ++samples;

            if (previousIndex >= 0 && index == ((previousIndex + 1) & 255)) {
                ++rowMajorSteps;
            }
            previousIndex = index;
        }

        expectInt(SeasonSurfaceRules.LOCAL_COLUMN_COUNT, samples);
        for (int index = 0; index < seen.length; ++index) {
            expectTrue(seen[index], "Surface traversal missed local index " + index);
        }

        // The old 1.4.5 cursor produced almost entirely +1 row-major steps.
        // The shuffled traversal should have only occasional accidental ones.
        expectTrue(
                rowMajorSteps < 8,
                "Surface traversal still looks row-major: " + rowMajorSteps + " sequential steps"
        );

        int differing = 0;
        for (long ordinal = 0; ordinal < 32; ++ordinal) {
            int a = SeasonSurfaceRules.localColumnIndex(ordinal, 0, 0);
            int b = SeasonSurfaceRules.localColumnIndex(ordinal, 1, 0);
            if (a != b) {
                ++differing;
            }
        }
        expectTrue(differing >= 24, "Neighboring chunks should not traverse in lockstep");

        int cadenceA = 0;
        int cadenceB = 0;
        for (long tick = 0; tick < SeasonSurfaceRules.SAMPLE_INTERVAL_TICKS; ++tick) {
            if (SeasonSurfaceRules.shouldSample(tick, 0, 0)) {
                ++cadenceA;
            }
            if (SeasonSurfaceRules.shouldSample(tick, 1, 0)) {
                ++cadenceB;
            }
        }
        expectInt(1, cadenceA);
        expectInt(1, cadenceB);
    }

    private static void expectMode(
            Season season,
            boolean vanillaSnow,
            boolean vanillaRain,
            PrecipitationMode expected
    ) {
        PrecipitationMode actual = SeasonRules.precipitationMode(season, vanillaSnow, vanillaRain);
        if (actual != expected) {
            throw new AssertionError(
                    "Unexpected climate mode for " + season
                            + " vanillaSnow=" + vanillaSnow
                            + " vanillaRain=" + vanillaRain
                            + ": expected=" + expected + ", actual=" + actual
            );
        }
    }

    private static void expectPrecipitation(
            Season season,
            boolean vanillaSnow, boolean vanillaRain,
            boolean expectedSnow, boolean expectedRain
    ) {
        boolean actualSnow = SeasonRules.precipitationIsSnow(season, vanillaSnow, vanillaRain);
        boolean actualRain = SeasonRules.precipitationIsRain(season, vanillaSnow, vanillaRain);
        if (actualSnow != expectedSnow || actualRain != expectedRain) {
            throw new AssertionError(
                    "Unexpected precipitation for " + season
                            + " vanillaSnow=" + vanillaSnow
                            + " vanillaRain=" + vanillaRain
                            + ": snow=" + actualSnow + ", rain=" + actualRain
            );
        }
    }

    private static void expectWeather(
            SeasonWeatherProfile weather,
            int clearMin, int clearMax,
            int precipitationMin, int precipitationMax,
            float thunderChance
    ) {
        expectInt(clearMin, weather.clearMinTicks());
        expectInt(clearMax, weather.clearMaxTicks());
        expectInt(precipitationMin, weather.precipitationMinTicks());
        expectInt(precipitationMax, weather.precipitationMaxTicks());
        expectFloat(thunderChance, weather.thunderChance(), 0.0001F);
    }

    private static void expectInRange(int value, int min, int max) {
        if (value < min || value > max) {
            throw new AssertionError("Expected " + value + " in range " + min + ".." + max);
        }
    }

    private static float vanillaSkyAngle(long worldTime, float tickDelta) {
        int tick = (int) (worldTime % SeasonCycle.DAY_TICKS);
        float angle = ((float) tick + tickDelta) / SeasonCycle.DAY_TICKS - 0.25F;
        if (angle < 0.0F) {
            angle += 1.0F;
        }
        if (angle > 1.0F) {
            angle -= 1.0F;
        }
        float linear = angle;
        angle = 1.0F - (float) ((Math.cos(angle * Math.PI) + 1.0D) / 2.0D);
        return linear + (angle - linear) / 3.0F;
    }

    private static void expect(Season expected, Season actual) {
        if (expected != actual) {
            throw new AssertionError("Expected " + expected + ", got " + actual);
        }
    }

    private static void expectLong(long expected, long actual) {
        if (expected != actual) {
            throw new AssertionError("Expected " + expected + ", got " + actual);
        }
    }

    private static void expectInt(int expected, int actual) {
        if (expected != actual) {
            throw new AssertionError("Expected " + expected + ", got " + actual);
        }
    }

    private static void expectTrue(boolean condition, String message) {
        if (!condition) {
            throw new AssertionError(message);
        }
    }

    private static void expectFloat(float expected, float actual, float epsilon) {
        if (Math.abs(expected - actual) > epsilon) {
            throw new AssertionError("Expected " + expected + ", got " + actual);
        }
    }

    private static void expectDouble(double expected, double actual, double epsilon) {
        if (Math.abs(expected - actual) > epsilon) {
            throw new AssertionError("Expected " + expected + ", got " + actual);
        }
    }
}
