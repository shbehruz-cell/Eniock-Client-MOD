/*
 * This file is part of the Meteor Client distribution (https://github.com/MeteorDevelopment/meteor-client).
 * Copyright (c) Meteor Development.
 * Modified for Eniock.
 */

package dev.eniock.utils.render;

import dev.eniock.Eniock;
import dev.eniock.events.bus.EventHandler;
import dev.eniock.events.render.Render3DEvent;
import dev.eniock.events.world.TickEvent;
import dev.eniock.renderer.ShapeMode;
import dev.eniock.utils.render.color.Color;
import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;

import static dev.eniock.Eniock.mc;

public class RenderUtils {
    /** Point in front of the camera, used as the start of tracer lines. */
    public static Vec3 center = Vec3.ZERO;

    private static final List<RenderBlock> renderBlocks = new ArrayList<>();

    private RenderUtils() {
    }

    public static void init() {
        Eniock.EVENT_BUS.subscribe(RenderUtils.class);
    }

    public static void updateCenter(float tickDelta) {
        if (mc.player == null) return;
        Vec3 eye = mc.gameRenderer.mainCamera().position();
        Vec3 look = Vec3.directionFromRotation(mc.gameRenderer.mainCamera().xRot(), mc.gameRenderer.mainCamera().yRot());
        center = eye.add(look.scale(1.0));
    }

    public static void renderTickingBlock(BlockPos blockPos, Color sideColor, Color lineColor, ShapeMode shapeMode, int excludeDir, int duration, boolean fade, boolean shrink) {
        renderBlocks.removeIf(next -> next.pos.equals(blockPos));
        renderBlocks.add(new RenderBlock().set(blockPos, sideColor, lineColor, shapeMode, excludeDir, duration, fade, shrink));
    }

    @EventHandler
    private static void onTick(TickEvent.Pre event) {
        if (renderBlocks.isEmpty()) return;
        renderBlocks.forEach(RenderBlock::tick);
        renderBlocks.removeIf(block -> block.ticks <= 0);
    }

    @EventHandler
    private static void onRender(Render3DEvent event) {
        for (RenderBlock block : renderBlocks) block.render(event);
    }

    public static class RenderBlock {
        public BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        public Color sideColor, lineColor;
        public ShapeMode shapeMode;
        public int excludeDir;
        public int ticks, duration;
        public boolean fade, shrink;

        public RenderBlock set(BlockPos blockPos, Color sideColor, Color lineColor, ShapeMode shapeMode, int excludeDir, int duration, boolean fade, boolean shrink) {
            pos.set(blockPos);
            this.sideColor = new Color(sideColor);
            this.lineColor = new Color(lineColor);
            this.shapeMode = shapeMode;
            this.excludeDir = excludeDir;
            this.fade = fade;
            this.shrink = shrink;
            this.ticks = duration;
            this.duration = duration;
            return this;
        }

        public void tick() {
            ticks--;
        }

        public void render(Render3DEvent event) {
            int preSideA = sideColor.a;
            int preLineA = lineColor.a;
            double x1 = pos.getX(), y1 = pos.getY(), z1 = pos.getZ(), x2 = pos.getX() + 1, y2 = pos.getY() + 1, z2 = pos.getZ() + 1;
            double d = (double) (ticks - event.tickDelta) / duration;
            if (fade) {
                sideColor.a = (int) (sideColor.a * d);
                lineColor.a = (int) (lineColor.a * d);
            }
            if (shrink) {
                double s = (1 - d) / 2;
                x1 += s; y1 += s; z1 += s;
                x2 -= s; y2 -= s; z2 -= s;
            }
            event.renderer.box(x1, y1, z1, x2, y2, z2, sideColor, lineColor, shapeMode, excludeDir);
            sideColor.a = preSideA;
            lineColor.a = preLineA;
        }
    }
}
