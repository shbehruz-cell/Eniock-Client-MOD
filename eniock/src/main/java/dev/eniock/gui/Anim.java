/*
 * This file is part of Eniock (https://github.com/shbehruz-cell/Eniock-Client-MOD).
 * Licensed under the GNU General Public License v3.0 or later.
 */

package dev.eniock.gui;

import dev.eniock.systems.config.ClientSettings;

/** Frame-rate independent exponential easing toward a target value. */
public final class Anim {
    public float value, target;

    public Anim(float v) {
        value = target = v;
    }

    public Anim to(float t) {
        target = t;
        return this;
    }

    public void snap(float v) {
        value = target = v;
    }

    /** @param speed how quickly the value catches up (higher = faster) */
    public float update(float dt, float speed) {
        ClientSettings cs = ClientSettings.get();
        if (cs != null && !cs.animations.get()) {
            value = target;
            return value;
        }
        float mul = cs == null ? 1f : cs.animationSpeed.get().floatValue();
        value += (target - value) * (float) (1 - Math.exp(-dt * speed * mul));
        if (Math.abs(target - value) < 0.0005f) value = target;
        return value;
    }

    public boolean done() {
        return value == target;
    }
}
