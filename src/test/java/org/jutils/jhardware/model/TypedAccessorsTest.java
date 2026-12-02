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
