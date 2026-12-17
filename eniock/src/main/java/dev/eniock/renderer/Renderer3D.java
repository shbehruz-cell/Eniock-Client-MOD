/*
 * This file is part of Eniock (https://github.com/shbehruz-cell/Eniock-Client-MOD).
 * Licensed under the GNU General Public License v3.0 or later.
 */

package dev.eniock.renderer;

import dev.eniock.utils.render.color.Color;
import net.minecraft.core.BlockPos;
import net.minecraft.gizmos.GizmoProperties;
import net.minecraft.gizmos.GizmoStyle;
import net.minecraft.gizmos.Gizmos;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * World-space shape drawing built on Minecraft's own gizmo renderer (the one used by the
 * debug renderers). No custom shaders or buffers, so it costs almost nothing on weak GPUs.
 * Same method names as Meteor's Renderer3D so ported modules work unchanged.
 */
public class Renderer3D {
    public static float lineWidth = 2f;

    private final boolean throughWalls;

    public Renderer3D(boolean throughWalls) {
        this.throughWalls = throughWalls;
    }

    private void apply(GizmoProperties props) {
        if (throughWalls) props.setAlwaysOnTop();
    }

    private static int argb(Color c) {
        return (c.a << 24) | (c.r << 16) | (c.g << 8) | c.b;
    }

    public void line(double x1, double y1, double z1, double x2, double y2, double z2, Color color1, Color color2) {
        line(x1, y1, z1, x2, y2, z2, color1);
    }

    public void line(double x1, double y1, double z1, double x2, double y2, double z2, Color color) {
        if (color.a == 0) return;
        apply(Gizmos.line(new Vec3(x1, y1, z1), new Vec3(x2, y2, z2), argb(color), lineWidth));
    }

    public void boxLines(double x1, double y1, double z1, double x2, double y2, double z2, Color color, int excludeDir) {
        if (color.a == 0) return;
        apply(Gizmos.cuboid(new AABB(x1, y1, z1, x2, y2, z2), GizmoStyle.stroke(argb(color), lineWidth)));
    }

    public void blockLines(int x, int y, int z, Color color, int excludeDir) {
        boxLines(x, y, z, x + 1, y + 1, z + 1, color, excludeDir);
    }

    public void boxSides(double x1, double y1, double z1, double x2, double y2, double z2, Color color, int excludeDir) {
        if (color.a == 0) return;
        apply(Gizmos.cuboid(new AABB(x1, y1, z1, x2, y2, z2), GizmoStyle.fill(argb(color))));
    }

    public void blockSides(int x, int y, int z, Color color, int excludeDir) {
        boxSides(x, y, z, x + 1, y + 1, z + 1, color, excludeDir);
    }

    public void box(double x1, double y1, double z1, double x2, double y2, double z2, Color sideColor, Color lineColor, ShapeMode mode, int excludeDir) {
        boolean sides = mode.sides() && sideColor.a > 0;
        boolean lines = mode.lines() && lineColor.a > 0;
        if (!sides && !lines) return;
        GizmoStyle style;
        if (sides && lines) style = GizmoStyle.strokeAndFill(argb(lineColor), lineWidth, argb(sideColor));
        else if (sides) style = GizmoStyle.fill(argb(sideColor));
        else style = GizmoStyle.stroke(argb(lineColor), lineWidth);
        apply(Gizmos.cuboid(new AABB(x1, y1, z1, x2, y2, z2), style));
    }

    public void box(BlockPos pos, Color sideColor, Color lineColor, ShapeMode mode, int excludeDir) {
        box(pos.getX(), pos.getY(), pos.getZ(), pos.getX() + 1, pos.getY() + 1, pos.getZ() + 1, sideColor, lineColor, mode, excludeDir);
    }

    public void box(AABB box, Color sideColor, Color lineColor, ShapeMode mode, int excludeDir) {
        box(box.minX, box.minY, box.minZ, box.maxX, box.maxY, box.maxZ, sideColor, lineColor, mode, excludeDir);
    }

    public void quad(double x1, double y1, double z1, double x2, double y2, double z2, double x3, double y3, double z3, double x4, double y4, double z4, Color color) {
        if (color.a == 0) return;
        apply(Gizmos.rect(new Vec3(x1, y1, z1), new Vec3(x2, y2, z2), new Vec3(x3, y3, z3), new Vec3(x4, y4, z4), GizmoStyle.fill(argb(color))));
    }

    public void quad(double x1, double y1, double z1, double x2, double y2, double z2, double x3, double y3, double z3, double x4, double y4, double z4, Color topLeft, Color topRight, Color bottomRight, Color bottomLeft) {
        quad(x1, y1, z1, x2, y2, z2, x3, y3, z3, x4, y4, z4, topLeft);
    }

    public void quadVertical(double x1, double y1, double z1, double x2, double y2, double z2, Color color) {
        quad(x1, y1, z1, x1, y2, z1, x2, y2, z2, x2, y1, z2, color);
    }

    public void quadHorizontal(double x1, double y, double z1, double x2, double z2, Color color) {
        quad(x1, y, z1, x1, y, z2, x2, y, z2, x2, y, z1, color);
    }

    public void gradientQuadVertical(double x1, double y1, double z1, double x2, double y2, double z2, Color topColor, Color bottomColor) {
        quadVertical(x1, y1, z1, x2, y2, z2, topColor);
    }

    public void side(double x1, double y1, double z1, double x2, double y2, double z2, double x3, double y3, double z3, double x4, double y4, double z4, Color sideColor, Color lineColor, ShapeMode mode) {
        if (mode.sides()) quad(x1, y1, z1, x2, y2, z2, x3, y3, z3, x4, y4, z4, sideColor);
        if (mode.lines()) {
            line(x1, y1, z1, x2, y2, z2, lineColor);
            line(x2, y2, z2, x3, y3, z3, lineColor);
            line(x3, y3, z3, x4, y4, z4, lineColor);
            line(x4, y4, z4, x1, y1, z1, lineColor);
        }
    }

    public void sideVertical(double x1, double y1, double z1, double x2, double y2, double z2, Color sideColor, Color lineColor, ShapeMode mode) {
        side(x1, y1, z1, x1, y2, z1, x2, y2, z2, x2, y1, z2, sideColor, lineColor, mode);
    }

    public void sideHorizontal(double x1, double y, double z1, double x2, double z2, Color sideColor, Color lineColor, ShapeMode mode) {
        side(x1, y, z1, x1, y, z2, x2, y, z2, x2, y, z1, sideColor, lineColor, mode);
    }

    public void text(String text, Vec3 pos, int color, float scale) {
        apply(Gizmos.billboardText(text, pos, net.minecraft.gizmos.TextGizmo.Style.forColorAndCentered(color).withScale(scale)));
    }
}
