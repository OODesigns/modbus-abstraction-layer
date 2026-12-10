package com.oodesigns.devicecomms.architecture;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;

/**
 * Source scan guarding leak L-a: device classes must not name the Modbus adapter's transport keys or their raw strings.
 */
class DeviceTransportIndependenceTest {
    private static final Path DEVICE_SOURCES = Path.of("src/main/java/com/oodesigns/devicecomms/device");
    private static final List<String> FORBIDDEN = List.of(
            "com.oodesigns.devicecomms.adapter.modbus.ModbusTransportKeys", "\"modbus-tcp\"", "\"modbus-rtu\"");

    @Test
    void deviceSourcesDoNotReferenceAdapterTransportKeysOrTheirLiterals() throws IOException {
        assertTrue(Files.isDirectory(DEVICE_SOURCES), "device sources not found from " + Path.of("").toAbsolutePath());
        final List<String> violations;
        try (Stream<Path> files = Files.walk(DEVICE_SOURCES)) {
            violations = files.filter(file -> file.toString().endsWith(".java"))
                    .flatMap(DeviceTransportIndependenceTest::violationsIn)
                    .toList();
        }
        assertEquals(List.of(), violations);
    }

    private static Stream<String> violationsIn(final Path file) {
        try {
            final String source = Files.readString(file);
            return FORBIDDEN.stream().filter(source::contains).map(forbidden -> file + " -> " + forbidden);
        } catch (final IOException exception) {
            return Stream.of(file + " -> unreadable: " + exception.getMessage());
        }
    }
}
