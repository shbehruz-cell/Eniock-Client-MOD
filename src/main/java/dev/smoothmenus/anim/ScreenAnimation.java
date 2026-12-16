package dev.smoothmenus.anim;

import dev.smoothmenus.config.SmoothMenusConfig;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.ChatScreen;
import net.minecraft.client.gui.screens.Screen;
import org.joml.Matrix3x2fStack;

/** Per-screen opening animation state (one instance lives on every Screen via mixin). */
public final class ScreenAnimation {
    private static final float SLIDE_FRACTION = 0.08f;
    private static final float ZOOM_AMOUNT = 0.12f;

    private long startNanos = -1;
    private boolean finished = true;
    private boolean pushed;
    private boolean alphaTouched;
    private boolean fromGame;

    /** Called whenever the screen is shown. */
    public void restart(boolean fromGame) {
        this.startNanos = -1;
        this.finished = false;
        this.fromGame = fromGame;
    }

    public boolean fromGame() {
        return fromGame;
    }

    /** Raw progress 0..1, or 1 when finished / disabled. */
    public float rawProgress() {
        if (finished) return 1f;
        long now = System.nanoTime();
        if (startNanos < 0) startNanos = now;
        float duration = SmoothMenusConfig.get().durationMs * 1_000_000f;
        float t = (now - startNanos) / duration;
        return t >= 1f ? 1f : t;
    }

    public static boolean appliesTo(Screen screen) {
        SmoothMenusConfig config = SmoothMenusConfig.get();
        if (!config.enabled) return false;
        if (screen instanceof ChatScreen) return false;
        return config.animateInGameMenus || !screen.isInGameUi();
    }

    /** Before the screen's own widgets are drawn. */
    public void begin(Screen screen, GuiGraphicsExtractor graphics) {
        pushed = false;
        if (finished) return;
        if (!appliesTo(screen)) {
            finish(screen);
            return;
        }

        float raw = rawProgress();
        SmoothMenusConfig config = SmoothMenusConfig.get();
        float p = config.easing.apply(raw);
        float inv = 1f - p;

        Matrix3x2fStack pose = graphics.pose();
        pose.pushMatrix();
        pushed = true;

        float w = screen.width, h = screen.height;
        switch (config.motion) {
            case SLIDE_UP -> pose.translate(0, h * SLIDE_FRACTION * inv);
            case SLIDE_DOWN -> pose.translate(0, -h * SLIDE_FRACTION * inv);
            case SLIDE_LEFT -> pose.translate(w * SLIDE_FRACTION * inv, 0);
            case SLIDE_RIGHT -> pose.translate(-w * SLIDE_FRACTION * inv, 0);
            case ZOOM_IN, ZOOM_OUT -> {
                float s = config.motion == MotionStyle.ZOOM_IN ? 1f - ZOOM_AMOUNT * inv : 1f + ZOOM_AMOUNT * inv;
                pose.translate(w / 2f, h / 2f);
                pose.scale(s, s);
                pose.translate(-w / 2f, -h / 2f);
            }
            case NONE -> { }
        }

        if (config.fadeWidgets) {
            ((ScreenAnimationHolder) screen).smoothmenus$setWidgetAlpha(Math.clamp(raw * 1.25f, 0f, 1f));
            alphaTouched = true;
        }

        if (raw >= 1f) finished = true;
    }

    /** After the screen's own widgets are drawn. */
    public void end(Screen screen, GuiGraphicsExtractor graphics) {
        if (pushed) {
            pushed = false;
            graphics.pose().popMatrix();
        }
        if (finished && alphaTouched) {
            alphaTouched = false;
            ((ScreenAnimationHolder) screen).smoothmenus$setWidgetAlpha(1f);
        }
    }

    private void finish(Screen screen) {
        finished = true;
        if (alphaTouched) {
            alphaTouched = false;
            ((ScreenAnimationHolder) screen).smoothmenus$setWidgetAlpha(1f);
        }
    }

    /** Background dim multiplier for in-game menus (0..1). */
    public float backgroundAlpha() {
        SmoothMenusConfig config = SmoothMenusConfig.get();
        if (finished || !config.enabled || !config.fadeBackground || !fromGame) return 1f;
        return Easing.EASE_OUT_SINE.apply(rawProgress());
    }
}
