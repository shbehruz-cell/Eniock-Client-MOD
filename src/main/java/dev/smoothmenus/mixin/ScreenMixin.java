package dev.smoothmenus.mixin;

import dev.smoothmenus.anim.ScreenAnimation;
import dev.smoothmenus.anim.ScreenAnimationHolder;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.util.ARGB;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.List;

@Mixin(Screen.class)
public abstract class ScreenMixin implements ScreenAnimationHolder {
    @Shadow
    public int width;
    @Shadow
    public int height;

    @Shadow
    public abstract List<? extends GuiEventListener> children();

    @Unique
    private final ScreenAnimation smoothmenus$animation = new ScreenAnimation();

    @Override
    public ScreenAnimation smoothmenus$animation() {
        return smoothmenus$animation;
    }

    @Override
    public void smoothmenus$setWidgetAlpha(float alpha) {
        for (GuiEventListener child : children()) {
            if (child instanceof AbstractWidget widget) widget.setAlpha(alpha);
        }
    }

    @Inject(method = "extractRenderStateWithTooltipAndSubtitles", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/screens/Screen;extractRenderState(Lnet/minecraft/client/gui/GuiGraphicsExtractor;)V"))
    private void smoothmenus$beforeWidgets(GuiGraphicsExtractor graphics, CallbackInfo ci) {
        smoothmenus$animation.begin((Screen) (Object) this, graphics);
    }

    @Inject(method = "extractRenderStateWithTooltipAndSubtitles", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/screens/Screen;extractRenderState(Lnet/minecraft/client/gui/GuiGraphicsExtractor;)V", shift = At.Shift.AFTER))
    private void smoothmenus$afterWidgets(GuiGraphicsExtractor graphics, CallbackInfo ci) {
        smoothmenus$animation.end((Screen) (Object) this, graphics);
    }

    @Inject(method = "extractTransparentBackground", at = @At("HEAD"), cancellable = true)
    private void smoothmenus$fadeBackground(GuiGraphicsExtractor graphics, CallbackInfo ci) {
        float alpha = smoothmenus$animation.backgroundAlpha();
        if (alpha < 1f) {
            // Same gradient vanilla draws, with its alpha scaled by the animation.
            graphics.fillGradient(0, 0, width, height, ARGB.multiplyAlpha(0xC0101010, alpha), ARGB.multiplyAlpha(0xD0101010, alpha));
            ci.cancel();
        }
    }
}
