package com.oodesigns.devicecomms.device.sensors.input;

public record AnalogInputChannel(int value) {
    public AnalogInputChannel {
        if (value < 1) {
            throw new IllegalArgumentException("analog input channel must be positive");
        }
    }
}
