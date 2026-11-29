package com.undying.core.client;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/**
 * The one screen in this mod that tries to talk the player out of something.
 *
 * <h3>Why a wall of text is the right call here</h3>
 * Every other switch is reversible in a second and affects only the player. This one asks them to
 * edit their launcher's JVM arguments, promises nothing unless they do, and — if it ever becomes
 * load-bearing — means the difference between "protected" and "not". A single checkbox would be
 * dishonest about all three, so the text states them in order:
 *
 * <ol>
 *   <li>what it needs from them (a launch parameter),</li>
 *   <li>what it does and does not do (observe, never rewrite),</li>
 *   <li>when it is worth turning on (only after everything else has failed).</li>
 * </ol>
 *
 * <p>Declining is the default action, positioned where "cancel" usually sits, because the safe
 * answer here is "not now".
 */
public class SentinelAgentConfirmScreen extends Screen {

    private final Screen parent;
    private final Runnable onConfirm;

    /**
     * The exact argument for this installation.
     *
     * <p>Hard-coding "mods/undying-agent.jar" in the text was the first version, and it is wrong
     * often enough to matter: a versioned instance keeps mods under
     * {@code versions/<name>/mods}, while a plain install puts them in {@code .minecraft/mods}.
     * The game directory is known at runtime, so the screen asks for it instead of guessing.
     */
    static String agentArgument() {
        try {
            java.io.File dir = net.minecraft.client.Minecraft.getInstance().gameDirectory;
            return "-javaagent:" + new java.io.File(dir, "undying-agent.jar").getAbsolutePath();
        } catch (Throwable t) {
            return "-javaagent:<游戏目录>/undying-agent.jar";
        }
    }

    public SentinelAgentConfirmScreen(Screen parent, Runnable onConfirm) {
        super(Component.translatable("undying.sentinel.agent_confirm_title"));
        this.parent = parent;
        this.onConfirm = onConfirm;
    }

    @Override
    protected void init() {
        int cx = this.width / 2;
        int y = this.height - 40;

        this.addRenderableWidget(Button.builder(Component.translatable("undying.sentinel.agent_decline"),
                        b -> this.minecraft.setScreen(parent))
                .bounds(cx - 154, y, 150, 20).build());

        this.addRenderableWidget(Button.builder(Component.translatable("undying.sentinel.agent_copy"),
                        b -> copyArgument())
                .bounds(cx - 154, y - 24, 150, 20).build());

        this.addRenderableWidget(Button.builder(Component.translatable("undying.sentinel.agent_accept"),
                        b -> onConfirm.run())
                .bounds(cx + 4, y, 150, 20).build());
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        this.renderBackground(g);

        int cx = this.width / 2;
        int y = 40;
        g.drawCenteredString(this.font, this.title, cx, y, 0xFF5555);

        y += 28;
        for (int i = 1; i <= 6; i++) {
            String key = "undying.sentinel.agent_warn." + i;
            String line = Component.translatable(key).getString();
            if (!line.startsWith("undying.sentinel")) {
                g.drawCenteredString(this.font, line, cx, y, i == 1 ? 0xFFFFFF : 0xCCCCCC);
                y += 14;
            }
        }

        // The argument itself, in full: the player should be able to read it, copy it, and paste it
        // into a launcher without translating a placeholder into a path first.
        int argY = this.height - 84;
        g.drawCenteredString(this.font, Component.translatable("undying.sentinel.agent_arg_hint"),
                cx, argY, 0xFFFFFF);
        g.drawCenteredString(this.font, agentArgument(), cx, argY + 14, 0xFFFF55);

        super.render(g, mouseX, mouseY, partialTick);
    }

    private void copyArgument() {
        try {
            this.minecraft.keyboardHandler.setClipboard(agentArgument());
        } catch (Throwable t) {
            com.undying.core.ModLog.swallowed("SentinelAgentConfirmScreen.copy", t);
        }
    }

    @Override
    public void onClose() {
        if (this.minecraft != null) this.minecraft.setScreen(parent);
    }
}
