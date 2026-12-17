/*
 * This file is part of Eniock (https://github.com/shbehruz-cell/Eniock-Client-MOD).
 * Licensed under the GNU General Public License v3.0 or later.
 */

package dev.eniock.systems.modules.combat;

import net.minecraft.world.entity.EntityTypes;
import dev.eniock.events.bus.EventHandler;
import dev.eniock.events.world.TickEvent;
import dev.eniock.settings.*;
import dev.eniock.systems.friends.Friends;
import dev.eniock.systems.modules.Categories;
import dev.eniock.systems.modules.Module;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.EntityHitResult;

import java.util.Set;

/** Attacks whatever entity is under the crosshair once the weapon is charged. */
public class TriggerBot extends Module {
    private final SettingGroup sgGeneral = settings.getDefaultGroup();

    private final Setting<Set<EntityType<?>>> entities = sgGeneral.add(new EntityTypeListSetting.Builder()
        .name("entities").description("Entities to attack.").onlyAttackable().defaultValue(EntityTypes.PLAYER).build());
    private final Setting<Boolean> smartDelay = sgGeneral.add(new BoolSetting.Builder()
        .name("smart-delay").description("Wait for the full attack cooldown.").defaultValue(true).build());
    private final Setting<Integer> hitDelay = sgGeneral.add(new IntSetting.Builder()
        .name("hit-delay").description("Ticks between hits when smart delay is off.").defaultValue(0).range(0, 60).sliderMax(20)
        .visible(() -> !smartDelay.get()).build());
    private final Setting<double[]> randomDelay = sgGeneral.add(new RangeSetting.Builder()
        .name("random-delay").description("Extra random delay in ticks.").defaultValue(0, 2).range(0, 10).build());
    private final Setting<Boolean> ignoreFriends = sgGeneral.add(new BoolSetting.Builder()
        .name("ignore-friends").description("Never attack friends.").defaultValue(true).build());

    private int timer;

    public TriggerBot() {
        super(Categories.Combat, "trigger-bot", "Attacks the entity you look at.");
    }

    @EventHandler
    private void onTick(TickEvent.Pre event) {
        if (mc.player == null || mc.gameMode == null || mc.gui.screen() != null) return;
        if (!(mc.hitResult instanceof EntityHitResult ehr)) return;
        Entity e = ehr.getEntity();
        if (!entities.get().contains(e.getType())) return;
        if (e instanceof LivingEntity le && (le.isDeadOrDying() || le.getHealth() <= 0)) return;
        if (ignoreFriends.get() && e instanceof Player p && !Friends.get().shouldAttack(p)) return;
        if (smartDelay.get()) {
            if (mc.player.getAttackStrengthScale(0.5f) < 1) return;
        } else if (timer-- > 0) return;
        mc.gameMode.attack(mc.player, e);
        mc.player.swing(InteractionHand.MAIN_HAND, mc.player.getMainHandItem().getInteractAnimation(), false);
        timer = hitDelay.get() + (int) Math.round(((RangeSetting) randomDelay).random());
    }
}
