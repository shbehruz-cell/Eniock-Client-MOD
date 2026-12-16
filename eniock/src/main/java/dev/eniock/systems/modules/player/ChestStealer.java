/*
 * This file is part of Eniock (https://github.com/shbehruz-cell/Eniock-Client-MOD).
 * Licensed under the GNU General Public License v3.0 or later.
 */

package dev.eniock.systems.modules.player;

import dev.eniock.events.bus.EventHandler;
import dev.eniock.events.world.TickEvent;
import dev.eniock.settings.*;
import dev.eniock.systems.modules.Categories;
import dev.eniock.systems.modules.Module;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.inventory.ShulkerBoxMenu;

/** Moves every item from an opened chest/barrel/shulker into your inventory. */
public class ChestStealer extends Module {
    private final SettingGroup sgGeneral = settings.getDefaultGroup();

    private final Setting<Integer> delay = sgGeneral.add(new IntSetting.Builder()
        .name("delay").description("Ticks between moved stacks (0 = instant).").defaultValue(1).range(0, 20).sliderMax(10).build());
    private final Setting<Boolean> autoClose = sgGeneral.add(new BoolSetting.Builder()
        .name("auto-close").description("Close the chest when it is empty.").defaultValue(true).build());

    private int timer;

    public ChestStealer() {
        super(Categories.Player, "chest-stealer", "Empties containers instantly.");
    }

    @EventHandler
    private void onTick(TickEvent.Post event) {
        if (mc.player == null || mc.gameMode == null) return;
        if (!(mc.gui.screen() instanceof AbstractContainerScreen<?> screen)) return;
        AbstractContainerMenu menu = screen.getMenu();
        int size;
        if (menu instanceof ChestMenu cm) size = cm.getRowCount() * 9;
        else if (menu instanceof ShulkerBoxMenu) size = 27;
        else return;
        if (timer-- > 0) return;
        boolean moved = false;
        for (int i = 0; i < size; i++) {
            if (!menu.getSlot(i).hasItem()) continue;
            mc.gameMode.handleContainerInput(menu.containerId, i, 0, ContainerInput.QUICK_MOVE, mc.player);
            moved = true;
            if (delay.get() > 0) { timer = delay.get(); return; }
        }
        if (!moved && autoClose.get()) mc.player.closeContainer();
    }
}
