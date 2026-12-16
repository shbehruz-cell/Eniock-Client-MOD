package dev.smoothmenus.mixin;

import dev.smoothmenus.anim.SmoothScroller;
import dev.smoothmenus.config.SmoothMenusConfig;
import net.minecraft.client.gui.components.AbstractScrollArea;
import net.minecraft.client.input.MouseButtonEvent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Turns instant list scrolling into a short smooth glide. */
@Mixin(AbstractScrollArea.class)
public abstract class AbstractScrollAreaMixin implements SmoothScroller {
    @Shadow
    public abstract double scrollAmount();

    @Shadow
    public abstract void setScrollAmount(double amount);

    @Shadow
    public abstract int maxScrollAmount();

    @Shadow
    protected abstract boolean scrollable();

    @Shadow
    protected abstract double scrollRate();

    @Unique
    private double smoothmenus$target;
    @Unique
    private boolean smoothmenus$animating;
    @Unique
    private long smoothmenus$lastNanos;

    @Inject(method = "mouseScrolled", at = @At("HEAD"), cancellable = true)
    private void smoothmenus$onScroll(double mouseX, double mouseY, double scrollX, double scrollY, CallbackInfoReturnable<Boolean> cir) {
        SmoothMenusConfig config = SmoothMenusConfig.get();
        if (!config.enabled || !config.smoothScrolling || config.scrollSmoothness <= 0) return;
        AbstractScrollArea self = (AbstractScrollArea) (Object) this;
        if (!self.isVisible() || !scrollable()) return;

        double base = smoothmenus$animating ? smoothmenus$target : scrollAmount();
        smoothmenus$target = Math.clamp(base - scrollY * scrollRate(), 0, maxScrollAmount());
        if (!smoothmenus$animating) smoothmenus$lastNanos = System.nanoTime();
        smoothmenus$animating = true;
        cir.setReturnValue(true);
    }

    @Inject(method = "mouseDragged", at = @At("HEAD"))
    private void smoothmenus$onDrag(MouseButtonEvent event, double dx, double dy, CallbackInfoReturnable<Boolean> cir) {
        smoothmenus$animating = false;
    }

    @Inject(method = "updateScrolling", at = @At("HEAD"))
    private void smoothmenus$onScrollbarGrab(MouseButtonEvent event, CallbackInfoReturnable<Boolean> cir) {
        smoothmenus$animating = false;
    }

    @Override
    public void smoothmenus$tickScroll() {
        if (!smoothmenus$animating) return;
        long now = System.nanoTime();
        double dt = Math.min((now - smoothmenus$lastNanos) / 1.0e9, 0.1);
        smoothmenus$lastNanos = now;

        // Higher smoothness = slower, longer glide. 0..100 -> speed 30..6 per second.
        double speed = 30 - SmoothMenusConfig.get().scrollSmoothness * 0.24;
        double target = Math.clamp(smoothmenus$target, 0, maxScrollAmount());
        double current = scrollAmount();
        double next = current + (target - current) * (1 - Math.exp(-speed * dt));
        if (Math.abs(target - next) < 0.5) {
            next = target;
            smoothmenus$animating = false;
        }
        setScrollAmount(next);
    }
}
