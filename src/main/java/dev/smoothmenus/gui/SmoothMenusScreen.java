package dev.smoothmenus.gui;

import dev.smoothmenus.anim.Easing;
import dev.smoothmenus.anim.MotionStyle;
import dev.smoothmenus.anim.ScreenAnimationHolder;
import dev.smoothmenus.config.SmoothMenusConfig;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractSliderButton;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;

import java.util.function.Consumer;
import java.util.function.IntConsumer;
import java.util.function.Supplier;

/** Settings screen: on/off switch, animation style, easing, speed and extras. */
public class SmoothMenusScreen extends Screen {
    private static final int COL_W = 150;
    private static final int ROW_H = 24;

    private final Screen parent;

    public SmoothMenusScreen(Screen parent) {
        super(Component.translatable("smoothmenus.title"));
        this.parent = parent;
    }

    private SmoothMenusConfig cfg() {
        return SmoothMenusConfig.get();
    }

    @Override
    protected void init() {
        int left = width / 2 - COL_W - 2;
        int right = width / 2 + 2;
        int y = Math.max(40, height / 6);

        addRenderableWidget(toggle(left, y, "enabled", () -> cfg().enabled, v -> cfg().enabled = v));
        addRenderableWidget(cycle(right, y, "motion", MotionStyle.values(), () -> cfg().motion, v -> cfg().motion = v, v -> "smoothmenus.motion." + v.key));
        y += ROW_H;

        addRenderableWidget(cycle(left, y, "easing", Easing.values(), () -> cfg().easing, v -> cfg().easing = v, v -> "smoothmenus.easing." + v.key));
        addRenderableWidget(new IntSlider(right, y, "duration", 50, 1000, 10, cfg().durationMs, "smoothmenus.unit.ms", v -> cfg().durationMs = v));
        y += ROW_H;

        addRenderableWidget(toggle(left, y, "fade_widgets", () -> cfg().fadeWidgets, v -> cfg().fadeWidgets = v));
        addRenderableWidget(toggle(right, y, "fade_background", () -> cfg().fadeBackground, v -> cfg().fadeBackground = v));
        y += ROW_H;

        addRenderableWidget(toggle(left, y, "smooth_scrolling", () -> cfg().smoothScrolling, v -> cfg().smoothScrolling = v));
        addRenderableWidget(new IntSlider(right, y, "scroll_smoothness", 0, 100, 5, cfg().scrollSmoothness, "smoothmenus.unit.percent", v -> cfg().scrollSmoothness = v));
        y += ROW_H;

        addRenderableWidget(toggle(left, y, "in_game_menus", () -> cfg().animateInGameMenus, v -> cfg().animateInGameMenus = v));
        addRenderableWidget(toggle(right, y, "title_button", () -> cfg().titleScreenButton, v -> cfg().titleScreenButton = v));

        int bottom = height - 28;
        int w = 98;
        int x0 = width / 2 - w - w / 2 - 4;
        addRenderableWidget(Button.builder(Component.translatable("smoothmenus.preview"), b -> replay())
            .bounds(x0, bottom, w, 20)
            .tooltip(Tooltip.create(Component.translatable("smoothmenus.preview.tooltip")))
            .build());
        addRenderableWidget(Button.builder(Component.translatable("smoothmenus.reset"), b -> {
            SmoothMenusConfig.reset();
            rebuildWidgets();
            replay();
        }).bounds(x0 + w + 4, bottom, w, 20).build());
        addRenderableWidget(Button.builder(CommonComponents.GUI_DONE, b -> onClose())
            .bounds(x0 + (w + 4) * 2, bottom, w, 20).build());
    }

    /** Plays this screen's opening animation again so the user sees the current settings. */
    private void replay() {
        ((ScreenAnimationHolder) this).smoothmenus$animation().restart(false);
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics) {
        super.extractRenderState(graphics);
        int titleWidth = font.width(title);
        int tx = width / 2 - titleWidth / 2 + 11;
        SmoothMenusIconButton.drawIcon(graphics, tx - 22, 8, 1f);
        graphics.text(font, title, tx, 14, 0xFFFFFFFF);
        graphics.centeredText(font, Component.translatable("smoothmenus.subtitle"), width / 2, 26, 0xFFA0A0A0);
    }

    @Override
    public void onClose() {
        SmoothMenusConfig.save();
        minecraft.gui.setScreen(parent);
    }

    // ---- widget helpers -------------------------------------------------

    private static Component label(String key) {
        return Component.translatable("smoothmenus.option." + key);
    }

    private static Component withValue(String key, Component value) {
        return label(key).copy().append(": ").append(value);
    }

    private Button toggle(int x, int y, String key, Supplier<Boolean> getter, Consumer<Boolean> setter) {
        Supplier<Component> text = () -> withValue(key, getter.get() ? CommonComponents.OPTION_ON : CommonComponents.OPTION_OFF);
        return Button.builder(text.get(), b -> {
                setter.accept(!getter.get());
                b.setMessage(text.get());
                SmoothMenusConfig.save();
            })
            .bounds(x, y, COL_W, 20)
            .tooltip(Tooltip.create(Component.translatable("smoothmenus.option." + key + ".tooltip")))
            .build();
    }

    private <T> Button cycle(int x, int y, String key, T[] values, Supplier<T> getter, Consumer<T> setter, java.util.function.Function<T, String> valueKey) {
        Supplier<Component> text = () -> withValue(key, Component.translatable(valueKey.apply(getter.get())));
        return Button.builder(text.get(), b -> {
                T current = getter.get();
                int i = 0;
                while (i < values.length && values[i] != current) i++;
                boolean back = minecraft.hasShiftDown();
                int next = back ? (i - 1 + values.length) % values.length : (i + 1) % values.length;
                setter.accept(values[next]);
                b.setMessage(text.get());
                SmoothMenusConfig.save();
                replay();
            })
            .bounds(x, y, COL_W, 20)
            .tooltip(Tooltip.create(Component.translatable("smoothmenus.option." + key + ".tooltip")))
            .build();
    }

    private static final class IntSlider extends AbstractSliderButton {
        private final String key;
        private final int min, max, step;
        private final String unitKey;
        private final IntConsumer setter;

        IntSlider(int x, int y, String key, int min, int max, int step, int value, String unitKey, IntConsumer setter) {
            super(x, y, COL_W, 20, Component.empty(), (double) (value - min) / (max - min));
            this.key = key;
            this.min = min;
            this.max = max;
            this.step = step;
            this.unitKey = unitKey;
            this.setter = setter;
            setTooltip(Tooltip.create(Component.translatable("smoothmenus.option." + key + ".tooltip")));
            updateMessage();
        }

        private int intValue() {
            int raw = (int) Math.round(min + value * (max - min));
            return Math.clamp(Math.round((float) raw / step) * step, min, max);
        }

        @Override
        protected void updateMessage() {
            setMessage(withValue(key, Component.translatable(unitKey, intValue())));
        }

        @Override
        protected void applyValue() {
            setter.accept(intValue());
        }
    }
}
