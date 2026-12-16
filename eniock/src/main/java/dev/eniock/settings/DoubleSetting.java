/*
 * This file is part of Eniock (https://github.com/shbehruz-cell/Eniock-Client-MOD).
 * Licensed under the GNU General Public License v3.0 or later.
 * The builder API mirrors Meteor Client's settings so modules ported from it keep working.
 */

package dev.eniock.settings;

import com.google.gson.JsonElement;
import com.google.gson.JsonPrimitive;

import java.util.function.Consumer;

public class DoubleSetting extends Setting<Double> {
    public final double min, max;
    public final double sliderMin, sliderMax;
    public final int decimalPlaces;
    public final boolean noSlider;

    private DoubleSetting(String name, String description, Double defaultValue, Consumer<Double> onChanged, Consumer<Setting<Double>> onModuleActivated, IVisible visible, double min, double max, double sliderMin, double sliderMax, int decimalPlaces, boolean noSlider) {
        super(name, description, defaultValue, onChanged, onModuleActivated, visible);
        this.min = min;
        this.max = max;
        this.sliderMin = sliderMin;
        this.sliderMax = sliderMax;
        this.decimalPlaces = decimalPlaces;
        this.noSlider = noSlider;
    }

    @Override
    protected boolean isValueValid(Double value) {
        return value >= min && value <= max;
    }

    @Override
    public String display() {
        return format(get(), decimalPlaces);
    }

    public static String format(double v, int decimals) {
        String s = String.format(java.util.Locale.ROOT, "%." + Math.max(0, Math.min(decimals, 3)) + "f", v);
        if (s.contains(".")) {
            s = s.replaceAll("0+$", "");
            if (s.endsWith(".")) s = s.substring(0, s.length() - 1);
        }
        return s;
    }

    @Override
    public JsonElement toJson() {
        return new JsonPrimitive(get());
    }

    @Override
    public void fromJson(JsonElement json) {
        double v = json.getAsDouble();
        if (isValueValid(v)) {
            value = v;
            onChanged();
        }
    }

    public static class Builder extends SettingBuilder<Builder, Double, DoubleSetting> {
        private double min = Double.NEGATIVE_INFINITY, max = Double.POSITIVE_INFINITY;
        private double sliderMin = 0, sliderMax = 10;
        private int decimalPlaces = 2;
        private boolean noSlider = false;

        public Builder() {
            super(0D);
        }

        public Builder defaultValue(double value) {
            this.defaultValue = value;
            return this;
        }

        public Builder min(double min) {
            this.min = min;
            return this;
        }

        public Builder max(double max) {
            this.max = max;
            return this;
        }

        public Builder range(double min, double max) {
            this.min = Math.min(min, max);
            this.max = Math.max(min, max);
            return this;
        }

        public Builder sliderMin(double min) {
            this.sliderMin = min;
            return this;
        }

        public Builder sliderMax(double max) {
            this.sliderMax = max;
            return this;
        }

        public Builder sliderRange(double min, double max) {
            this.sliderMin = min;
            this.sliderMax = max;
            return this;
        }

        public Builder decimalPlaces(int decimalPlaces) {
            this.decimalPlaces = decimalPlaces;
            return this;
        }

        public Builder onSliderRelease() {
            return this;
        }

        public Builder noSlider() {
            this.noSlider = true;
            return this;
        }

        @Override
        public DoubleSetting build() {
            double sMin = Math.max(sliderMin, min);
            double sMax = Math.min(sliderMax, max);
            if (sMax <= sMin) sMax = sMin + 1;
            return new DoubleSetting(name, description, defaultValue, onChanged, onModuleActivated, visible, min, max, sMin, sMax, decimalPlaces, noSlider);
        }
    }
}
