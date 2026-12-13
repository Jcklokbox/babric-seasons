package babricseasons.mixin;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

/**
 * Source-level guard for the pinned BINY runtime selectors that cannot rely on
 * refmap translation. This exists specifically to catch intermediary drift
 * before a required mixin reaches client startup.
 */
public final class MixinSelectorSmokeTest {
    private static final String PINNED_MAPPINGS = "biny_mappings=b1.7.3+4cbd9c8";
    private static final String WORLD_FIELD =
            "Lnet/minecraft/client/Minecraft;field_2804:Lnet/minecraft/class_18;";
    private static final String WRONG_1_4_12_FIELD = "field_26407825";

    private MixinSelectorSmokeTest() {
    }

    public static void main(String[] args) throws IOException {
        String properties = read("gradle.properties");
        String gameRenderer = read(
                "src/main/java/babricseasons/mixin/client/GameRendererMixin.java"
        );
        String worldRenderer = read(
                "src/main/java/babricseasons/mixin/client/WorldRendererVisualMixin.java"
        );
        String mixinConfig = read("src/main/resources/babricseasons.mixins.json");

        requireContains(properties, PINNED_MAPPINGS);
        requireCount(gameRenderer, WORLD_FIELD, 2);
        requireCount(worldRenderer, WORLD_FIELD, 2);
        requireContains(gameRenderer, "method = \"method_1852(F)V\"");
        requireContains(gameRenderer, "method = \"method_1847(F)V\"");
        requireContains(worldRenderer, "method = \"method_1539(F)V\"");
        requireContains(worldRenderer, "method = \"method_1552(F)V\"");
        requireContains(gameRenderer, "require = 2");

        if (gameRenderer.contains(WRONG_1_4_12_FIELD)
                || worldRenderer.contains(WRONG_1_4_12_FIELD)) {
            throw new AssertionError("Found stale 1.4.12 intermediary Minecraft.world field selector");
        }
        if (mixinConfig.contains("\"refmap\"")) {
            throw new AssertionError(
                    "Pinned remap=false selectors are intentionally direct-intermediary; "
                            + "a refmap entry changes that contract"
            );
        }

        System.out.println("MixinSelectorSmokeTest: OK");
    }

    private static String read(String relativePath) throws IOException {
        return Files.readString(Path.of(relativePath));
    }

    private static void requireContains(String text, String needle) {
        if (!text.contains(needle)) {
            throw new AssertionError("Missing expected selector contract: " + needle);
        }
    }

    private static void requireCount(String text, String needle, int expected) {
        int count = 0;
        int offset = 0;
        while ((offset = text.indexOf(needle, offset)) >= 0) {
            count++;
            offset += needle.length();
        }
        if (count != expected) {
            throw new AssertionError(
                    "Expected " + expected + " occurrences of " + needle + ", got " + count
            );
        }
    }
}
