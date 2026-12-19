package com.ecarx.xui.adaptapi.car;

import android.content.Context;

import com.ecarx.xui.adaptapi.FunctionStatus;
import com.ecarx.xui.adaptapi.car.base.ICarFunction;
import com.ecarx.xui.adaptapi.car.sensor.ISensor;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Test double of {@code Car}: a car whose values, failures and watchers tests control. */
public final class Car implements ICar, ICarFunction, ISensor {
    public static Car instance;
    public static RuntimeException createError;
    public static int creations;

    /** Values by {@code id@zone}; the zoneless calls use zone {@code "g"}. */
    public final Map<String, Number> values = new HashMap<>();
    public final List<String> sets = new ArrayList<>();
    public final Map<Integer, IFunctionValueWatcher> watchers = new HashMap<>();
    public final Map<Integer, ISensorListener> listeners = new HashMap<>();
    public final Map<Integer, Float> sensors = new HashMap<>();
    public boolean down;
    public final Map<Integer, FunctionStatus> support = new HashMap<>();
    public final Map<String, FunctionStatus> zonedSupport = new HashMap<>();
    public int rejectedFunction;
    public int supportQueries;
    public int zonelessCalls;

    private static String zoneKey(int zone) {
        return zone == Integer.MIN_VALUE ? "g" : String.valueOf(zone);
    }

    @Override
    public FunctionStatus isFunctionSupported(int function, int zone) {
        if (down) {
            throw new IllegalStateException("car service is down");
        }
        supportQueries++;
        return zonedSupport.get(function + "@" + zone);
    }

    @Override
    public FunctionStatus isFunctionSupported(int function) {
        if (down) {
            throw new IllegalStateException("car service is down");
        }
        supportQueries++;
        return support.get(function);
    }

    public static ICar create(Context context) {
        creations++;
        if (createError != null) {
            throw createError;
        }
        return instance;
    }

    @Override
    public ICarFunction getICarFunction() {
        return this;
    }

    @Override
    public ISensor getSensorManager() {
        return this;
    }

    private Number value(int function, String zone) {
        if (down) {
            throw new IllegalStateException("car service is down");
        }
        Number value = values.get(function + "@" + zone);
        if (value == null) {
            throw new UnsupportedOperationException("no " + function);
        }
        return value;
    }

    @Override
    public float getCustomizeFunctionValue(int function) {
        zonelessCalls++;
        return value(function, "g").floatValue();
    }

    @Override
    public float getCustomizeFunctionValue(int function, int zone) {
        return value(function, zoneKey(zone)).floatValue();
    }

    @Override
    public int getFunctionValue(int function) {
        zonelessCalls++;
        return value(function, "g").intValue();
    }

    @Override
    public int getFunctionValue(int function, int zone) {
        return value(function, zoneKey(zone)).intValue();
    }

    @Override
    public boolean registerFunctionValueWatcher(int function, IFunctionValueWatcher watcher) {
        watchers.put(function, watcher);
        return true;
    }

    @Override
    public boolean setCustomizeFunctionValue(int function, float value) {
        zonelessCalls++;
        if (down) {
            throw new IllegalStateException("car service is down");
        }
        sets.add(function + "@g=" + value);
        return function != rejectedFunction;
    }

    @Override
    public boolean setCustomizeFunctionValue(int function, int zone, float value) {
        if (down) {
            throw new IllegalStateException("car service is down");
        }
        sets.add(function + "@" + zoneKey(zone) + "=" + value);
        return function != rejectedFunction;
    }

    @Override
    public boolean setFunctionValue(int function, int value) {
        zonelessCalls++;
        if (down) {
            throw new IllegalStateException("car service is down");
        }
        sets.add(function + "@g=" + value);
        return function != rejectedFunction;
    }

    @Override
    public boolean setFunctionValue(int function, int zone, int value) {
        if (down) {
            throw new IllegalStateException("car service is down");
        }
        sets.add(function + "@" + zoneKey(zone) + "=" + value);
        return function != rejectedFunction;
    }

    @Override
    public boolean unregisterFunctionValueWatcher(IFunctionValueWatcher watcher) {
        watchers.values().removeIf(each -> each == watcher);
        return true;
    }

    @Override
    public float getSensorLatestValue(int sensor) {
        if (down) {
            throw new IllegalStateException("car service is down");
        }
        return sensors.getOrDefault(sensor, Float.NaN);
    }

    @Override
    public boolean registerListener(ISensorListener listener, int sensor) {
        listeners.put(sensor, listener);
        return true;
    }

    @Override
    public void unregisterListener(ISensorListener listener) {
        listeners.values().removeIf(each -> each == listener);
    }
}
