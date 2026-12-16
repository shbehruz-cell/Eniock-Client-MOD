/*
 * This file is part of Eniock (https://github.com/shbehruz-cell/Eniock-Client-MOD).
 * Licensed under the GNU General Public License v3.0 or later.
 */

package dev.eniock.systems.modules.render;

import dev.eniock.events.bus.EventHandler;
import dev.eniock.events.render.Render3DEvent;
import dev.eniock.events.world.TickEvent;
import dev.eniock.renderer.ShapeMode;
import dev.eniock.settings.*;
import dev.eniock.systems.modules.Categories;
import dev.eniock.systems.modules.Module;
import dev.eniock.utils.render.color.Color;
import dev.eniock.utils.render.color.SettingColor;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.entity.*;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.status.ChunkStatus;

import java.util.ArrayList;
import java.util.List;

/** Highlights chests, ender chests, shulkers, barrels etc. Scans chunks a few times a second only. */
public class StorageESP extends Module {
    private final SettingGroup sgGeneral = settings.getDefaultGroup();

    private final Setting<ShapeMode> shapeMode = sgGeneral.add(new EnumSetting.Builder<ShapeMode>()
        .name("shape-mode").description("How the box is drawn.").defaultValue(ShapeMode.Both).build());
    private final Setting<SettingColor> chest = sgGeneral.add(new ColorSetting.Builder()
        .name("chest").description("Chests and barrels.").defaultValue(new SettingColor(255, 160, 0)).build());
    private final Setting<SettingColor> ender = sgGeneral.add(new ColorSetting.Builder()
        .name("ender-chest").description("Ender chests.").defaultValue(new SettingColor(140, 60, 255)).build());
    private final Setting<SettingColor> shulker = sgGeneral.add(new ColorSetting.Builder()
        .name("shulker").description("Shulker boxes.").defaultValue(new SettingColor(255, 90, 200)).build());
    private final Setting<SettingColor> other = sgGeneral.add(new ColorSetting.Builder()
        .name("other").description("Furnaces, hoppers, dispensers.").defaultValue(new SettingColor(160, 160, 160)).build());
    private final Setting<Integer> fillAlpha = sgGeneral.add(new IntSetting.Builder()
        .name("fill-alpha").description("Fill transparency.").defaultValue(35).range(0, 255).sliderMax(255).build());
    private final Setting<Integer> maxCount = sgGeneral.add(new IntSetting.Builder()
        .name("max-count").description("Maximum boxes drawn (keeps FPS stable).").defaultValue(300).range(10, 2000).sliderMax(1000).build());

    private final List<BlockPos> positions = new ArrayList<>();
    private final List<Color> colors = new ArrayList<>();
    private final Color side = new Color();
    private int timer;

    public StorageESP() {
        super(Categories.Render, "storage-esp", "Renders storage blocks through walls.");
    }

    @Override
    public void onDeactivate() {
        positions.clear();
        colors.clear();
    }

    @EventHandler
    private void onTick(TickEvent.Post event) {
        if (timer-- > 0 || mc.level == null || mc.player == null) return;
        timer = 10;
        positions.clear();
        colors.clear();
        int r = mc.options.getEffectiveRenderDistance();
        int cx = mc.player.chunkPosition().x(), cz = mc.player.chunkPosition().z();
        for (int x = cx - r; x <= cx + r; x++) {
            for (int z = cz - r; z <= cz + r; z++) {
                LevelChunk chunk = mc.level.getChunkSource().getChunk(x, z, ChunkStatus.FULL, false);
                if (chunk == null) continue;
                for (BlockEntity be : chunk.getBlockEntities().values()) {
                    Color c = colorFor(be);
                    if (c == null) continue;
                    positions.add(be.getBlockPos());
                    colors.add(c);
                    if (positions.size() >= maxCount.get()) return;
                }
            }
        }
    }

    private Color colorFor(BlockEntity be) {
        if (be instanceof EnderChestBlockEntity) return ender.get();
        if (be instanceof ShulkerBoxBlockEntity) return shulker.get();
        if (be instanceof ChestBlockEntity || be instanceof BarrelBlockEntity) return chest.get();
        if (be instanceof AbstractFurnaceBlockEntity || be instanceof HopperBlockEntity || be instanceof DispenserBlockEntity) return other.get();
        return null;
    }

    @EventHandler
    private void onRender(Render3DEvent event) {
        for (int i = 0; i < positions.size(); i++) {
            Color c = colors.get(i);
            side.set(c).a(fillAlpha.get());
            event.renderer.box(positions.get(i), side, c, shapeMode.get(), 0);
        }
    }
}
