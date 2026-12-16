package dev.smoothmenus.gui;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractButton;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.input.InputWithModifiers;
import net.minecraft.network.chat.Component;
import net.minecraft.util.ARGB;

/** 20x20 button with a drawn "sliding panels" icon. Opens the Smooth Menus settings. */
public class SmoothMenusIconButton extends AbstractButton {
    public static final int SIZE = 20;
    private static final int ACCENT = 0xFF8B7CFF;
    private static final int LIGHT = 0xFFFFFFFF;

    private final Runnable action;

    public SmoothMenusIconButton(int x, int y, Runnable action) {
        super(x, y, SIZE, SIZE, Component.translatable("smoothmenus.title"));
        this.action = action;
        setTooltip(Tooltip.create(Component.translatable("smoothmenus.button.tooltip")));
    }

    @Override
    public void onPress(InputWithModifiers input) {
        action.run();
    }

    @Override
    protected void extractContents(GuiGraphicsExtractor graphics) {
        extractDefaultSprite(graphics);
        drawIcon(graphics, getX(), getY(), alpha);
    }

    /** Three staggered bars: a menu sliding into place. Shared with the settings screen header. */
    public static void drawIcon(GuiGraphicsExtractor graphics, int x, int y, float alpha) {
        int accent = ARGB.multiplyAlpha(ACCENT, alpha);
        int light = ARGB.multiplyAlpha(LIGHT, alpha);
        int faded = ARGB.multiplyAlpha(LIGHT, alpha * 0.45f);
        graphics.fill(x + 4, y + 5, x + 12, y + 7, faded);
        graphics.fill(x + 6, y + 9, x + 16, y + 11, light);
        graphics.fill(x + 4, y + 13, x + 14, y + 15, accent);
        graphics.fill(x + 14, y + 13, x + 16, y + 15, faded);
    }

    @Override
    protected void updateWidgetNarration(NarrationElementOutput output) {
        defaultButtonNarrationText(output);
    }
}
