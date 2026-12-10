package com.oodesigns.devicecomms.device.sensors.component;

import com.oodesigns.devicecomms.device.sensors.input.AnalogInputReading;
import com.oodesigns.devicecomms.device.sensors.input.AnalogInputChannelPort;
import com.oodesigns.devicecomms.domain.Response;
import com.oodesigns.devicecomms.device.sensors.profile.SensorChannelProfile;
import com.oodesigns.devicecomms.device.sensors.reading.ScaledSensorMeasurement;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;

final class SensorComponentReadSupport {
    private SensorComponentReadSupport() {
    }

    static CompletableFuture<Response<ScaledSensorMeasurement>> read(
            final AnalogInputChannelPort inputReader, final SensorChannelProfile channelProfile) {
        try {
            return inputReader.readChannel(channelProfile.channel()).handle((result, error) -> {
                if (error != null) {
                    final Throwable cause = error instanceof CompletionException && error.getCause() != null
                            ? error.getCause() : error;
                    if (cause instanceof Error fatalError) {
                        throw fatalError;
                    }
                    return Response.<AnalogInputReading>failure(failureDetails(cause));
                }
                if (result == null || result.status() != Response.Status.OK) {
                    return Response.<AnalogInputReading>failure(result == null
                            ? "analog input result is missing" : result.details());
                }
                return result;
            }).thenApply(channel -> channel.flatMap(channelProfile.scale()::convert)).toCompletableFuture();
        } catch (final RuntimeException exception) {
            return CompletableFuture.completedFuture(Response.failure(failureDetails(exception)));
        }
    }

    private static String failureDetails(final Throwable exception) {
        final String message = exception.getMessage();
        return message == null || message.isBlank() ? "sensor reading failed" : message;
    }
}