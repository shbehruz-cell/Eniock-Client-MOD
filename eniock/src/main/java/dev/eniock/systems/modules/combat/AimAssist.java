/*
 * This file is part of Eniock (https://github.com/shbehruz-cell/Eniock-Client-MOD).
 * Licensed under the GNU General Public License v3.0 or later.
 */

package dev.eniock.systems.modules.combat;

import net.minecraft.world.entity.EntityTypes;
import dev.eniock.events.bus.EventHandler;
import dev.eniock.events.render.Render3DEvent;
import dev.eniock.settings.*;
import dev.eniock.systems.friends.Friends;
import dev.eniock.systems.modules.Categories;
import dev.eniock.systems.modules.Module;
import dev.eniock.utils.entity.SortPriority;
import dev.eniock.utils.entity.TargetUtils;
import dev.eniock.utils.player.PlayerUtils;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

import java.util.Set;

/** Smoothly pulls the camera toward the closest target. Frame-rate independent. */
public class AimAssist extends Module {
    private final SettingGroup sgGeneral = settings.getDefaultGroup();

    private final Setting<Set<EntityType<?>>> entities = sgGeneral.add(new EntityTypeListSetting.Builder()
        .name("entities").description("Entities to aim at.").onlyAttackable().defaultValue(EntityTypes.PLAYER).build());
    private final Setting<Double> range = sgGeneral.add(new DoubleSetting.Builder()
        .name("range").description("Maximum distance.").defaultValue(5).range(1, 12).sliderMax(8).build());
    private final Setting<Double> fov = sgGeneral.add(new DoubleSetting.Builder()
        .name("fov").description("Only targets inside this angle.").defaultValue(90).range(10, 360).sliderMax(360).build());
    private final Setting<Double> speed = sgGeneral.add(new DoubleSetting.Builder()
        .name("speed").description("How fast the aim moves.").defaultValue(4).range(0.5, 20).sliderMax(15).build());
    private final Setting<Boolean> vertical = sgGeneral.add(new BoolSetting.Builder()
        .name("vertical").description("Also adjust pitch.").defaultValue(true).build());
    private final Setting<Boolean> throughWalls = sgGeneral.add(new BoolSetting.Builder()
        .name("through-walls").description("Aim at targets behind walls.").defaultValue(false).build());
    private final Setting<SortPriority> priority = sgGeneral.add(new EnumSetting.Builder<SortPriority>()
        .name("priority").description("Which target to prefer.").defaultValue(SortPriority.ClosestAngle).build());

    public AimAssist() {
        super(Categories.Combat, "aim-assist", "Smoothly aims at targets.");
    }

    private boolean valid(Entity e) {
        if (e == mc.player || !e.isAlive() || !entities.get().contains(e.getType())) return false;
        if (e instanceof LivingEntity le && le.isDeadOrDying()) return false;
        if (e instanceof Player p && !Friends.get().shouldAttack(p)) return false;
        if (PlayerUtils.distanceTo(e) > range.get()) return false;
        if (!throughWalls.get() && !PlayerUtils.canSeeEntity(e)) return false;
        float[] a = PlayerUtils.calculateAngle(e.getBoundingBox().getCenter());
        return Math.abs(Mth.wrapDegrees(a[0] - mc.player.getYRot())) <= fov.get() / 2;
    }

    @EventHandler
    private void onRender(Render3DEvent event) {
        if (mc.player == null || mc.gui.screen() != null) return;
        Entity t = TargetUtils.get(this::valid, priority.get());
        if (t == null) return;
        Vec3 c = t.getBoundingBox().getCenter();
        float[] a = PlayerUtils.calculateAngle(c);
        float k = (float) Math.min(1, speed.get() * event.frameTime * 6);
        float dy = Mth.wrapDegrees(a[0] - mc.player.getYRot());
        mc.player.setYRot(mc.player.getYRot() + dy * k);
        if (vertical.get()) {
            float dp = a[1] - mc.player.getXRot();
            mc.player.setXRot(Math.clamp(mc.player.getXRot() + dp * k, -90, 90));
        }
    }
}
