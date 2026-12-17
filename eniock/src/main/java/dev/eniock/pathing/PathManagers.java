/*
 * This file is part of the Meteor Client distribution (https://github.com/MeteorDevelopment/meteor-client).
 * Copyright (c) Meteor Development.
 * Modified for Eniock: no Baritone integration, always the no-op path manager.
 */

package dev.eniock.pathing;

public class PathManagers {
    private static final IPathManager INSTANCE = new NopPathManager();

    private PathManagers() {
    }

    public static IPathManager get() {
        return INSTANCE;
    }
}
