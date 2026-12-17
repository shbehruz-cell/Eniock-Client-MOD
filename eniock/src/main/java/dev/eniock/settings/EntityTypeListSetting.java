/*
 * This file is part of Eniock (https://github.com/shbehruz-cell/Eniock-Client-MOD).
 * Licensed under the GNU General Public License v3.0 or later.
 * The builder API mirrors Meteor Client's settings so modules ported from it keep working.
 */

package dev.eniock.settings;

import net.minecraft.world.entity.EntityTypes;
import dev.eniock.utils.entity.EntityUtils;
import it.unimi.dsi.fastutil.objects.ObjectOpenHashSet;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Consumer;
import java.util.function.Predicate;

public class EntityTypeListSetting extends RegistryListSetting<EntityType<?>, Set<EntityType<?>>> {
    /** Groups shown in the target picker (Uzbek titles). */
    public enum Group {
        PLAYERS("O'yinchilar"),
        MONSTERS("Yirtqich mob'lar"),
        ANIMALS("Hayvonlar"),
        WATER("Suv mob'lari"),
        AMBIENT("Ko'rshapalaklar va boshqalar"),
        MISC("Boshqa");

        public final String title;

        Group(String title) {
            this.title = title;
        }

        public static Group of(EntityType<?> type) {
            if (type == EntityTypes.PLAYER) return PLAYERS;
            MobCategory c = type.getCategory();
            return switch (c) {
                case MONSTER -> MONSTERS;
                case CREATURE -> ANIMALS;
                case WATER_AMBIENT, WATER_CREATURE, UNDERGROUND_WATER_CREATURE, AXOLOTLS -> WATER;
                case AMBIENT -> AMBIENT;
                default -> MISC;
            };
        }
    }

    private Map<Group, List<EntityType<?>>> grouped;

    private EntityTypeListSetting(String name, String description, Set<EntityType<?>> defaultValue, Consumer<Set<EntityType<?>>> onChanged, Consumer<Setting<Set<EntityType<?>>>> onModuleActivated, IVisible visible, Predicate<EntityType<?>> filter) {
        super(name, description, defaultValue, onChanged, onModuleActivated, visible, filter, ObjectOpenHashSet::new);
    }

    @Override
    public Registry<EntityType<?>> registry() {
        return BuiltInRegistries.ENTITY_TYPE;
    }

    public Map<Group, List<EntityType<?>>> grouped() {
        if (grouped == null) {
            grouped = new LinkedHashMap<>();
            for (Group g : Group.values()) grouped.put(g, new ArrayList<>());
            for (EntityType<?> t : allValues()) grouped.get(Group.of(t)).add(t);
            grouped.values().removeIf(List::isEmpty);
        }
        return grouped;
    }

    public static class Builder extends SettingBuilder<Builder, Set<EntityType<?>>, EntityTypeListSetting> {
        private Predicate<EntityType<?>> filter;

        public Builder() {
            super(new ObjectOpenHashSet<>(0));
        }

        public Builder defaultValue(EntityType<?>... defaults) {
            return defaultValue(defaults != null ? new ObjectOpenHashSet<>(defaults) : new ObjectOpenHashSet<>(0));
        }

        public Builder onlyAttackable() {
            filter = EntityUtils::isAttackable;
            return this;
        }

        public Builder filter(Predicate<EntityType<?>> filter) {
            this.filter = filter;
            return this;
        }

        @Override
        public EntityTypeListSetting build() {
            return new EntityTypeListSetting(name, description, defaultValue, onChanged, onModuleActivated, visible, filter);
        }
    }
}
