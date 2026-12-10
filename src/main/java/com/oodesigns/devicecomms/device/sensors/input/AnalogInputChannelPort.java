package com.oodesigns.devicecomms.device.sensors.input;

import com.oodesigns.devicecomms.domain.Response;
import java.util.concurrent.CompletableFuture;

public interface AnalogInputChannelPort {
    CompletableFuture<Response<AnalogInputReading>> readChannel(AnalogInputChannel channel);

    /**
     * Lets a sensor reject a channel this input cannot provide when it is built rather than on every read.
     */
    default Response<AnalogInputChannel> supportedChannel(final AnalogInputChannel channel) {
        return Response.success(channel);
    }
}
