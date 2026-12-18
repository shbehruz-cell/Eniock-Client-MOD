/*
 * This file is part of Eniock (https://github.com/shbehruz-cell/Eniock-Client-MOD).
 * Licensed under the GNU General Public License v3.0 or later.
 */

package dev.eniock.systems.modules.donut;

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
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.LevelChunkSection;
import net.minecraft.world.level.chunk.status.ChunkStatus;

import java.util.ArrayList;
import java.util.List;

/**
 * Finds amethyst geodes: budding amethyst (what you farm), amethyst clusters and amethyst blocks.
 * Client-side chunk scanner, so it works on any server where the chunks load.
 */
public class AmethystFinder extends Module {
    private final SettingGroup sgGeneral = settings.getDefaultGroup();

    private final Setting<Boolean> budding = sgGeneral.add(new BoolSetting.Builder()
        .name("budding-amethyst").description("Find budding amethyst (the farmable block).").defaultValue(true).build());
    private final Setting<Boolean> clusters = sgGeneral.add(new BoolSetting.Builder()
        .name("clusters").description("Find grown amethyst clusters.").defaultValue(true).build());
    private final Setting<Boolean> amethystBlock = sgGeneral.add(new BoolSetting.Builder()
        .name("amethyst-block").description("Find amethyst blocks.").defaultValue(false).build());

    private final Setting<Integer> range = sgGeneral.add(new IntSetting.Builder()
        .name("radius").description("Search radius in chunks (0 = your render distance).")
        .defaultValue(0).range(0, 32).sliderMax(16).build());
    private final Setting<Integer> maxCount = sgGeneral.add(new IntSetting.Builder()
        .name("max-count").description("Maximum blocks drawn.").defaultValue(400).range(10, 4000).sliderMax(1500).build());
    private final Setting<Integer> tickDelay = sgGeneral.add(new IntSetting.Builder()
        .name("tick-delay").description("Ticks between scans.").defaultValue(10).range(1, 60).sliderMax(40).build());

    private final Setting<ShapeMode> shapeMode = sgGeneral.add(new EnumSetting.Builder<ShapeMode>()
        .name("shape-mode").description("How the box is drawn.").defaultValue(ShapeMode.Both).build());
    private final Setting<SettingColor> sideColor = sgGeneral.add(new ColorSetting.Builder()
        .name("side-color").description("Fill colour.").defaultValue(new SettingColor(200, 80, 230, 50)).build());
    private final Setting<SettingColor> lineColor = sgGeneral.add(new ColorSetting.Builder()
        .name("line-color").description("Outline colour.").defaultValue(new SettingColor(200, 80, 230, 255)).build());

    private final List<BlockPos> found = new ArrayList<>();
    private int timer;

    public AmethystFinder() {
        super(Categories.DonutPlus, "amethyst-finder", "Finds amethyst geodes (budding amethyst, clusters) through walls.");
    }

    @Override
    public void onDeactivate() {
        found.clear();
    }

    private boolean isTarget(Block b) {
        if (budding.get() && b == Blocks.BUDDING_AMETHYST) return true;
        if (clusters.get() && b == Blocks.AMETHYST_CLUSTER) return true;
        return amethystBlock.get() && b == Blocks.AMETHYST_BLOCK;
    }

    @EventHandler
    private void onTick(TickEvent.Post event) {
        if (timer-- > 0 || mc.level == null || mc.player == null) return;
        timer = tickDelay.get();
        found.clear();

        int r = range.get() > 0 ? range.get() : mc.options.getEffectiveRenderDistance();
        int cx = mc.player.chunkPosition().x(), cz = mc.player.chunkPosition().z();

        for (int x = cx - r; x <= cx + r; x++) {
            for (int z = cz - r; z <= cz + r; z++) {
                LevelChunk chunk = mc.level.getChunkSource().getChunk(x, z, ChunkStatus.FULL, false);
                if (chunk == null) continue;
                if (!scanChunk(chunk)) return;
            }
        }
    }

    private boolean scanChunk(LevelChunk chunk) {
        int minY = chunk.getMinY();
        int baseX = chunk.getPos().getMinBlockX();
        int baseZ = chunk.getPos().getMinBlockZ();
        LevelChunkSection[] sections = chunk.getSections();

        for (int i = 0; i < sections.length; i++) {
            LevelChunkSection section = sections[i];
            if (section == null || section.hasOnlyAir()) continue;
            if (!section.maybeHas(state -> isTarget(state.getBlock()))) continue;

            int sy = minY + (i << 4);
            for (int ly = 0; ly < 16; ly++) {
                for (int lz = 0; lz < 16; lz++) {
                    for (int lx = 0; lx < 16; lx++) {
                        BlockState state = section.getStates().get(lx, ly, lz);
                        if (!isTarget(state.getBlock())) continue;
                        found.add(new BlockPos(baseX + lx, sy + ly, baseZ + lz));
                        if (found.size() >= maxCount.get()) return false;
                    }
                }
            }
        }
        return true;
    }

    @EventHandler
    private void onRender(Render3DEvent event) {
        Color side = sideColor.get();
        Color line = lineColor.get();
        for (BlockPos pos : found) event.renderer.box(pos, side, line, shapeMode.get(), 0);
    }

    @Override
    public String getInfoString() {
        return found.isEmpty() ? null : Integer.toString(found.size());
    }
}
