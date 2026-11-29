package com.undying.core.client;

import com.undying.core.ModConfig;
import com.undying.core.sentinel.SentinelBridge;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/**
 * The sentinel page: four presets, one experimental switch, and the truth about what it does.
 *
 * <h3>Why presets and not five switches</h3>
 * The config file has five independent keys, because that is the honest unit — each one buys a
 * different capability. On screen, five switches produce 32 combinations, most of which are
 * "half a guard" states nobody can reason about ("detect on, rearm off" shouts and does nothing).
 * Four presets cover every combination a player actually wants, and the file stays granular for
 * anyone who wants to go further.
 *
 * <h3>Why every preset says "restart"</h3>
 * The sentinel lives in the client's start-up phase. A watcher that can be switched off mid-session
 * is not much of a watcher — and pretending the click took effect immediately would be worse than
 * saying "next launch" plainly.
 */
public class SentinelScreen extends Screen {

    private static final int BTN_W = 180;
    private static final int ROW_H = 20;
    private static final int GAP = 4;

    private final Screen parent;

    /** Set after a click so there is visible proof the click landed. */
    private String lastAction = "";

    public SentinelScreen(Screen parent) {
        super(Component.translatable("undying.sentinel.title"));
        this.parent = parent;
    }

    @Override
    protected void init() {
        int cx = this.width / 2;
        int y = this.height / 2 - 76;

        addPreset(cx, y, "undying.sentinel.off", false, false, false, false);
        addPreset(cx, y + (ROW_H + GAP), "undying.sentinel.diagnose", true, true, false, true);
        addPreset(cx, y + (ROW_H + GAP) * 2, "undying.sentinel.standard", true, true, true, true);

        // The agent is not a preset: it needs a launch parameter, so it cannot be "just another
        // level". Turning it on opens a confirmation instead of flipping a key.
        this.addRenderableWidget(Button.builder(
                        Component.translatable(ModConfig.SENTINEL_AGENT.get()
                                ? "undying.sentinel.agent_on" : "undying.sentinel.agent_off"),
                        b -> askAgent())
                .bounds(cx - BTN_W / 2, y + (ROW_H + GAP) * 3, BTN_W, ROW_H).build());

        this.addRenderableWidget(Button.builder(Component.translatable("gui.back"),
                        b -> onClose())
                .bounds(cx - BTN_W / 2, y + (ROW_H + GAP) * 4 + 8, BTN_W, ROW_H).build());
    }

    private void addPreset(int cx, int y, String key, boolean verify, boolean detect, boolean rearm, boolean forensics) {
        // A tick in front of the active preset. Without it the buttons were all identical before
        // and after a click, which the player reasonably read as "the buttons do nothing" - they
        // did write the config, there was simply no way to see it.
        boolean active = matches(verify, detect, rearm, forensics);
        Component label = active
                ? Component.literal("✔ ").append(Component.translatable(key))
                : Component.translatable(key);

        this.addRenderableWidget(Button.builder(label, b -> apply(verify, detect, rearm, forensics))
                .bounds(cx - BTN_W / 2, y, BTN_W, ROW_H).build());
    }

    private static boolean matches(boolean verify, boolean detect, boolean rearm, boolean forensics) {
        try {
            return ModConfig.SENTINEL_VERIFY.get() == verify
                    && ModConfig.SENTINEL_DETECT.get() == detect
                    && ModConfig.SENTINEL_REARM.get() == rearm
                    && ModConfig.SENTINEL_FORENSICS.get() == forensics;
        } catch (Throwable t) {
            return false;
        }
    }

    private void apply(boolean verify, boolean detect, boolean rearm, boolean forensics) {
        try {
            ModConfig.SENTINEL_VERIFY.set(verify);
            ModConfig.SENTINEL_DETECT.set(detect);
            ModConfig.SENTINEL_REARM.set(rearm);
            ModConfig.SENTINEL_FORENSICS.set(forensics);
            ModConfig.save();
        } catch (Throwable t) {
            com.undying.core.ModLog.swallowed("SentinelScreen.apply", t);
        }
        lastAction = Component.translatable("undying.sentinel.saved").getString();
        this.rebuildWidgets();
    }

    private void askAgent() {
        if (ModConfig.SENTINEL_AGENT.get()) {
            // Turning it off returns to the safe default, which needs no confirmation.
            try {
                ModConfig.SENTINEL_AGENT.set(false);
                ModConfig.save();
            } catch (Throwable t) {
                com.undying.core.ModLog.swallowed("SentinelScreen.agentOff", t);
            }
            this.rebuildWidgets();
            return;
        }
        this.minecraft.setScreen(new SentinelAgentConfirmScreen(this, () -> {
            try {
                ModConfig.SENTINEL_AGENT.set(true);
                ModConfig.save();
            } catch (Throwable t) {
                com.undying.core.ModLog.swallowed("SentinelScreen.agentOn", t);
            }
            this.minecraft.setScreen(this);
            this.rebuildWidgets();
        }));
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        this.renderBackground(g);
        g.drawCenteredString(this.font, this.title, this.width / 2, 24, 0xFFFFFF);

        String status = SentinelBridge.statusLine();
        g.drawCenteredString(this.font, status, this.width / 2, 40, 0xAAAAAA);

        String agent = SentinelBridge.agentPresent()
                ? Component.translatable("undying.sentinel.agent_present").getString()
                  + "  (" + SentinelBridge.agentSeen() + " classes, "
                  + SentinelBridge.agentRetransformed() + " retransforms)"
                : Component.translatable("undying.sentinel.agent_absent").getString();
        g.drawCenteredString(this.font, agent, this.width / 2, 54, SentinelBridge.agentPresent() ? 0x55FF55 : 0xAAAAAA);

        if (!lastAction.isEmpty()) {
            g.drawCenteredString(this.font, lastAction, this.width / 2, this.height - 56, 0x55FF55);
        }

        g.drawCenteredString(this.font, Component.translatable("undying.sentinel.restart_hint"),
                this.width / 2, this.height - 40, 0xFFAA00);

        super.render(g, mouseX, mouseY, partialTick);
    }

    @Override
    public void onClose() {
        if (this.minecraft != null) this.minecraft.setScreen(parent);
    }
}
