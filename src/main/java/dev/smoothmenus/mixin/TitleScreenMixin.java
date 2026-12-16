package dev.smoothmenus.mixin;

import dev.smoothmenus.config.SmoothMenusConfig;
import dev.smoothmenus.gui.SmoothMenusIconButton;
import dev.smoothmenus.gui.SmoothMenusScreen;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Adds the small Smooth Menus button right next to the Realms button. */
@Mixin(TitleScreen.class)
public abstract class TitleScreenMixin extends Screen {
    protected TitleScreenMixin(Component title) {
        super(title);
    }

    @Inject(method = "init", at = @At("TAIL"))
    private void smoothmenus$addButton(CallbackInfo ci) {
        if (!SmoothMenusConfig.get().titleScreenButton) return;

        AbstractWidget realms = null;
        for (GuiEventListener child : children()) {
            if (child instanceof AbstractWidget widget
                && widget.getMessage().getContents() instanceof TranslatableContents tc
                && tc.getKey().equals("menu.online")) {
                realms = widget;
                break;
            }
        }
        if (realms == null) {
            dev.smoothmenus.SmoothMenus.LOG.warn("Realms button not found on the title screen, Smooth Menus button not added");
            return;
        }

        int x = realms.getRight() + 4;
        int y = realms.getY() + (realms.getHeight() - SmoothMenusIconButton.SIZE) / 2;
        addRenderableWidget(new SmoothMenusIconButton(x, y,
            () -> minecraft.gui.setScreen(new SmoothMenusScreen(this))));
    }
}
