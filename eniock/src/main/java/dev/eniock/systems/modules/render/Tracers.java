/*
 * This file is part of Eniock (https://github.com/shbehruz-cell/Eniock-Client-MOD).
 * Licensed under the GNU General Public License v3.0 or later.
 */

package dev.eniock.systems.modules.render;

import net.minecraft.world.entity.EntityTypes;
import dev.eniock.events.bus.EventHandler;
import dev.eniock.events.render.Render3DEvent;
import dev.eniock.settings.*;
import dev.eniock.systems.modules.Categories;
import dev.eniock.systems.modules.Module;
import dev.eniock.systems.modules.Modules;
import dev.eniock.utils.render.RenderUtils;
import dev.eniock.utils.render.color.Color;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;

import java.util.Set;

public class Tracers extends Module {
    public enum Target { Body, Head, Feet }

    private final SettingGroup sgGeneral = settings.getDefaultGroup();

    private final Setting<Set<EntityType<?>>> entities = sgGeneral.add(new EntityTypeListSetting.Builder()
        .name("entities").description("Entities to draw lines to.").defaultValue(EntityTypes.PLAYER).build());
    private final Setting<Target> target = sgGeneral.add(new EnumSetting.Builder<Target>()
        .name("target").description("Which part of the entity the line points to.").defaultValue(Target.Body).build());
    private final Setting<Double> range = sgGeneral.add(new DoubleSetting.Builder()
        .name("range").description("Maximum distance.").defaultValue(128).range(8, 512).sliderMax(256).build());
    private final Setting<Boolean> distanceColor = sgGeneral.add(new BoolSetting.Builder()
        .name("distance-color").description("Colour lines by distance (red = close).").defaultValue(true).build());

    private final Color color = new Color();

    public Tracers() {
        super(Categories.Render, "tracers", "Draws lines to entities.");
    }

    @EventHandler
    private void onRender(Render3DEvent event) {
        if (mc.level == null || mc.player == null) return;
        ESP esp = Modules.get().get(ESP.class);
        for (Entity e : mc.level.entitiesForRendering()) {
            if (e == mc.player || !entities.get().contains(e.getType())) continue;
            double dist = e.distanceTo(mc.player);
            if (dist > range.get()) continue;
            if (distanceColor.get()) {
                float t = (float) Math.clamp(dist / 60.0, 0, 1);
                color.set((int) (255 * (1 - t)), (int) (255 * t), 80, 255);
            } else color.set(esp.getColor(e));
            double x = Mth.lerp(event.tickDelta, e.xo, e.getX());
            double y = Mth.lerp(event.tickDelta, e.yo, e.getY());
            double z = Mth.lerp(event.tickDelta, e.zo, e.getZ());
            double h = e.getBbHeight();
            y += switch (target.get()) { case Head -> h * 0.9; case Body -> h / 2; case Feet -> 0; };
            event.renderer.line(RenderUtils.center.x, RenderUtils.center.y, RenderUtils.center.z, x, y, z, color);
        }
    }
}
