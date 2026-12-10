package com.oodesigns.devicecomms.device.sensors;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.oodesigns.devicecomms.device.sensors.profile.ElectricalSignalMode;
import com.oodesigns.devicecomms.device.sensors.profile.SensorChannelProfile;
import com.oodesigns.devicecomms.device.sensors.profile.SensorIdentity;
import com.oodesigns.devicecomms.device.sensors.profile.SensorLocation;
import com.oodesigns.devicecomms.device.sensors.profile.SensorMeasurementRange;
import com.oodesigns.devicecomms.device.sensors.profile.SensorName;
import com.oodesigns.devicecomms.device.sensors.profile.SensorSignalScale;
import com.oodesigns.devicecomms.device.sensors.reading.RoomHumidityPercent;
import com.oodesigns.devicecomms.device.sensors.reading.SensorReading;
import com.oodesigns.devicecomms.device.waveshare.analoginput.AnalogInput8CH;
import com.oodesigns.devicecomms.device.waveshare.analoginput.profile.AnalogInputProfile;
import com.oodesigns.devicecomms.device.waveshare.analoginput.value.AnalogChannelNumber;
import com.oodesigns.devicecomms.device.waveshare.analoginput.value.ModuleRevision;
import com.oodesigns.devicecomms.domain.Response;
import com.oodesigns.devicecomms.testkit.InMemoryAnalogInputChannels;
import com.oodesigns.devicecomms.testkit.InMemoryCommunicationClient;
import org.junit.jupiter.api.Test;

/**
 * Exercises the in-memory client, AnalogInput8CH and HumiditySensor together. Every identity, channel,
 * module revision and raw value here is an arbitrary test fixture, not an installed binding or calibration.
 */
class HumiditySensorInMemoryPathTest {
    private static final AnalogChannelNumber TEST_CHANNEL = new AnalogChannelNumber(1);
    private static final SensorIdentity TEST_IDENTITY =
            new SensorIdentity(new SensorName("test-humidity"), new SensorLocation("test-location"));

    @Test
    void scalesAFakeCurrentReadingThroughTheWholePath() {
        final InMemoryCommunicationClient client = connectedClient();
        InMemoryAnalogInputChannels.seedAll(client, InMemoryAnalogInputChannels.CURRENT_OFFSET_MODE, 12000);

        final Response<SensorReading<RoomHumidityPercent>> result =
                sensor(client, ElectricalSignalMode.CURRENT_4_TO_20).read().join();

        assertEquals(Response.Status.OK, result.status());
        assertEquals(TEST_IDENTITY, result.value().identity());
        assertEquals(new RoomHumidityPercent(50.0), result.value().value());
    }

    @Test
    void zeroMillivoltsIsAValidMinimumReadingNotADisconnect() {
        final InMemoryCommunicationClient client = connectedClient();
        InMemoryAnalogInputChannels.seedAll(client, InMemoryAnalogInputChannels.VOLTAGE_ZERO_BASED_MODE, 0);

        final Response<SensorReading<RoomHumidityPercent>> result =
                sensor(client, ElectricalSignalMode.VOLTAGE_0_TO_10).read().join();

        assertEquals(Response.Status.OK, result.status());
        assertEquals(new RoomHumidityPercent(0.0), result.value().value());
    }

    @Test
    void disconnectedTransportIsReportedAsAFailedResponse() {
        final InMemoryCommunicationClient client = new InMemoryCommunicationClient();
        InMemoryAnalogInputChannels.seedAll(client, InMemoryAnalogInputChannels.CURRENT_OFFSET_MODE, 12000);

        final Response<SensorReading<RoomHumidityPercent>> result =
                sensor(client, ElectricalSignalMode.CURRENT_4_TO_20).read().join();

        assertEquals(Response.Status.EXCEPTION, result.status());
        assertEquals("client is disconnected", result.details());
    }

    @Test
    void unseededChannelPointsAreReportedAsAFailedResponse() {
        final InMemoryCommunicationClient client = connectedClient();

        final Response<SensorReading<RoomHumidityPercent>> result =
                sensor(client, ElectricalSignalMode.CURRENT_4_TO_20).read().join();

        assertEquals(Response.Status.EXCEPTION, result.status());
        assertEquals("point has no in-memory value", result.details());
    }

    @Test
    void readingOutsideTheElectricalRangeIsReportedAsAFailedResponse() {
        final InMemoryCommunicationClient client = connectedClient();
        InMemoryAnalogInputChannels.seedAll(client, InMemoryAnalogInputChannels.CURRENT_OFFSET_MODE, 3999);

        final Response<SensorReading<RoomHumidityPercent>> result =
                sensor(client, ElectricalSignalMode.CURRENT_4_TO_20).read().join();

        assertEquals(Response.Status.EXCEPTION, result.status());
        assertEquals("channel 1: 4-20 mA input is below its minimum value", result.details());
    }

    @Test
    void channelModeThatDiffersFromTheProfileIsReportedAsAFailedResponse() {
        final InMemoryCommunicationClient client = connectedClient();
        InMemoryAnalogInputChannels.seedAll(client, InMemoryAnalogInputChannels.VOLTAGE_ZERO_BASED_MODE, 2500);

        final Response<SensorReading<RoomHumidityPercent>> result =
                sensor(client, ElectricalSignalMode.CURRENT_4_TO_20).read().join();

        assertEquals(Response.Status.EXCEPTION, result.status());
        assertEquals("analog channel is configured for a different electrical range", result.details());
    }

    private static InMemoryCommunicationClient connectedClient() {
        final InMemoryCommunicationClient client = new InMemoryCommunicationClient();
        client.connect().join();
        return client;
    }

    private static HumiditySensor sensor(final InMemoryCommunicationClient client,
                                         final ElectricalSignalMode electricalMode) {
        final AnalogInput8CH reader = new AnalogInput8CH(client, new AnalogInputProfile(ModuleRevision.A));
        final SensorChannelProfile profile = new SensorChannelProfile(TEST_IDENTITY, TEST_CHANNEL,
                new SensorSignalScale(electricalMode, new SensorMeasurementRange(0, 100)));
        return new HumiditySensor(reader, profile);
    }
}
