/*
 * This file is part of Eniock (https://github.com/shbehruz-cell/Eniock-Client-MOD).
 * Licensed under the GNU General Public License v3.0 or later.
 */

package dev.eniock.events.render;

import dev.eniock.renderer.Renderer3D;

/** Posted once per frame while Minecraft collects world gizmos. Draw with {@link #renderer} (through walls) or {@link #depthRenderer}. */
public class Render3DEvent {
    // NOTE: these must be declared before INSTANCE. Instance field initializers read them when
    // new Render3DEvent() runs, so if INSTANCE came first both renderers would be null forever.
    private static final Renderer3D RENDERER = new Renderer3D(true);
    private static final Renderer3D DEPTH_RENDERER = new Renderer3D(false);
    private static final Render3DEvent INSTANCE = new Render3DEvent();

    public Renderer3D renderer = RENDERER;
    public Renderer3D depthRenderer = DEPTH_RENDERER;
    public double frameTime;
    public float tickDelta;
    public double offsetX, offsetY, offsetZ;

    public static Render3DEvent get(float tickDelta, double camX, double camY, double camZ, double frameTime) {
        INSTANCE.tickDelta = tickDelta;
        INSTANCE.offsetX = camX;
        INSTANCE.offsetY = camY;
        INSTANCE.offsetZ = camZ;
        INSTANCE.frameTime = frameTime;
        return INSTANCE;
    }
}
