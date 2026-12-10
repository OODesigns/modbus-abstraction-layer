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
 * Source scans guarding leak L-a: device and domain classes must not depend on adapter packages or transport strings.
 */
class DeviceTransportIndependenceTest {
    private static final Path DEVICE_SOURCES = Path.of("src/main/java/com/oodesigns/devicecomms/device");
    private static final Path DOMAIN_SOURCES = Path.of("src/main/java/com/oodesigns/devicecomms/domain");
    private static final List<String> FORBIDDEN = List.of(
            "com.oodesigns.devicecomms.adapter.modbus", "\"modbus-tcp\"", "\"modbus-rtu\"");

    private static final List<String> FORBIDDEN_IN_DOMAIN = List.of("com.oodesigns.devicecomms.adapter.");

    @Test
    void deviceSourcesDoNotReferenceTheModbusAdapterPackageOrTransportLiterals() throws IOException {
        assertEquals(List.of(), violations(DEVICE_SOURCES, FORBIDDEN));
    }

    @Test
    void domainSourcesDoNotReferenceAnyAdapterPackage() throws IOException {
        assertEquals(List.of(), violations(DOMAIN_SOURCES, FORBIDDEN_IN_DOMAIN));
    }

    private static List<String> violations(final Path sources, final List<String> forbidden) throws IOException {
        assertTrue(Files.isDirectory(sources), sources + " not found from " + Path.of("").toAbsolutePath());
        try (Stream<Path> files = Files.walk(sources)) {
            return files.filter(file -> file.toString().endsWith(".java"))
                    .flatMap(file -> violationsIn(file, forbidden))
                    .toList();
        }
    }

    private static Stream<String> violationsIn(final Path file, final List<String> forbidden) {
        try {
            final String source = Files.readString(file);
            return forbidden.stream().filter(source::contains).map(match -> file + " -> " + match);
        } catch (final IOException exception) {
            return Stream.of(file + " -> unreadable: " + exception.getMessage());
        }
    }
}
