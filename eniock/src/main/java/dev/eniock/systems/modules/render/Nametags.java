/*
 * This file is part of Eniock (https://github.com/shbehruz-cell/Eniock-Client-MOD).
 * Licensed under the GNU General Public License v3.0 or later.
 */

package dev.eniock.systems.modules.render;

import net.minecraft.world.entity.EntityTypes;
import dev.eniock.events.bus.EventHandler;
import dev.eniock.events.render.Render3DEvent;
import dev.eniock.settings.*;
import dev.eniock.systems.friends.Friends;
import dev.eniock.systems.modules.Categories;
import dev.eniock.systems.modules.Module;
import dev.eniock.utils.entity.EntityUtils;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

import java.util.Set;

/** Bigger, more informative name tags (health, distance, ping) drawn as light text gizmos. */
public class Nametags extends Module {
    private final SettingGroup sgGeneral = settings.getDefaultGroup();

    private final Setting<Set<EntityType<?>>> entities = sgGeneral.add(new EntityTypeListSetting.Builder()
        .name("entities").description("Entities that get name tags.").defaultValue(EntityTypes.PLAYER).build());
    private final Setting<Double> scale = sgGeneral.add(new DoubleSetting.Builder()
        .name("scale").description("Text scale.").defaultValue(1.2).range(0.5, 4).sliderMax(3).build());
    private final Setting<Boolean> health = sgGeneral.add(new BoolSetting.Builder()
        .name("health").description("Show health.").defaultValue(true).build());
    private final Setting<Boolean> distance = sgGeneral.add(new BoolSetting.Builder()
        .name("distance").description("Show distance.").defaultValue(false).build());
    private final Setting<Boolean> ping = sgGeneral.add(new BoolSetting.Builder()
        .name("ping").description("Show ping of players.").defaultValue(true).build());
    private final Setting<Double> range = sgGeneral.add(new DoubleSetting.Builder()
        .name("range").description("Maximum distance.").defaultValue(96).range(8, 512).sliderMax(256).build());

    public Nametags() {
        super(Categories.Render, "nametags", "Bigger name tags with extra info.");
    }

    @EventHandler
    private void onRender(Render3DEvent event) {
        if (mc.level == null || mc.player == null) return;
        for (Entity e : mc.level.entitiesForRendering()) {
            if (e == mc.player || !entities.get().contains(e.getType())) continue;
            double dist = e.distanceTo(mc.player);
            if (dist > range.get()) continue;
            StringBuilder sb = new StringBuilder(EntityUtils.getName(e));
            if (ping.get() && e instanceof Player p) sb.append(" ").append(EntityUtils.getPing(p)).append("ms");
            int col = 0xFFFFFFFF;
            if (e instanceof Player p && Friends.get().isFriend(p)) col = 0xFF00FFB4;
            if (health.get() && e instanceof LivingEntity le) {
                sb.append(" ").append(Math.round(EntityUtils.getTotalHealth(le))).append("❤");
            }
            if (distance.get()) sb.append(" ").append(Math.round(dist)).append("m");
            double x = Mth.lerp(event.tickDelta, e.xo, e.getX());
            double y = Mth.lerp(event.tickDelta, e.yo, e.getY()) + e.getBbHeight() + 0.5;
            double z = Mth.lerp(event.tickDelta, e.zo, e.getZ());
            float s = (float) (scale.get() * Math.max(1, dist / 10));
            event.renderer.text(sb.toString(), new Vec3(x, y, z), col, s);
        }
    }
}
