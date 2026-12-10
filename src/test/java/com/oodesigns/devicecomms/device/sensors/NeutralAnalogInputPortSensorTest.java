package com.oodesigns.devicecomms.device.sensors;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import com.oodesigns.devicecomms.device.sensors.input.AnalogInputChannel;
import com.oodesigns.devicecomms.device.sensors.input.AnalogInputChannelPort;
import com.oodesigns.devicecomms.device.sensors.input.AnalogInputMode;
import com.oodesigns.devicecomms.device.sensors.input.AnalogInputReading;
import com.oodesigns.devicecomms.device.sensors.profile.CarbonDioxideRange;
import com.oodesigns.devicecomms.device.sensors.profile.ElectricalSignalMode;
import com.oodesigns.devicecomms.device.sensors.profile.ParticulateRange;
import com.oodesigns.devicecomms.device.sensors.profile.ParticulateSize;
import com.oodesigns.devicecomms.device.sensors.profile.SensorChannelProfile;
import com.oodesigns.devicecomms.device.sensors.profile.SensorIdentity;
import com.oodesigns.devicecomms.device.sensors.profile.SensorLocation;
import com.oodesigns.devicecomms.device.sensors.profile.SensorMeasurementRange;
import com.oodesigns.devicecomms.device.sensors.profile.SensorName;
import com.oodesigns.devicecomms.device.sensors.profile.SensorSignalScale;
import com.oodesigns.devicecomms.device.sensors.reading.RoomHumidityPercent;
import com.oodesigns.devicecomms.device.sensors.reading.SensorReading;
import com.oodesigns.devicecomms.domain.Response;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import org.junit.jupiter.api.Test;

/**
 * Drives a sensor through a plain fake of the neutral analogue-input port; no vendor board types are involved.
 */
class NeutralAnalogInputPortSensorTest {
    private static final SensorIdentity TEST_IDENTITY =
            new SensorIdentity(new SensorName("test-humidity"), new SensorLocation("test-location"));
    private static final AnalogInputChannel TEST_CHANNEL = new AnalogInputChannel(2);

    @Test
    void humiditySensorReadsOnlyItsConfiguredChannelFromTheNeutralPort() {
        final List<AnalogInputChannel> requested = new ArrayList<>();
        final AnalogInputChannelPort port = channel -> {
            requested.add(channel);
            return CompletableFuture.completedFuture(
                    Response.success(new AnalogInputReading(AnalogInputMode.CURRENT_OFFSET, 12000)));
        };

        final Response<SensorReading<RoomHumidityPercent>> result =
                humidity(port, ElectricalSignalMode.CURRENT_4_TO_20).read().join();

        assertEquals(Response.Status.OK, result.status());
        assertEquals(new RoomHumidityPercent(50.0), result.value().value());
        assertEquals(List.of(TEST_CHANNEL), requested);
    }

    @Test
    void portReadingInADifferentModeIsReportedAsAModeMismatch() {
        final AnalogInputChannelPort port = channel -> CompletableFuture.completedFuture(
                Response.success(new AnalogInputReading(AnalogInputMode.VOLTAGE_OFFSET, 6000)));

        final Response<SensorReading<RoomHumidityPercent>> result =
                humidity(port, ElectricalSignalMode.VOLTAGE_0_TO_10).read().join();

        assertEquals(Response.Status.EXCEPTION, result.status());
        assertEquals("analog channel is configured for a different electrical range", result.details());
    }

    @Test
    void portFailureDetailsReachTheSensorResult() {
        final AnalogInputChannelPort port = channel -> CompletableFuture.completedFuture(
                Response.failure("fake port fault"));

        final Response<SensorReading<RoomHumidityPercent>> result =
                humidity(port, ElectricalSignalMode.VOLTAGE_0_TO_10).read().join();

        assertEquals(Response.Status.EXCEPTION, result.status());
        assertEquals("fake port fault", result.details());
    }

    @Test
    void sensorsRejectAChannelThePortDoesNotSupportWhenTheyAreBuilt() {
        final AnalogInputChannelPort port = new AnalogInputChannelPort() {
            @Override
            public CompletableFuture<Response<AnalogInputReading>> readChannel(final AnalogInputChannel channel) {
                return CompletableFuture.completedFuture(Response.failure("fake port must not be read"));
            }

            @Override
            public Response<AnalogInputChannel> supportedChannel(final AnalogInputChannel channel) {
                return Response.failure("fake port has no channel " + channel.value());
            }
        };

        assertEquals("fake port has no channel 2", assertThrows(IllegalArgumentException.class,
                () -> new HumiditySensor(port, profile(0, 100))).getMessage());
        assertEquals("fake port has no channel 2", assertThrows(IllegalArgumentException.class,
                () -> new TemperatureSensor(port, profile(0, 50))).getMessage());
        assertEquals("fake port has no channel 2", assertThrows(IllegalArgumentException.class,
                () -> new CarbonDioxideSensor(port, profile(0, 2000), CarbonDioxideRange.PPM_0_TO_2000)).getMessage());
        assertEquals("fake port has no channel 2", assertThrows(IllegalArgumentException.class,
                () -> new ParticulateMatterSensor(port, profile(0, 500), ParticulateRange.MICROGRAMS_0_TO_500,
                        ParticulateSize.PM_2_5)).getMessage());
    }

    private static SensorChannelProfile profile(final double minimum, final double maximum) {
        return new SensorChannelProfile(TEST_IDENTITY, TEST_CHANNEL,
                new SensorSignalScale(ElectricalSignalMode.CURRENT_4_TO_20, new SensorMeasurementRange(minimum, maximum)));
    }

    private static HumiditySensor humidity(final AnalogInputChannelPort port, final ElectricalSignalMode mode) {
        return new HumiditySensor(port, new SensorChannelProfile(TEST_IDENTITY, TEST_CHANNEL,
                new SensorSignalScale(mode, new SensorMeasurementRange(0, 100))));
    }
}
