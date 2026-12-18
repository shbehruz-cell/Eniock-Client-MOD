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
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Highlights selected blocks through walls anywhere in the loaded chunks. A client-side scanner,
 * so it works on any server where the chunks load. Scans a few times a second, skipping whole
 * chunk sections whose palette can't contain a target (cheap).
 */
public class Search extends Module {
    private final SettingGroup sgGeneral = settings.getDefaultGroup();
    private final SettingGroup sgRender = settings.createGroup("Render");

    private final Setting<List<Block>> blocks = sgGeneral.add(new BlockListSetting.Builder()
        .name("blocks")
        .description("Which blocks to search for.")
        .defaultValue(Blocks.DIAMOND_ORE, Blocks.DEEPSLATE_DIAMOND_ORE, Blocks.ANCIENT_DEBRIS, Blocks.SPAWNER)
        .build()
    );

    private final Setting<Integer> range = sgGeneral.add(new IntSetting.Builder()
        .name("radius")
        .description("Search radius in chunks (0 = your render distance).")
        .defaultValue(0)
        .range(0, 32)
        .sliderMax(16)
        .build()
    );

    private final Setting<Integer> maxCount = sgGeneral.add(new IntSetting.Builder()
        .name("max-count")
        .description("Maximum blocks drawn (keeps FPS stable).")
        .defaultValue(400)
        .range(10, 4000)
        .sliderMax(1500)
        .build()
    );

    private final Setting<Integer> tickDelay = sgGeneral.add(new IntSetting.Builder()
        .name("tick-delay")
        .description("Ticks between scans.")
        .defaultValue(10)
        .range(1, 60)
        .sliderMax(40)
        .build()
    );

    private final Setting<ShapeMode> shapeMode = sgRender.add(new EnumSetting.Builder<ShapeMode>()
        .name("shape-mode").description("How the box is drawn.").defaultValue(ShapeMode.Both).build());
    private final Setting<SettingColor> sideColor = sgRender.add(new ColorSetting.Builder()
        .name("side-color").description("Fill colour.").defaultValue(new SettingColor(140, 60, 255, 50)).build());
    private final Setting<SettingColor> lineColor = sgRender.add(new ColorSetting.Builder()
        .name("line-color").description("Outline colour.").defaultValue(new SettingColor(140, 60, 255, 255)).build());

    private final List<BlockPos> found = new ArrayList<>();
    private final Set<Block> targets = new HashSet<>();
    private int timer;

    public Search() {
        super(Categories.DonutPlus, "search", "Highlights selected blocks (diamonds, debris, spawners...) through walls.");
    }

    @Override
    public void onDeactivate() {
        found.clear();
    }

    @EventHandler
    private void onTick(TickEvent.Post event) {
        if (timer-- > 0 || mc.level == null || mc.player == null) return;
        timer = tickDelay.get();

        targets.clear();
        targets.addAll(blocks.get());
        found.clear();
        if (targets.isEmpty()) return;

        int r = range.get() > 0 ? range.get() : mc.options.getEffectiveRenderDistance();
        int cx = mc.player.chunkPosition().x(), cz = mc.player.chunkPosition().z();

        for (int x = cx - r; x <= cx + r; x++) {
            for (int z = cz - r; z <= cz + r; z++) {
                LevelChunk chunk = mc.level.getChunkSource().getChunk(x, z, ChunkStatus.FULL, false);
                if (chunk == null) continue;
                if (!scanChunk(chunk)) return; // hit the cap
            }
        }
    }

    /** Returns false when the draw cap is reached. */
    private boolean scanChunk(LevelChunk chunk) {
        int minY = chunk.getMinY();
        int baseX = chunk.getPos().getMinBlockX();
        int baseZ = chunk.getPos().getMinBlockZ();
        LevelChunkSection[] sections = chunk.getSections();

        for (int i = 0; i < sections.length; i++) {
            LevelChunkSection section = sections[i];
            if (section == null || section.hasOnlyAir()) continue;
            if (!section.maybeHas(state -> targets.contains(state.getBlock()))) continue;

            int sy = minY + (i << 4);
            for (int ly = 0; ly < 16; ly++) {
                for (int lz = 0; lz < 16; lz++) {
                    for (int lx = 0; lx < 16; lx++) {
                        BlockState state = section.getStates().get(lx, ly, lz);
                        if (!targets.contains(state.getBlock())) continue;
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
        for (BlockPos pos : found) {
            event.renderer.box(pos, side, line, shapeMode.get(), 0);
        }
    }

    @Override
    public String getInfoString() {
        return found.isEmpty() ? null : Integer.toString(found.size());
    }
}
