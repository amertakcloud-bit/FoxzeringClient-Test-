package com.foxzeringc.client.module;

import com.foxzeringc.client.compat.Keys;
import com.mojang.blaze3d.platform.InputConstants;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.function.Consumer;

public abstract class Setting<T> {

    private final String id;
    private final String name;
    private final String description;
    private final T defaultValue;
    private T value;
    private final List<Consumer<T>> listeners = new ArrayList<>(2);

    protected Setting(String id, String name, String description, T defaultValue) {
        this.id = Objects.requireNonNull(id, "Setting id must not be null");
        this.name = Objects.requireNonNull(name, "Setting name must not be null");
        this.description = description != null ? description : "";
        this.defaultValue = Objects.requireNonNull(defaultValue, "Default value must not be null");
        this.value = defaultValue;
    }

    public String getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public String getDescription() {
        return description;
    }

    public T getDefaultValue() {
        return defaultValue;
    }

    public T getValue() {
        return value;
    }

    public void setValue(T newValue) {
        T coerced = coerce(Objects.requireNonNull(newValue, "Setting value must not be null"));
        if (!Objects.equals(this.value, coerced)) {
            this.value = coerced;
            notifyListeners(coerced);
        }
    }

    public void reset() {
        setValue(defaultValue);
    }

    public Setting<T> onChange(Consumer<T> listener) {
        if (listener != null) {
            listeners.add(listener);
        }
        return this;
    }

    protected T coerce(T candidate) {
        return candidate;
    }

    private void notifyListeners(T newValue) {
        for (int i = 0; i < listeners.size(); i++) {
            listeners.get(i).accept(newValue);
        }
    }

    public static BoolSetting bool(String id, String name, String description, boolean defaultValue) {
        return new BoolSetting(id, name, description, defaultValue);
    }

    public static IntSetting ofInt(String id, String name, String description, int defaultValue, int min, int max, int step) {
        return new IntSetting(id, name, description, defaultValue, min, max, step);
    }

    public static DoubleSetting ofDouble(String id, String name, String description, double defaultValue, double min, double max, double step) {
        return new DoubleSetting(id, name, description, defaultValue, min, max, step);
    }

    public static <E extends Enum<E>> EnumSetting<E> ofEnum(String id, String name, String description, E defaultValue) {
        return new EnumSetting<>(id, name, description, defaultValue);
    }

    public static ColorSetting color(String id, String name, String description, int defaultArgb) {
        return new ColorSetting(id, name, description, defaultArgb);
    }

    public static KeybindSetting keybind(String id, String name, String description, int defaultKeyCode) {
        return new KeybindSetting(id, name, description, defaultKeyCode);
    }

    public static final class BoolSetting extends Setting<Boolean> {
        public BoolSetting(String id, String name, String description, boolean defaultValue) {
            super(id, name, description, defaultValue);
        }

        public void toggle() {
            setValue(!getValue());
        }
    }

    public static final class IntSetting extends Setting<Integer> {
        private final int min;
        private final int max;
        private final int step;

        public IntSetting(String id, String name, String description, int defaultValue, int min, int max, int step) {
            super(id, name, description, Math.max(min, Math.min(max, defaultValue)));
            if (min > max) {
                throw new IllegalArgumentException("min must be <= max");
            }
            if (step <= 0) {
                throw new IllegalArgumentException("step must be > 0");
            }
            this.min = min;
            this.max = max;
            this.step = step;
        }

        public int getMin() {
            return min;
        }

        public int getMax() {
            return max;
        }

        public int getStep() {
            return step;
        }

        @Override
        protected Integer coerce(Integer candidate) {
            int clamped = Math.max(min, Math.min(max, candidate));
            if (step > 1) {
                int offset = clamped - min;
                int snapped = min + Math.round((float) offset / step) * step;
                clamped = Math.max(min, Math.min(max, snapped));
            }
            return clamped;
        }
    }

    public static final class DoubleSetting extends Setting<Double> {
        private final double min;
        private final double max;
        private final double step;

        public DoubleSetting(String id, String name, String description, double defaultValue, double min, double max, double step) {
            super(id, name, description, Math.max(min, Math.min(max, defaultValue)));
            if (min > max) {
                throw new IllegalArgumentException("min must be <= max");
            }
            if (step <= 0.0) {
                throw new IllegalArgumentException("step must be > 0");
            }
            this.min = min;
            this.max = max;
            this.step = step;
        }

        public double getMin() {
            return min;
        }

        public double getMax() {
            return max;
        }

        public double getStep() {
            return step;
        }

        @Override
        protected Double coerce(Double candidate) {
            double clamped = Math.max(min, Math.min(max, candidate));
            double steps = Math.round((clamped - min) / step);
            double snapped = min + steps * step;
            return Math.max(min, Math.min(max, snapped));
        }
    }

    public static final class EnumSetting<E extends Enum<E>> extends Setting<E> {
        private final Class<E> enumClass;
        private final E[] constants;

        public EnumSetting(String id, String name, String description, E defaultValue) {
            super(id, name, description, defaultValue);
            this.enumClass = defaultValue.getDeclaringClass();
            this.constants = enumClass.getEnumConstants();
        }

        public Class<E> getEnumClass() {
            return enumClass;
        }

        public E[] getConstants() {
            return constants.clone();
        }

        public void cycle() {
            int nextIndex = (getValue().ordinal() + 1) % constants.length;
            setValue(constants[nextIndex]);
        }

        public boolean setFromName(String enumName) {
            if (enumName == null) {
                return false;
            }
            for (E constant : constants) {
                if (constant.name().equalsIgnoreCase(enumName)) {
                    setValue(constant);
                    return true;
                }
            }
            return false;
        }
    }

    public static final class ColorSetting extends Setting<Integer> {
        public ColorSetting(String id, String name, String description, int defaultArgb) {
            super(id, name, description, defaultArgb);
        }

        public int getAlpha() {
            return (getValue() >>> 24) & 0xFF;
        }

        public int getRed() {
            return (getValue() >>> 16) & 0xFF;
        }

        public int getGreen() {
            return (getValue() >>> 8) & 0xFF;
        }

        public int getBlue() {
            return getValue() & 0xFF;
        }
    }

    public static final class KeybindSetting extends Setting<Integer> {
        public KeybindSetting(String id, String name, String description, int defaultKeyCode) {
            super(id, name, description, defaultKeyCode);
        }

        public boolean isBound() {
            return getValue() != InputConstants.UNKNOWN.getValue();
        }

        public void unbind() {
            setValue(InputConstants.UNKNOWN.getValue());
        }

        public String getKeyName() {
            int key = getValue();
            if (key == InputConstants.UNKNOWN.getValue()) {
                return "None";
            }
            return switch (key) {
                case Keys.KEY_RIGHT_SHIFT -> "RSHIFT";
                case Keys.KEY_LEFT_SHIFT -> "LSHIFT";
                case Keys.KEY_RIGHT_CONTROL -> "RCTRL";
                case Keys.KEY_LEFT_CONTROL -> "LCTRL";
                case Keys.KEY_RIGHT_ALT -> "RALT";
                case Keys.KEY_LEFT_ALT -> "LALT";
                case Keys.KEY_SPACE -> "SPACE";
                case Keys.KEY_TAB -> "TAB";
                case Keys.KEY_ENTER -> "ENTER";
                case Keys.KEY_ESCAPE -> "ESC";
                default -> InputConstants.Type.KEYBOARD.getOrCreate(key).getDisplayName().getString().toUpperCase();
            };
        }
    }
}
