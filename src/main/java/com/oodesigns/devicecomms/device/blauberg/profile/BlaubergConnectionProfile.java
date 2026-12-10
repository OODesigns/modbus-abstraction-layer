package com.oodesigns.devicecomms.device.blauberg.profile;

import com.oodesigns.devicecomms.domain.communication.ModbusTransportKeys;
import com.oodesigns.devicecomms.domain.connection.ConnectionSettings;
import com.oodesigns.devicecomms.domain.connection.NetworkEndpoint;
import com.oodesigns.devicecomms.domain.connection.SerialEndpoint;
import com.oodesigns.devicecomms.domain.device.ConfigLoader;
import com.oodesigns.devicecomms.domain.value.BaudRate;
import com.oodesigns.devicecomms.domain.value.IPAddress;
import com.oodesigns.devicecomms.domain.value.Port;
import com.oodesigns.devicecomms.domain.value.SerialPortName;
import com.oodesigns.devicecomms.domain.value.Timeout;
import com.oodesigns.devicecomms.domain.communication.TransportKey;
import java.time.Duration;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.function.BiFunction;
import java.util.function.DoublePredicate;

public final class BlaubergConnectionProfile {
    private static final Map<String, BiFunction<Map<String, Object>, Timeout, Connection>> TRANSPORTS = Map.of(
            ModbusTransportKeys.TCP.value(), BlaubergConnectionProfile::tcp,
            ModbusTransportKeys.RTU.value(), BlaubergConnectionProfile::rtu);

    private final TransportKey transport;
    private final ConnectionSettings endpoint;

    public BlaubergConnectionProfile(final ConfigLoader config) {
        Objects.requireNonNull(config, "config");
        final Map<String, Object> values = config.values();
        final String transportName = text(values.get("transport"))
                .orElseThrow(() -> new IllegalArgumentException("configuration value is required: transport"));
        final Timeout timeout = wholeNumber(values.get("timeoutMillis"),
                value -> value >= 1 && value < Long.MAX_VALUE)
                .map(number -> new Timeout(Duration.ofMillis(number.longValue())))
                .orElseThrow(() -> new IllegalArgumentException(
                        "integer configuration value is required: timeoutMillis"));
        final Connection connection = Optional.ofNullable(TRANSPORTS.get(transportName))
                .orElseThrow(() -> new IllegalArgumentException(
                        "unsupported Blauberg MVHR transport: " + transportName))
                .apply(values, timeout);
        transport = connection.transport();
        endpoint = connection.endpoint();
    }

    public TransportKey transport() {
        return transport;
    }

    public ConnectionSettings endpoint() {
        return endpoint;
    }

    private static Connection tcp(final Map<String, Object> values, final Timeout timeout) {
        return text(values.get("host"))
                .flatMap(host -> integer(values.get("port")).map(port -> new Connection(ModbusTransportKeys.TCP,
                        new NetworkEndpoint(new IPAddress(host), new Port(port.intValue()), timeout))))
                .orElseThrow(() -> new IllegalArgumentException(
                        "valid host and integer port are required for Modbus TCP"));
    }

    private static Connection rtu(final Map<String, Object> values, final Timeout timeout) {
        return text(values.get("serialPort"))
                .flatMap(serialPort -> integer(values.get("baudRate")).map(baudRate -> new Connection(
                        ModbusTransportKeys.RTU, new SerialEndpoint(new SerialPortName(serialPort),
                                new BaudRate(baudRate.intValue()), timeout))))
                .orElseThrow(() -> new IllegalArgumentException(
                        "valid serial port and integer baud rate are required for Modbus RTU"));
    }

    private static Optional<String> text(final Object raw) {
        return Optional.ofNullable(raw).filter(String.class::isInstance).map(String.class::cast);
    }

    private static Optional<Number> integer(final Object raw) {
        return wholeNumber(raw, value -> value >= Integer.MIN_VALUE && value <= Integer.MAX_VALUE);
    }

    private static Optional<Number> wholeNumber(final Object raw, final DoublePredicate range) {
        return Optional.ofNullable(raw)
                .filter(Number.class::isInstance)
                .map(Number.class::cast)
                .filter(number -> Double.isFinite(number.doubleValue()))
                .filter(number -> number.doubleValue() == Math.rint(number.doubleValue()))
                .filter(number -> range.test(number.doubleValue()));
    }

    private record Connection(TransportKey transport, ConnectionSettings endpoint) {
    }
}
