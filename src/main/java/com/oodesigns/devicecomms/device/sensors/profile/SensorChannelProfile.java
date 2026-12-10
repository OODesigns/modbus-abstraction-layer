package com.oodesigns.devicecomms.device.sensors.profile;

import com.oodesigns.devicecomms.device.sensors.input.AnalogInputChannel;
import java.util.Objects;

public record SensorChannelProfile(SensorIdentity identity,
                                   AnalogInputChannel channel,
                                   SensorSignalScale scale) {
    public SensorChannelProfile {
        Objects.requireNonNull(identity, "identity");
        Objects.requireNonNull(channel, "channel");
        Objects.requireNonNull(scale, "scale");
    }
}