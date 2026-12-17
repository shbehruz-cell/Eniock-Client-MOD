/*
 * This file is part of Eniock (https://github.com/shbehruz-cell/Eniock-Client-MOD).
 * Licensed under the GNU General Public License v3.0 or later.
 */

package dev.eniock.events.bus;

import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandles;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Small, allocation free event bus. Listeners are found once per class and cached, and the
 * per-event listener arrays are rebuilt only when something subscribes or unsubscribes,
 * so posting an event is just an array walk (cheap on low-end PCs).
 */
public class EventBus {
    private record Listener(Object owner, MethodHandle handle, int priority, boolean isStatic) {
    }

    private record Found(Method method, Class<?> eventType, int priority) {
    }

    private static final Listener[] EMPTY = new Listener[0];
    private static final Map<Class<?>, List<Found>> FOUND_CACHE = new ConcurrentHashMap<>();

    private final Map<Class<?>, Listener[]> listeners = new IdentityHashMap<>();
    private final Map<Class<?>, Listener[]> resolved = new ConcurrentHashMap<>();
    private final Map<Object, Boolean> subscribed = new IdentityHashMap<>();

    public synchronized void subscribe(Object object) {
        if (subscribed.put(object, Boolean.TRUE) != null) return;
        boolean isClass = object instanceof Class<?>;
        Class<?> klass = isClass ? (Class<?>) object : object.getClass();
        for (Found found : find(klass)) {
            boolean isStatic = Modifier.isStatic(found.method.getModifiers());
            if (isClass != isStatic) continue;
            try {
                MethodHandle handle = MethodHandles.lookup().unreflect(found.method);
                if (!isStatic) handle = handle.bindTo(object);
                Listener listener = new Listener(object, handle, found.priority, isStatic);
                Listener[] old = listeners.getOrDefault(found.eventType, EMPTY);
                Listener[] next = Arrays.copyOf(old, old.length + 1);
                next[old.length] = listener;
                Arrays.sort(next, Comparator.comparingInt((Listener l) -> l.priority).reversed());
                listeners.put(found.eventType, next);
            } catch (IllegalAccessException e) {
                throw new RuntimeException("Cannot access listener " + found.method, e);
            }
        }
        resolved.clear();
    }

    public synchronized boolean isSubscribed(Object object) {
        return subscribed.containsKey(object);
    }

    public synchronized void unsubscribe(Object object) {
        if (subscribed.remove(object) == null) return;
        for (Map.Entry<Class<?>, Listener[]> entry : listeners.entrySet()) {
            Listener[] old = entry.getValue();
            int count = 0;
            for (Listener l : old) if (l.owner != object) count++;
            if (count == old.length) continue;
            Listener[] next = new Listener[count];
            int i = 0;
            for (Listener l : old) if (l.owner != object) next[i++] = l;
            entry.setValue(next);
        }
        resolved.clear();
    }

    public boolean isSubscribed(Object object) {
        return subscribed.containsKey(object);
    }

    public <T> T post(T event) {
        Listener[] array = get(event.getClass());
        for (Listener listener : array) {
            try {
                listener.handle.invoke(event);
            } catch (Throwable t) {
                if (t instanceof RuntimeException re) throw re;
                if (t instanceof Error err) throw err;
                throw new RuntimeException(t);
            }
            if (event instanceof ICancellable c && c.isCancelled()) break;
        }
        return event;
    }

    private Listener[] get(Class<?> type) {
        Listener[] array = resolved.get(type);
        if (array != null) return array;
        synchronized (this) {
            // Listeners of a super type (e.g. TickEvent) also receive sub types (TickEvent.Pre).
            List<Listener> all = new ArrayList<>();
            for (Class<?> c = type; c != null && c != Object.class; c = c.getSuperclass()) {
                Listener[] own = listeners.get(c);
                if (own != null) all.addAll(Arrays.asList(own));
            }
            all.sort(Comparator.comparingInt((Listener l) -> l.priority).reversed());
            array = all.toArray(EMPTY);
            resolved.put(type, array);
            return array;
        }
    }

    private static List<Found> find(Class<?> klass) {
        return FOUND_CACHE.computeIfAbsent(klass, k -> {
            List<Found> out = new ArrayList<>();
            for (Class<?> c = k; c != null && c != Object.class; c = c.getSuperclass()) {
                for (Method method : c.getDeclaredMethods()) {
                    EventHandler handler = method.getAnnotation(EventHandler.class);
                    if (handler == null || method.getParameterCount() != 1) continue;
                    method.setAccessible(true);
                    out.add(new Found(method, method.getParameterTypes()[0], handler.priority()));
                }
            }
            return out;
        });
    }
}
