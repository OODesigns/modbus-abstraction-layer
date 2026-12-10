package com.oodesigns.devicecomms.device.sensors.input;

public final class AnalogInputMode {
    public static final AnalogInputMode VOLTAGE_ZERO_BASED = new AnalogInputMode();
    public static final AnalogInputMode VOLTAGE_OFFSET = new AnalogInputMode();
    public static final AnalogInputMode CURRENT_ZERO_BASED = new AnalogInputMode();
    public static final AnalogInputMode CURRENT_OFFSET = new AnalogInputMode();
    public static final AnalogInputMode UNSCALED_CODE = new AnalogInputMode();

    private AnalogInputMode() {
    }
}
