package com.oodesigns.devicecomms.device.waveshare.analoginput;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import com.oodesigns.devicecomms.device.sensors.HumiditySensor;
import com.oodesigns.devicecomms.device.sensors.input.AnalogInputChannel;
import com.oodesigns.devicecomms.device.sensors.profile.ElectricalSignalMode;
import com.oodesigns.devicecomms.device.sensors.profile.SensorChannelProfile;
import com.oodesigns.devicecomms.device.sensors.profile.SensorIdentity;
import com.oodesigns.devicecomms.device.sensors.profile.SensorLocation;
import com.oodesigns.devicecomms.device.sensors.profile.SensorMeasurementRange;
import com.oodesigns.devicecomms.device.sensors.profile.SensorName;
import com.oodesigns.devicecomms.device.sensors.profile.SensorSignalScale;
import com.oodesigns.devicecomms.device.waveshare.analoginput.profile.AnalogInputProfile;
import com.oodesigns.devicecomms.device.waveshare.analoginput.value.ModuleRevision;
import com.oodesigns.devicecomms.domain.Response;
import com.oodesigns.devicecomms.testkit.InMemoryCommunicationClient;
import org.junit.jupiter.api.Test;

class AnalogInput8CHChannelSupportTest {
    private final AnalogInput8CH adapter =
            new AnalogInput8CH(new InMemoryCommunicationClient(), new AnalogInputProfile(ModuleRevision.A));

    @Test
    void supportsChannelsOneThroughEight() {
        assertEquals(Response.success(new AnalogInputChannel(1)), adapter.supportedChannel(new AnalogInputChannel(1)));
        assertEquals(Response.success(new AnalogInputChannel(8)), adapter.supportedChannel(new AnalogInputChannel(8)));
    }

    @Test
    void rejectsChannelsAboveEightWithTheBoardChannelMessage() {
        final Response<AnalogInputChannel> result = adapter.supportedChannel(new AnalogInputChannel(9));

        assertEquals(Response.Status.EXCEPTION, result.status());
        assertEquals("analog channel number must be from 1 to 8", result.details());
    }

    @Test
    void sensorWiredToTheBoardFailsWhenBuiltWithAChannelAboveEight() {
        final SensorChannelProfile profile = new SensorChannelProfile(
                new SensorIdentity(new SensorName("test-humidity"), new SensorLocation("test-location")),
                new AnalogInputChannel(9),
                new SensorSignalScale(ElectricalSignalMode.CURRENT_4_TO_20, new SensorMeasurementRange(0, 100)));

        final IllegalArgumentException failure =
                assertThrows(IllegalArgumentException.class, () -> new HumiditySensor(adapter, profile));

        assertEquals("analog channel number must be from 1 to 8", failure.getMessage());
    }
}
