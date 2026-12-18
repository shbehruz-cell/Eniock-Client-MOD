/*
 * This file is part of Eniock (https://github.com/shbehruz-cell/Eniock-Client-MOD).
 * Licensed under the GNU General Public License v3.0 or later.
 */

package dev.eniock.utils.misc;

import java.lang.management.ManagementFactory;

/**
 * Lightweight system telemetry for the HUD. Reads the JVM's CPU load through the
 * {@code com.sun.management} bean (part of the JDK) and caches it so the HUD can poll it every frame
 * without measuring the process on each call.
 */
public final class SystemStats {
    private SystemStats() {
    }

    private static final com.sun.management.OperatingSystemMXBean OS = osBean();
    private static long lastPoll;
    private static int cpu;

    private static com.sun.management.OperatingSystemMXBean osBean() {
        try {
            return (com.sun.management.OperatingSystemMXBean) ManagementFactory.getOperatingSystemMXBean();
        } catch (Throwable t) {
            return null;
        }
    }

    /** This JVM's CPU usage as a whole-number percentage (0-100), refreshed at most twice a second. */
    public static int cpuPercent() {
        if (OS == null) return 0;
        long now = System.currentTimeMillis();
        if (now - lastPoll >= 500) {
            lastPoll = now;
            double load = OS.getProcessCpuLoad();   // this process only
            if (load < 0) load = OS.getCpuLoad();   // whole machine, as a fallback while warming up
            if (load >= 0) cpu = (int) Math.round(Math.min(1.0, load) * 100);
        }
        return cpu;
    }
}
