package com.undying.core;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

/**
 * Every asset the mod points at must exist, and be the kind of file the game can load.
 *
 * <h3>Why this is a test and not a glance at the folder</h3>
 * The texture, the logo and the language keys are wired by <b>string</b> in three different
 * places: the item model's {@code layer0}, {@code mods.toml}'s {@code logoFile}, and the
 * {@code lang} files. A typo in any of them is not a compile error and not a crash: Minecraft
 * quietly falls back to the missing texture, or the mod list quietly shows no logo, or the item
 * quietly shows the raw translation key. All three look like "the feature was never built".
 *
 * <p>So the references are parsed out of the real files and resolved to real files here.
 */
class AssetWiringTest {

    private static final Path RESOURCES = Path.of("src", "main", "resources");

    /** IHDR width and height, big-endian, are bytes 16..24 of every PNG. */
    private static int[] pngSize(Path png) throws IOException {
        byte[] b = Files.readAllBytes(png);
        assertTrue(b.length > 24, "not a PNG (too short): " + png);
        assertEquals((byte) 0x89, b[0], "PNG signature: " + png);
        assertEquals('P', b[1], "PNG signature: " + png);
        assertEquals('N', b[2], "PNG signature: " + png);
        assertEquals('G', b[3], "PNG signature: " + png);
        int w = ((b[16] & 0xFF) << 24) | ((b[17] & 0xFF) << 16) | ((b[18] & 0xFF) << 8) | (b[19] & 0xFF);
        int h = ((b[20] & 0xFF) << 24) | ((b[21] & 0xFF) << 16) | ((b[22] & 0xFF) << 8) | (b[23] & 0xFF);
        return new int[]{w, h};
    }

    private static boolean isPowerOfTwo(int n) {
        return n > 0 && (n & (n - 1)) == 0;
    }

    @Test
    void theVoidSwordModelPointsAtAnExistingItemTexture() throws IOException {
        assumeTrue(Files.isDirectory(RESOURCES), "run from the project directory");
        String model = Files.readString(
                RESOURCES.resolve("assets/undying/models/item/void_sword.json"), StandardCharsets.UTF_8);
        Matcher m = Pattern.compile("\"layer0\"\\s*:\\s*\"([^\"]+)\"").matcher(model);
        assertTrue(m.find(), "void_sword model has no layer0: " + model);

        String layer0 = m.group(1);
        String path = layer0.contains(":") ? layer0 : "minecraft:" + layer0;
        String ns = path.substring(0, path.indexOf(':'));
        String rel = path.substring(path.indexOf(':') + 1);
        Path png = RESOURCES.resolve("assets/" + ns + "/textures/" + rel + ".png");

        assertTrue(Files.isRegularFile(png),
                "layer0 " + layer0 + " -> missing texture file " + png);
        int[] size = pngSize(png);
        assertTrue(size[0] == size[1], "item texture must be square, got " + size[0] + "x" + size[1]);
        assertTrue(isPowerOfTwo(size[0]), "item texture width must be a power of two, got " + size[0]);
        assertTrue(size[0] >= 16, "item texture too small: " + size[0]);
    }

    @Test
    void theModListLogoExistsAndIsAReasonableBanner() throws IOException {
        String toml = Files.readString(RESOURCES.resolve("META-INF/mods.toml"), StandardCharsets.UTF_8);
        Matcher m = Pattern.compile("logoFile\\s*=\\s*\"([^\"]+)\"").matcher(toml);
        assertTrue(m.find(), "mods.toml has no logoFile");

        // Forge resolves logoFile from the mod jar's root, i.e. src/main/resources/<name>.
        Path logo = RESOURCES.resolve(m.group(1));
        assertTrue(Files.isRegularFile(logo), "logoFile points at a missing file: " + logo);

        int[] size = pngSize(logo);
        double ratio = (double) size[0] / size[1];
        assertTrue(ratio > 3.0 && ratio < 6.0, "logo should be a wide banner, got " + size[0] + "x" + size[1]);
        assertTrue(size[0] >= 256 && size[1] >= 64,
                "logo too small to read in the mod list: " + size[0] + "x" + size[1]);
    }

    @Test
    void bothLanguagesSpellOutTheItems() throws IOException {
        for (String lang : new String[]{"zh_cn.json", "en_us.json"}) {
            String json = Files.readString(
                    RESOURCES.resolve("assets/undying/lang/" + lang), StandardCharsets.UTF_8);
            for (String key : new String[]{"item.undying.void_sword", "item.undying.ward_shield"}) {
                Matcher m = Pattern.compile("\"" + Pattern.quote(key) + "\"\\s*:\\s*\"([^\"]+)\"").matcher(json);
                assertTrue(m.find(), lang + " is missing " + key);
                assertTrue(!m.group(1).isBlank(), lang + " has an empty value for " + key);
            }
        }
    }

    @Test
    void theLoadingScreenDecorationStaysRemoved() throws IOException {
        // 2026-12-31: the loading-screen banner was built, then cut at the user's request.
        // What was dropped must not silently come back through a half-revert: the lang key, the
        // banner texture, the loading overlay mixins and the startup message all stay gone.
        for (String lang : new String[]{"zh_cn.json", "en_us.json"}) {
            String json = Files.readString(
                    RESOURCES.resolve("assets/undying/lang/" + lang), StandardCharsets.UTF_8);
            assertFalse(json.contains("undying.loading.line"), lang + " still carries the loading line");
        }
        String mixins = Files.readString(RESOURCES.resolve("undying.mixins.json"), StandardCharsets.UTF_8);
        assertFalse(mixins.contains("LoadingOverlay"), "a loading-screen mixin came back");
        assertFalse(mixins.contains("LevelLoadingScreen"), "a loading-screen mixin came back");
        assertFalse(Files.exists(RESOURCES.resolve("assets/undying/textures/gui/undying_banner.png")),
                "the loading banner texture came back");
    }
}
