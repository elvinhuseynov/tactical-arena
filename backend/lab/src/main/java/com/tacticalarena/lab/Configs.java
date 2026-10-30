package com.tacticalarena.lab;

import com.tacticalarena.engine.config.EngineBalanceConfig;

import java.lang.reflect.Constructor;
import java.lang.reflect.RecordComponent;

/**
 * Reads and replaces one coefficient of an {@link EngineBalanceConfig} by path ("choice.shotBias"), keeping every
 * other value and the version string. For lab searches only: a value found this way still has to be written into
 * {@code EngineBalanceConfig.defaults()} by hand, with a version bump (D-072).
 */
final class Configs {
    private Configs() {
    }

    static double get(EngineBalanceConfig config, String path) {
        String[] p = path.split("\\.");
        Object section = component(config, p[0]);
        return ((Number) component(section, p[1])).doubleValue();
    }

    static EngineBalanceConfig with(EngineBalanceConfig config, String path, double value) {
        String[] p = path.split("\\.");
        Object section = component(config, p[0]);
        return (EngineBalanceConfig) replace(config, p[0], replace(section, p[1], value));
    }

    private static Object component(Object record, String name) {
        try {
            for (RecordComponent c : record.getClass().getRecordComponents()) {
                if (c.getName().equals(name)) return c.getAccessor().invoke(record);
            }
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException(e);
        }
        throw new IllegalArgumentException("No component " + name + " in " + record.getClass().getSimpleName());
    }

    private static Object replace(Object record, String name, Object value) {
        try {
            RecordComponent[] cs = record.getClass().getRecordComponents();
            Object[] args = new Object[cs.length];
            Class<?>[] types = new Class<?>[cs.length];
            boolean found = false;
            for (int i = 0; i < cs.length; i++) {
                types[i] = cs[i].getType();
                args[i] = cs[i].getAccessor().invoke(record);
                if (cs[i].getName().equals(name)) {
                    found = true;
                    if (types[i] == int.class) args[i] = (int) Math.round(((Number) value).doubleValue());
                    else if (types[i] == double.class) args[i] = ((Number) value).doubleValue();
                    else args[i] = value;
                }
            }
            if (!found) throw new IllegalArgumentException("No component " + name + " in " + record.getClass().getSimpleName());
            Constructor<?> ctor = record.getClass().getDeclaredConstructor(types);
            return ctor.newInstance(args);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException(e);
        }
    }
}
