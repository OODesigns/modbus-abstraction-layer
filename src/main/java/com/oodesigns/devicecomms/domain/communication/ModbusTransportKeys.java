package com.oodesigns.devicecomms.domain.communication;


public final class ModbusTransportKeys {
    public static final TransportKey TCP = new TransportKey("modbus-tcp");
    public static final TransportKey RTU = new TransportKey("modbus-rtu");

    private ModbusTransportKeys() {
    }
}