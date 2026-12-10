package com.oodesigns.devicecomms.testkit;

import com.oodesigns.devicecomms.adapter.modbus.HoldingRegisterPoint;
import com.oodesigns.devicecomms.adapter.modbus.InputRegisterPoint;
import com.oodesigns.devicecomms.domain.value.StartAddress;

/**
 * Seeds the eight Waveshare analog input points that AnalogInput8CH reads, using fake values only.
 */
public final class InMemoryAnalogInputChannels {
    public static final int VOLTAGE_ZERO_BASED_MODE = 0;
    public static final int VOLTAGE_OFFSET_MODE = 1;
    public static final int CURRENT_OFFSET_MODE = 3;
    public static final int UNSUPPORTED_MODE = 5;

    private static final int CHANNEL_COUNT = 8;
    private static final int RANGE_REGISTER_BASE = 0x1000;

    private InMemoryAnalogInputChannels() {
    }

    public static InMemoryCommunicationClient seedAll(final InMemoryCommunicationClient client,
                                                      final int modeCode, final int rawValue) {
        for (int channelIndex = 0; channelIndex < CHANNEL_COUNT; channelIndex++) {
            client.seed(new InputRegisterPoint(new StartAddress(channelIndex)), rawValue);
            client.seed(new HoldingRegisterPoint(new StartAddress(RANGE_REGISTER_BASE + channelIndex)), modeCode);
        }
        return client;
    }
}
