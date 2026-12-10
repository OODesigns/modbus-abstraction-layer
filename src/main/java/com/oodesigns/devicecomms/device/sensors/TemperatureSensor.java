package com.oodesigns.devicecomms.device.sensors;

import com.oodesigns.devicecomms.device.sensors.profile.SensorChannelProfile;
import com.oodesigns.devicecomms.device.sensors.profile.SensorMeasurementRange;
import com.oodesigns.devicecomms.device.sensors.reading.RoomTemperatureCelsius;
import com.oodesigns.devicecomms.device.sensors.reading.SensorChannelReader;
import com.oodesigns.devicecomms.device.sensors.reading.SensorReading;
import com.oodesigns.devicecomms.device.sensors.input.AnalogInputChannel;
import com.oodesigns.devicecomms.device.sensors.input.AnalogInputChannelPort;
import com.oodesigns.devicecomms.domain.Response;
import java.util.Objects;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;

public final class TemperatureSensor {
    private final AnalogInputChannelPort inputReader;
    private final SensorChannelProfile channel;

    public TemperatureSensor(final AnalogInputChannelPort inputReader, final SensorChannelProfile channel) {
        this.inputReader = Objects.requireNonNull(inputReader, "inputReader");
        this.channel = Objects.requireNonNull(channel, "channel");
        final Response<AnalogInputChannel> supported = inputReader.supportedChannel(channel.channel());
        Optional.of(supported)
                .filter(result -> result.status() == Response.Status.OK)
                .orElseThrow(() -> new IllegalArgumentException(supported.details()));
        requireRange(channel, 0, 50);
    }

    public CompletableFuture<Response<SensorReading<RoomTemperatureCelsius>>> read() {
        return SensorChannelReader.read(inputReader, channel).thenApply(result -> result.flatMap(measurement -> {
            try {
                return Response.success(new SensorReading<>(channel.identity(),
                        new RoomTemperatureCelsius(measurement.value())));
            } catch (final IllegalArgumentException exception) {
                return Response.failure(exception.getMessage());
            }
        }));
    }

    AnalogInputChannelPort inputReader() {
        return inputReader;
    }

    private static void requireRange(final SensorChannelProfile channel,
                                     final double minimum, final double maximum) {
        final SensorMeasurementRange range = channel.scale().measurementRange();
        if (range.minimum() != minimum || range.maximum() != maximum) {
            throw new IllegalArgumentException("temperature channel scale must be 0 to 50 Celsius");
        }
    }
}