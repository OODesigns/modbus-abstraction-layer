package com.oodesigns.devicecomms.device.sensors.input;

import com.oodesigns.devicecomms.domain.Response;
import java.util.concurrent.CompletableFuture;

public interface AnalogInputChannelPort {
    CompletableFuture<Response<AnalogInputReading>> readChannel(AnalogInputChannel channel);
}
