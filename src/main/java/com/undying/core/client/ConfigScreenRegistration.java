package com.undying.core.client;

import net.minecraftforge.client.ConfigScreenHandler;
import net.minecraftforge.fml.ModLoadingContext;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;

/**
 * Makes the "Config" button in Forge's mod list open this mod's own screen.
 *
 * <h3>Why this is not cosmetic</h3>
 * Without a registered factory, Forge greys the button out — which reads as "this mod has no
 * settings" even though it has twenty-seven of them. The player's only route in was to know that
 * {@code O} exists, and nothing in the UI says so. A greyed-out button next to a mod full of
 * options is worse than no button at all: it actively tells the wrong story.
 *
 * <p>Kept in the client package and called only when the game is running as a client, so a
 * dedicated server never tries to load screen classes.
 */
public final class ConfigScreenRegistration {

    private ConfigScreenRegistration() {}

    public static void register() {
        ModLoadingContext.get().registerExtensionPoint(
                ConfigScreenHandler.ConfigScreenFactory.class,
                () -> new ConfigScreenHandler.ConfigScreenFactory(
                        (client, parent) -> new UndyingConfigScreen(parent)));
    }

    /** Kept so callers do not have to import a Forge client type just to decide whether to call. */
    public static boolean available() {
        try {
            FMLJavaModLoadingContext.get();
            return true;
        } catch (Throwable t) {
            return false;
        }
    }
}
