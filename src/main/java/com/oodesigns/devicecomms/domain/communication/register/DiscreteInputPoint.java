package com.oodesigns.devicecomms.domain.communication.register;

import com.oodesigns.devicecomms.domain.value.StartAddress;
import java.util.Objects;

public record DiscreteInputPoint(StartAddress address) implements ModbusPointAddress<Boolean> {
    public DiscreteInputPoint {
        Objects.requireNonNull(address, "address");
    }
}