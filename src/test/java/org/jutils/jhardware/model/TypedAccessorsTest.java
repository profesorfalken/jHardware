/*
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 * http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */
package org.jutils.jhardware.model;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import java.time.Instant;
import org.junit.jupiter.api.Test;

class TypedAccessorsTest {

    @Test
    void processorExposesNumericValues() {
        ProcessorInfo info = new ProcessorInfo();
        info.setMhz("3400.621");
        info.setNumCores("8");
        info.setTemperature("70.5");

        assertEquals(3400.621, info.getMhzValue());
        assertEquals(8, info.getNumCoresValue());
        assertEquals(70.5, info.getTemperatureCelsius());
    }

    @Test
    void processorReturnsNullForUnavailableValues() {
        ProcessorInfo info = new ProcessorInfo();
        info.setMhz("n/a");
        info.setNumCores("unknown");
        info.setTemperature("NOT DETECTED");

        assertNull(info.getMhzValue());
        assertNull(info.getNumCoresValue());
        assertNull(info.getTemperatureCelsius());
    }

    @Test
    void displayParsesResolutionDimensions() {
        Display display = new Display();
        display.setCurrentResolution("1920x1080");

        assertEquals(1920, display.getWidth());
        assertEquals(1080, display.getHeight());

        display.setCurrentResolution("not-a-resolution");
        assertNull(display.getWidth());
        assertNull(display.getHeight());
    }

    @Test
    void processorExposesExtendedInventory() {
        ProcessorInfo info = new ProcessorInfo();
        info.setPhysicalCores("8");
        info.setLogicalCores("16");
        info.setSocket("CPU0");
        info.setCacheSize("8192 KB");
        info.setL2CacheBytes(1048576L);
        info.setL3CacheBytes(8388608L);
        info.setVirtualization(Boolean.TRUE);
        info.setFeatures(java.util.Arrays.asList("vmx", "sse"));

        assertEquals(8, info.getPhysicalCoresValue());
        assertEquals(16, info.getLogicalCoresValue());
        assertEquals("CPU0", info.getSocket());
        assertEquals(8388608L, info.getCacheSizeBytes());
        assertEquals(1048576L, info.getL2CacheBytes());
        assertEquals(8388608L, info.getL3CacheBytes());
        assertEquals(Boolean.TRUE, info.getVirtualization());
        assertEquals(java.util.Arrays.asList("vmx", "sse"), info.getFeatures());
    }

    @Test
    void osParsesInstallDateAndExtendedFields() {
        OSInfo info = new OSInfo();
        info.setBuildNumber("22631");
        info.setArchitecture("amd64");
        info.setHostname("host");
        info.setLocale("en-US");
        info.setUptimeSeconds(3600L);
        info.setInstallDate("2025-01-01T00:00:00Z");

        assertEquals("22631", info.getBuildNumber());
        assertEquals("amd64", info.getArchitecture());
        assertEquals("host", info.getHostname());
        assertEquals("en-US", info.getLocale());
        assertEquals(3600L, info.getUptimeSeconds());
        assertEquals(Instant.parse("2025-01-01T00:00:00Z"),
                info.getInstallInstant());
    }

    @Test
    void osParsesLastBootWithoutOffsetAsUtc() {
        OSInfo info = new OSInfo();
        info.setLastBootTime("2026-11-11T15:58:22");

        assertEquals(Instant.parse("2026-11-11T15:58:22Z"),
                info.getLastBootInstant());
    }

    @Test
    void osParsesLastBootOffsetOnJava8() {
        OSInfo info = new OSInfo();
        info.setLastBootTime("2026-11-11T15:58:22+01:00");

        assertEquals(Instant.parse("2026-11-11T14:58:22Z"),
                info.getLastBootInstant());
    }

    @Test
    void displayAcceptsUppercaseSeparatorAndRejectsTrailingText() {
        Display display = new Display();
        display.setCurrentResolution("1920X1080");

        assertEquals(1920, display.getWidth());
        assertEquals(1080, display.getHeight());

        display.setCurrentResolution("1920x");
        assertNull(display.getWidth());
        assertNull(display.getHeight());

        display.setCurrentResolution("x1080");
        assertNull(display.getWidth());
        assertNull(display.getHeight());
    }

    @Test
    void osParsesLastBootInstant() {
        OSInfo info = new OSInfo();
        info.setLastBootTime("2026-11-11T15:58:22Z");

        assertEquals(Instant.parse("2026-11-11T15:58:22Z"),
                info.getLastBootInstant());

        info.setLastBootTime("not-a-date");
        assertNull(info.getLastBootInstant());
    }
}
