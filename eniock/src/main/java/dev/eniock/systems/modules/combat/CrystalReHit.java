/*
 * This file is part of Eniock (https://github.com/shbehruz-cell/Eniock-Client-MOD).
 * Licensed under the GNU General Public License v3.0 or later.
 */

package dev.eniock.systems.modules.combat;

import dev.eniock.events.bus.EventHandler;
import dev.eniock.events.world.TickEvent;
import dev.eniock.settings.*;
import dev.eniock.systems.modules.Categories;
import dev.eniock.systems.modules.Module;
import dev.eniock.utils.player.PlayerUtils;
import net.minecraft.network.protocol.game.ServerboundAttackPacket;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.boss.enderdragon.EndCrystal;

/**
 * Instantly attacks nearby placed end crystals so they explode. With the default "hold right click"
 * on, it only fires while you hold use, so you place a crystal and it blows it the moment it lands.
 */
public class CrystalReHit extends Module {
    private final SettingGroup sgGeneral = settings.getDefaultGroup();

    private final Setting<Double> range = sgGeneral.add(new DoubleSetting.Builder()
        .name("range").description("Maximum distance to hit a crystal.").defaultValue(5.0).range(1, 8).sliderMax(8).build());
    private final Setting<Boolean> onlyWhileHolding = sgGeneral.add(new BoolSetting.Builder()
        .name("hold-right-click").description("Only hit crystals while you hold use (right click).").defaultValue(true).build());
    private final Setting<Integer> delay = sgGeneral.add(new IntSetting.Builder()
        .name("delay").description("Ticks between hits. 0 is every tick.").defaultValue(0).range(0, 20).sliderMax(10).build());
    private final Setting<Boolean> swing = sgGeneral.add(new BoolSetting.Builder()
        .name("swing").description("Swing your hand when hitting.").defaultValue(true).build());

    private int timer;

    public CrystalReHit() {
        super(Categories.Combat, "crystal-rehit", "Hits placed crystals so they explode instantly.");
    }

    @Override
    public void onActivate() {
        timer = 0;
    }

    @EventHandler
    private void onTick(TickEvent.Pre event) {
        if (mc.player == null || mc.level == null || mc.gameMode == null || mc.gui.screen() != null) return;
        if (onlyWhileHolding.get() && !mc.options.keyUse.isDown()) return;
        if (timer-- > 0) return;

        double rangeSq = range.get() * range.get();
        boolean hit = false;
        for (Entity entity : mc.level.entitiesForRendering()) {
            if (!(entity instanceof EndCrystal crystal)) continue;
            if (PlayerUtils.squaredDistanceTo(crystal) > rangeSq) continue;
            mc.player.connection.send(new ServerboundAttackPacket(crystal.getId()));
            if (swing.get()) mc.player.swing(InteractionHand.MAIN_HAND, mc.player.getMainHandItem().getInteractAnimation(), false);
            hit = true;
        }
        if (hit) timer = delay.get();
    }
}
