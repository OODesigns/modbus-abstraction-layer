package com.oodesigns.devicecomms.device.sensors.input;

import java.util.Objects;

/**
 * One analogue input channel value in the unit implied by its mode: millivolts, microamps or an unscaled code.
 */
public record AnalogInputReading(AnalogInputMode mode, int value) {
    public AnalogInputReading {
        Objects.requireNonNull(mode, "mode");
    }
}
