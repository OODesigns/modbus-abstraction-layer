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
import com.oodesigns.devicecomms.device.waveshare.analoginput.reading.AnalogInputSnapshot;
import com.oodesigns.devicecomms.device.waveshare.analoginput.value.AnalogInputRangeMode;
import com.oodesigns.devicecomms.device.waveshare.analoginput.value.VoltageMillivolts;
import com.oodesigns.devicecomms.device.waveshare.analoginput.value.AnalogChannelNumber;
import com.oodesigns.devicecomms.device.waveshare.analoginput.value.ModuleRevision;
import com.oodesigns.devicecomms.domain.Response;
import com.oodesigns.devicecomms.domain.communication.CommunicationClient;
import com.oodesigns.devicecomms.testkit.FailingCommunicationClient;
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

    @Test
    void revisionBOffsetVoltageAcceptsItsRangeBoundaries() {
        final InMemoryCommunicationClient minimumClient = connectedClient();
        InMemoryAnalogInputChannels.seedAll(minimumClient, InMemoryAnalogInputChannels.VOLTAGE_OFFSET_MODE, 2000);
        final InMemoryCommunicationClient maximumClient = connectedClient();
        InMemoryAnalogInputChannels.seedAll(maximumClient, InMemoryAnalogInputChannels.VOLTAGE_OFFSET_MODE, 10000);

        final Response<AnalogInputSnapshot> minimum = revisionBReader(minimumClient).readChannels().join();
        final Response<AnalogInputSnapshot> maximum = revisionBReader(maximumClient).readChannels().join();

        assertEquals(Response.Status.OK, minimum.status());
        assertEquals(AnalogInputRangeMode.VOLTAGE_OFFSET, minimum.value().channels().getFirst().rangeMode());
        assertEquals(new VoltageMillivolts(2000), minimum.value().channels().getFirst().measurement());
        assertEquals(Response.Status.OK, maximum.status());
        assertEquals(new VoltageMillivolts(10000), maximum.value().channels().getFirst().measurement());
    }

    @Test
    void revisionBOffsetVoltageRejectsValuesOutsideItsRange() {
        final InMemoryCommunicationClient belowClient = connectedClient();
        InMemoryAnalogInputChannels.seedAll(belowClient, InMemoryAnalogInputChannels.VOLTAGE_OFFSET_MODE, 1999);
        final InMemoryCommunicationClient aboveClient = connectedClient();
        InMemoryAnalogInputChannels.seedAll(aboveClient, InMemoryAnalogInputChannels.VOLTAGE_OFFSET_MODE, 10001);

        final Response<AnalogInputSnapshot> below = revisionBReader(belowClient).readChannels().join();
        final Response<AnalogInputSnapshot> above = revisionBReader(aboveClient).readChannels().join();

        assertEquals(Response.Status.EXCEPTION, below.status());
        assertEquals("channel 1: voltage value is outside the configured channel range", below.details());
        assertEquals(Response.Status.EXCEPTION, above.status());
        assertEquals("channel 1: voltage reading must be between 0 and 10000 mV", above.details());
    }

    @Test
    void revisionBOffsetVoltageChannelIsRejectedByAZeroBasedHumidityProfile() {
        final InMemoryCommunicationClient client = connectedClient();
        InMemoryAnalogInputChannels.seedAll(client, InMemoryAnalogInputChannels.VOLTAGE_OFFSET_MODE, 6000);
        final HumiditySensor sensor = new HumiditySensor(revisionBReader(client),
                profile(ElectricalSignalMode.VOLTAGE_0_TO_10));

        final Response<SensorReading<RoomHumidityPercent>> result = sensor.read().join();

        assertEquals(Response.Status.EXCEPTION, result.status());
        assertEquals("analog channel is configured for a different electrical range", result.details());
    }

    @Test
    void unsupportedRangeCodeIsReportedWithItsCode() {
        final InMemoryCommunicationClient client = connectedClient();
        InMemoryAnalogInputChannels.seedAll(client, InMemoryAnalogInputChannels.UNSUPPORTED_MODE, 2500);

        final Response<SensorReading<RoomHumidityPercent>> result =
                sensor(client, ElectricalSignalMode.VOLTAGE_0_TO_10).read().join();

        assertEquals(Response.Status.EXCEPTION, result.status());
        assertEquals("unsupported Waveshare channel range code: 5", result.details());
    }

    @Test
    void exceptionThrownByTheClientIsReportedWithItsMessage() {
        final FailingCommunicationClient client =
                FailingCommunicationClient.throwingOnRead(new IllegalStateException("fake transport fault"));

        final Response<SensorReading<RoomHumidityPercent>> result =
                sensor(client, ElectricalSignalMode.CURRENT_4_TO_20).read().join();

        assertEquals(Response.Status.EXCEPTION, result.status());
        assertEquals("fake transport fault", result.details());
    }

    @Test
    void exceptionallyCompletedClientReadIsReportedWithItsMessage() {
        final FailingCommunicationClient client =
                FailingCommunicationClient.failingFutureOnRead(new IllegalStateException("fake async fault"));

        final Response<SensorReading<RoomHumidityPercent>> result =
                sensor(client, ElectricalSignalMode.CURRENT_4_TO_20).read().join();

        assertEquals(Response.Status.EXCEPTION, result.status());
        assertEquals("fake async fault", result.details());
    }

    @Test
    void clientExceptionWithoutAMessageFallsBackToTheReaderFailure() {
        final FailingCommunicationClient client =
                FailingCommunicationClient.throwingOnRead(new IllegalStateException());

        final Response<SensorReading<RoomHumidityPercent>> result =
                sensor(client, ElectricalSignalMode.CURRENT_4_TO_20).read().join();

        assertEquals(Response.Status.EXCEPTION, result.status());
        assertEquals("eight-channel input read failed", result.details());
    }

    @Test
    void revisionAOffsetVoltageAcceptsItsRangeBoundaries() {
        final InMemoryCommunicationClient minimumClient = connectedClient();
        InMemoryAnalogInputChannels.seedAll(minimumClient, InMemoryAnalogInputChannels.VOLTAGE_OFFSET_MODE, 1000);
        final InMemoryCommunicationClient maximumClient = connectedClient();
        InMemoryAnalogInputChannels.seedAll(maximumClient, InMemoryAnalogInputChannels.VOLTAGE_OFFSET_MODE, 5000);

        final Response<AnalogInputSnapshot> minimum = revisionAReader(minimumClient).readChannels().join();
        final Response<AnalogInputSnapshot> maximum = revisionAReader(maximumClient).readChannels().join();

        assertEquals(Response.Status.OK, minimum.status());
        assertEquals(AnalogInputRangeMode.VOLTAGE_OFFSET, minimum.value().channels().getFirst().rangeMode());
        assertEquals(new VoltageMillivolts(1000), minimum.value().channels().getFirst().measurement());
        assertEquals(Response.Status.OK, maximum.status());
        assertEquals(new VoltageMillivolts(5000), maximum.value().channels().getFirst().measurement());
    }

    @Test
    void revisionAOffsetVoltageRejectsValuesOutsideItsRange() {
        final InMemoryCommunicationClient belowClient = connectedClient();
        InMemoryAnalogInputChannels.seedAll(belowClient, InMemoryAnalogInputChannels.VOLTAGE_OFFSET_MODE, 999);
        final InMemoryCommunicationClient aboveClient = connectedClient();
        InMemoryAnalogInputChannels.seedAll(aboveClient, InMemoryAnalogInputChannels.VOLTAGE_OFFSET_MODE, 5001);

        final Response<AnalogInputSnapshot> below = revisionAReader(belowClient).readChannels().join();
        final Response<AnalogInputSnapshot> above = revisionAReader(aboveClient).readChannels().join();

        assertEquals(Response.Status.EXCEPTION, below.status());
        assertEquals("channel 1: voltage value is outside the configured channel range", below.details());
        assertEquals(Response.Status.EXCEPTION, above.status());
        assertEquals("channel 1: voltage value is outside the configured channel range", above.details());
    }

    @Test
    void clientReturningNoReadFutureFallsBackToTheReaderFailure() {
        final Response<SensorReading<RoomHumidityPercent>> result = sensor(
                FailingCommunicationClient.returningNullFutureOnRead(), ElectricalSignalMode.CURRENT_4_TO_20)
                .read().join();

        assertEquals(Response.Status.EXCEPTION, result.status());
        assertEquals("eight-channel input read failed", result.details());
    }

    @Test
    void clientReadCompletingWithNoResultFallsBackToTheReaderFailure() {
        final Response<SensorReading<RoomHumidityPercent>> result = sensor(
                FailingCommunicationClient.completingWithNullOnRead(), ElectricalSignalMode.CURRENT_4_TO_20)
                .read().join();

        assertEquals(Response.Status.EXCEPTION, result.status());
        assertEquals("eight-channel input read failed", result.details());
    }

    private static InMemoryCommunicationClient connectedClient() {
        final InMemoryCommunicationClient client = new InMemoryCommunicationClient();
        client.connect().join();
        return client;
    }

    private static HumiditySensor sensor(final CommunicationClient client,
                                         final ElectricalSignalMode electricalMode) {
        return new HumiditySensor(revisionAReader(client), profile(electricalMode));
    }

    private static AnalogInput8CH revisionAReader(final CommunicationClient client) {
        return new AnalogInput8CH(client, new AnalogInputProfile(ModuleRevision.A));
    }

    private static AnalogInput8CH revisionBReader(final InMemoryCommunicationClient client) {
        return new AnalogInput8CH(client, new AnalogInputProfile(ModuleRevision.B));
    }

    private static SensorChannelProfile profile(final ElectricalSignalMode electricalMode) {
        return new SensorChannelProfile(TEST_IDENTITY, TEST_CHANNEL,
                new SensorSignalScale(electricalMode, new SensorMeasurementRange(0, 100)));
    }
}
