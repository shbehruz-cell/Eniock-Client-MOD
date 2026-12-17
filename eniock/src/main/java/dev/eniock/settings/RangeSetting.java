/*
 * This file is part of Eniock (https://github.com/shbehruz-cell/Eniock-Client-MOD).
 * Licensed under the GNU General Public License v3.0 or later.
 * The builder API mirrors Meteor Client's settings so modules ported from it keep working.
 */

package dev.eniock.settings;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;

import java.util.function.Consumer;

/** A min–max pair, drawn as a slider with two knobs (e.g. CPS 10 – 14). */
public class RangeSetting extends Setting<double[]> {
    public final double min, max;
    public final int decimalPlaces;

    private RangeSetting(String name, String description, double[] defaultValue, Consumer<double[]> onChanged, Consumer<Setting<double[]>> onModuleActivated, IVisible visible, double min, double max, int decimalPlaces) {
        super(name, description, defaultValue, onChanged, onModuleActivated, visible);
        this.min = min;
        this.max = max;
        this.decimalPlaces = decimalPlaces;
    }

    @Override
    protected void resetImpl() {
        value = defaultValue.clone();
    }

    public double getMin() {
        return value[0];
    }

    public double getMax() {
        return value[1];
    }

    /** A random value inside the range. */
    public double random() {
        return value[0] + (value[1] - value[0]) * Math.random();
    }

    public void setLow(double v) {
        value[0] = Math.max(min, Math.min(v, value[1]));
        onChanged();
    }

    public void setHigh(double v) {
        value[1] = Math.min(max, Math.max(v, value[0]));
        onChanged();
    }

    @Override
    public boolean wasChanged() {
        return value[0] != defaultValue[0] || value[1] != defaultValue[1];
    }

    @Override
    public String display() {
        return DoubleSetting.format(value[0], decimalPlaces) + " – " + DoubleSetting.format(value[1], decimalPlaces);
    }

    @Override
    public JsonElement toJson() {
        JsonArray a = new JsonArray();
        a.add(value[0]);
        a.add(value[1]);
        return a;
    }

    @Override
    public void fromJson(JsonElement json) {
        JsonArray a = json.getAsJsonArray();
        double lo = Math.max(min, a.get(0).getAsDouble());
        double hi = Math.min(max, a.get(1).getAsDouble());
        if (lo <= hi) {
            value = new double[]{lo, hi};
            onChanged();
        }
    }

    public static class Builder extends SettingBuilder<Builder, double[], RangeSetting> {
        private double min = 0, max = 10;
        private int decimalPlaces = 1;

        public Builder() {
            super(new double[]{0, 1});
        }

        public Builder defaultValue(double low, double high) {
            this.defaultValue = new double[]{low, high};
            return this;
        }

        public Builder range(double min, double max) {
            this.min = min;
            this.max = max;
            return this;
        }

        public Builder decimalPlaces(int decimalPlaces) {
            this.decimalPlaces = decimalPlaces;
            return this;
        }

        @Override
        public RangeSetting build() {
            return new RangeSetting(name, description, defaultValue, onChanged, onModuleActivated, visible, min, max, decimalPlaces);
        }
    }
}
