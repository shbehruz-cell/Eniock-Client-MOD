/*
 * This file is part of Eniock (https://github.com/shbehruz-cell/Eniock-Client-MOD).
 * Licensed under the GNU General Public License v3.0 or later.
 */

package dev.eniock.systems.modules.render;

import net.minecraft.world.entity.EntityTypes;
import dev.eniock.events.bus.EventHandler;
import dev.eniock.events.render.Render3DEvent;
import dev.eniock.renderer.ShapeMode;
import dev.eniock.settings.*;
import dev.eniock.systems.friends.Friends;
import dev.eniock.systems.modules.Categories;
import dev.eniock.systems.modules.Module;
import dev.eniock.utils.render.color.Color;
import dev.eniock.utils.render.color.SettingColor;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;

import java.util.Set;

/** Highlights entities through walls. Box mode draws light gizmo boxes, Glow uses vanilla outline. */
public class ESP extends Module {
    public enum Mode { Box, Glow }

    private final SettingGroup sgGeneral = settings.getDefaultGroup();
    private final SettingGroup sgColors = settings.createGroup("Colors");

    public final Setting<Mode> mode = sgGeneral.add(new EnumSetting.Builder<Mode>()
        .name("mode").description("Rendering mode.").defaultValue(Mode.Box).build());
    public final Setting<Set<EntityType<?>>> entities = sgGeneral.add(new EntityTypeListSetting.Builder()
        .name("entities").description("Entities to highlight.").defaultValue(EntityTypes.PLAYER).build());
    public final Setting<ShapeMode> shapeMode = sgGeneral.add(new EnumSetting.Builder<ShapeMode>()
        .name("shape-mode").description("How the box is drawn.").defaultValue(ShapeMode.Both)
        .visible(() -> mode.get() == Mode.Box).build());
    public final Setting<Double> range = sgGeneral.add(new DoubleSetting.Builder()
        .name("range").description("Maximum distance.").defaultValue(128).range(8, 512).sliderMax(256).build());
    public final Setting<Boolean> ignoreSelf = sgGeneral.add(new BoolSetting.Builder()
        .name("ignore-self").description("Do not highlight yourself in third person.").defaultValue(true).build());

    public final Setting<SettingColor> playersColor = sgColors.add(new ColorSetting.Builder()
        .name("players-color").description("Players.").defaultValue(new SettingColor(139, 124, 255)).build());
    public final Setting<SettingColor> friendsColor = sgColors.add(new ColorSetting.Builder()
        .name("friends-color").description("Friends.").defaultValue(new SettingColor(0, 255, 180)).build());
    public final Setting<SettingColor> monstersColor = sgColors.add(new ColorSetting.Builder()
        .name("monsters-color").description("Hostile mobs.").defaultValue(new SettingColor(255, 80, 80)).build());
    public final Setting<SettingColor> animalsColor = sgColors.add(new ColorSetting.Builder()
        .name("animals-color").description("Passive mobs.").defaultValue(new SettingColor(80, 220, 120)).build());
    public final Setting<SettingColor> miscColor = sgColors.add(new ColorSetting.Builder()
        .name("misc-color").description("Other entities.").defaultValue(new SettingColor(200, 200, 200)).build());
    public final Setting<Integer> fillAlpha = sgColors.add(new IntSetting.Builder()
        .name("fill-alpha").description("Fill transparency.").defaultValue(40).range(0, 255).sliderMax(255).build());

    private final Color side = new Color();
    private final Color line = new Color();

    public ESP() {
        super(Categories.Render, "esp", "Renders entities through walls.");
    }

    public boolean isGlow() {
        return isActive() && mode.get() == Mode.Glow;
    }

    public boolean shouldSkip(Entity entity) {
        if (!entities.get().contains(entity.getType())) return true;
        if (ignoreSelf.get() && entity == mc.player) return true;
        if (mc.player == null) return true;
        return entity.distanceToSqr(mc.player) > range.get() * range.get();
    }

    public Color getColor(Entity entity) {
        if (entity instanceof Player p) {
            return Friends.get().isFriend(p) ? friendsColor.get() : playersColor.get();
        }
        MobCategory cat = entity.getType().getCategory();
        if (cat == MobCategory.MONSTER) return monstersColor.get();
        if (cat == MobCategory.MISC) return miscColor.get();
        return animalsColor.get();
    }

    @EventHandler
    private void onRender(Render3DEvent event) {
        if (mode.get() != Mode.Box || mc.level == null) return;
        for (Entity e : mc.level.entitiesForRendering()) {
            if (shouldSkip(e)) continue;
            if (e == mc.player && mc.options.getCameraType().isFirstPerson()) continue;
            Color c = getColor(e);
            line.set(c);
            side.set(c).a(fillAlpha.get());
            double dx = net.minecraft.util.Mth.lerp(event.tickDelta, e.xo, e.getX()) - e.getX();
            double dy = net.minecraft.util.Mth.lerp(event.tickDelta, e.yo, e.getY()) - e.getY();
            double dz = net.minecraft.util.Mth.lerp(event.tickDelta, e.zo, e.getZ()) - e.getZ();
            AABB b = e.getBoundingBox().move(dx, dy, dz);
            event.renderer.box(b, side, line, shapeMode.get(), 0);
        }
    }
}
