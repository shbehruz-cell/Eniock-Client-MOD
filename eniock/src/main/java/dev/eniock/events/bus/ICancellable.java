/*
 * This file is part of Eniock (https://github.com/shbehruz-cell/Eniock-Client-MOD).
 * Licensed under the GNU General Public License v3.0 or later.
 */

package dev.eniock.events.bus;

public interface ICancellable {
    void setCancelled(boolean cancelled);

    boolean isCancelled();

    default void cancel() {
        setCancelled(true);
    }
}
