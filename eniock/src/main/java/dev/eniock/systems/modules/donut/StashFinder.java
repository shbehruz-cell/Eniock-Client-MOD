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
import dev.eniock.systems.config.ConfigManager;
import dev.eniock.systems.modules.Categories;
import dev.eniock.systems.modules.Module;
import dev.eniock.utils.render.color.Color;
import dev.eniock.utils.render.color.SettingColor;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.entity.*;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.status.ChunkStatus;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Finds bases and stashes by counting storage blocks per chunk. When a chunk holds more storage
 * than the threshold it is flagged, reported in chat (and optionally saved to file). Client-side,
 * so it works on any server. Great for DonutSMP and other anarchy-style servers.
 */
public class StashFinder extends Module {
    private final SettingGroup sgGeneral = settings.getDefaultGroup();
    private final SettingGroup sgRender = settings.createGroup("Render");

    private final Setting<Integer> threshold = sgGeneral.add(new IntSetting.Builder()
        .name("threshold")
        .description("Minimum storage blocks in one chunk before it counts as a stash.")
        .defaultValue(8)
        .range(1, 500)
        .sliderMax(64)
        .build()
    );

    private final Setting<Boolean> countChests = sgGeneral.add(new BoolSetting.Builder()
        .name("chests").description("Count chests, trapped chests and barrels.").defaultValue(true).build());
    private final Setting<Boolean> countShulkers = sgGeneral.add(new BoolSetting.Builder()
        .name("shulkers").description("Count shulker boxes.").defaultValue(true).build());
    private final Setting<Boolean> countEnder = sgGeneral.add(new BoolSetting.Builder()
        .name("ender-chests").description("Count ender chests.").defaultValue(true).build());
    private final Setting<Boolean> countOther = sgGeneral.add(new BoolSetting.Builder()
        .name("other").description("Count furnaces, hoppers and dispensers.").defaultValue(false).build());

    private final Setting<Integer> range = sgGeneral.add(new IntSetting.Builder()
        .name("radius").description("Scan radius in chunks (0 = your render distance).")
        .defaultValue(0).range(0, 64).sliderMax(32).build());
    private final Setting<Integer> tickDelay = sgGeneral.add(new IntSetting.Builder()
        .name("tick-delay").description("Ticks between scans.").defaultValue(20).range(1, 200).sliderMax(100).build());

    private final Setting<Boolean> notify = sgGeneral.add(new BoolSetting.Builder()
        .name("chat-feedback").description("Announce new stashes in chat.").defaultValue(true).build());
    private final Setting<Boolean> saveToFile = sgGeneral.add(new BoolSetting.Builder()
        .name("save-to-file").description("Append found stashes to config/eniock/stashes.csv.").defaultValue(true).build());

    private final Setting<Boolean> render = sgRender.add(new BoolSetting.Builder()
        .name("render").description("Draw a box around the chunk of each found stash.").defaultValue(true).build());
    private final Setting<ShapeMode> shapeMode = sgRender.add(new EnumSetting.Builder<ShapeMode>()
        .name("shape-mode").description("How the box is drawn.").defaultValue(ShapeMode.Both).build());
    private final Setting<SettingColor> sideColor = sgRender.add(new ColorSetting.Builder()
        .name("side-color").description("Fill colour.").defaultValue(new SettingColor(255, 160, 0, 40)).build());
    private final Setting<SettingColor> lineColor = sgRender.add(new ColorSetting.Builder()
        .name("line-color").description("Outline colour.").defaultValue(new SettingColor(255, 160, 0, 255)).build());

    private final Set<Long> known = new HashSet<>();
    private final List<ChunkPos> rendered = new ArrayList<>();
    private int timer;

    public StashFinder() {
        super(Categories.DonutPlus, "stash-finder", "Finds player bases and stashes by storage density.");
    }

    @Override
    public void onActivate() {
        known.clear();
        rendered.clear();
    }

    @Override
    public void onDeactivate() {
        rendered.clear();
    }

    @EventHandler
    private void onTick(TickEvent.Post event) {
        if (timer-- > 0 || mc.level == null || mc.player == null) return;
        timer = tickDelay.get();
        rendered.clear();

        int r = range.get() > 0 ? range.get() : mc.options.getEffectiveRenderDistance();
        int cx = mc.player.chunkPosition().x(), cz = mc.player.chunkPosition().z();

        for (int x = cx - r; x <= cx + r; x++) {
            for (int z = cz - r; z <= cz + r; z++) {
                LevelChunk chunk = mc.level.getChunkSource().getChunk(x, z, ChunkStatus.FULL, false);
                if (chunk == null) continue;

                int count = 0;
                for (BlockEntity be : chunk.getBlockEntities().values()) if (counts(be)) count++;
                if (count < threshold.get()) continue;

                ChunkPos pos = chunk.getPos();
                rendered.add(pos);
                long key = ((long) pos.x() & 0xFFFFFFFFL) | ((long) pos.z() << 32);
                if (known.add(key)) onNewStash(pos, count);
            }
        }
    }

    private boolean counts(BlockEntity be) {
        if (be instanceof EnderChestBlockEntity) return countEnder.get();
        if (be instanceof ShulkerBoxBlockEntity) return countShulkers.get();
        if (be instanceof ChestBlockEntity || be instanceof BarrelBlockEntity) return countChests.get();
        if (be instanceof AbstractFurnaceBlockEntity || be instanceof HopperBlockEntity || be instanceof DispenserBlockEntity)
            return countOther.get();
        return false;
    }

    private void onNewStash(ChunkPos pos, int count) {
        int bx = pos.getMiddleBlockX(), bz = pos.getMiddleBlockZ();
        if (notify.get()) info("Stash found: x=%d z=%d (%d storage blocks).", bx, bz, count);
        if (saveToFile.get()) {
            try {
                Path file = ConfigManager.folder().getParent().resolve("stashes.csv");
                Files.writeString(file, bx + "," + bz + "," + count + "\n",
                    StandardOpenOption.CREATE, StandardOpenOption.APPEND);
            } catch (IOException ignored) {
            }
        }
    }

    @EventHandler
    private void onRender(Render3DEvent event) {
        if (!render.get()) return;
        Color side = sideColor.get();
        Color line = lineColor.get();
        for (ChunkPos pos : rendered) {
            int minX = pos.getMinBlockX(), minZ = pos.getMinBlockZ();
            event.renderer.box(minX, mc.level.getMinY(), minZ,
                minX + 16, mc.level.getMaxY(), minZ + 16, side, line, shapeMode.get(), 0);
        }
    }

    @Override
    public String getInfoString() {
        return known.isEmpty() ? null : Integer.toString(known.size());
    }
}
