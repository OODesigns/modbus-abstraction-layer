package com.oodesigns.devicecomms.device.sensors.profile;

import com.oodesigns.devicecomms.device.sensors.input.AnalogInputMode;
import com.oodesigns.devicecomms.device.sensors.input.AnalogInputReading;
import com.oodesigns.devicecomms.domain.Response;

public final class ElectricalSignalMode {
    public static final ElectricalSignalMode VOLTAGE_0_TO_10 =
            new ElectricalSignalMode(AnalogInputMode.VOLTAGE_ZERO_BASED, 0, 10000);
    public static final ElectricalSignalMode CURRENT_4_TO_20 =
            new ElectricalSignalMode(AnalogInputMode.CURRENT_OFFSET, 4000, 20000);

    private final AnalogInputMode channelRangeMode;
    private final RawSignalRange rawRange;

    private ElectricalSignalMode(final AnalogInputMode channelRangeMode,
                                 final int rawMinimum, final int rawMaximum) {
        this.channelRangeMode = channelRangeMode;
        rawRange = new RawSignalRange(rawMinimum, rawMaximum);
    }

    Response<RawSignalValue> read(final AnalogInputReading reading) {
        if (reading.mode() != channelRangeMode) {
            return Response.failure("analog channel is configured for a different electrical range");
        }
        final int rawValue = reading.value();
        if (rawValue < rawRange.minimum() || rawValue > rawRange.maximum()) {
            return Response.failure("analog reading is outside the configured electrical range");
        }
        return Response.success(new RawSignalValue(rawValue));
    }

    RawSignalRange rawRange() {
        return rawRange;
    }
}
