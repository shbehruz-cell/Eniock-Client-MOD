package dev.smoothmenus.mixin;

import dev.smoothmenus.anim.SmoothScroller;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractWidget;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(AbstractWidget.class)
public abstract class AbstractWidgetMixin {
    @Inject(method = "extractRenderState", at = @At("HEAD"))
    private void smoothmenus$tickSmoothScroll(GuiGraphicsExtractor graphics, CallbackInfo ci) {
        if (this instanceof SmoothScroller scroller) scroller.smoothmenus$tickScroll();
    }
}
