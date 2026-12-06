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
package org.jutils.jhardware.info.battery.unix;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.jutils.jhardware.TestData;
import org.jutils.jhardware.info.ParsedData;

class UnixBatteryInfoTest {

    @TempDir
    Path tempDir;

    @Test
    void parsesBatteryFromSysfs() throws Exception {
        Path battery = Files.createDirectories(tempDir.resolve("BAT0"));
        TestData.write(battery.resolve("status"), "Charging\n");
        TestData.write(battery.resolve("capacity"), "75\n");
        TestData.write(battery.resolve("cycle_count"), "120\n");
        TestData.write(battery.resolve("voltage_now"), "12000000\n");
        TestData.write(battery.resolve("power_now"), "15000000\n");
        TestData.write(battery.resolve("energy_full_design"), "48000000\n");
        TestData.write(battery.resolve("energy_full"), "43200000\n");
        TestData.write(battery.resolve("time_to_empty_now"), "7200\n");

        ParsedData data = UnixBatteryInfo.parsePowerSupply(tempDir);

        assertEquals("true", data.get("present"));
        assertEquals("Charging", data.get("status"));
        assertEquals("75", data.get("charge_percent"));
        assertEquals("120", data.get("cycle_count"));
        assertEquals("12.0", data.get("voltage_volts"));
        assertEquals("15.0", data.get("power_draw_watts"));
        assertEquals("48.0", data.get("design_capacity_wh"));
        assertEquals("43.2", data.get("full_charge_capacity_wh"));
        assertEquals("90", data.get("health_percent"));
        assertEquals("7200", data.get("time_remaining_seconds"));
    }

    @Test
    void noBatteryProducesWarning() {
        ParsedData data = UnixBatteryInfo.parsePowerSupply(tempDir);

        assertEquals("false", data.get("present"));
        assertFalse(data.warnings().isEmpty());
    }

    @Test
    void missingDirectoryProducesWarning() {
        ParsedData data = UnixBatteryInfo.parsePowerSupply(
                tempDir.resolve("missing"));

        assertEquals("false", data.get("present"));
        assertTrue(data.warnings().stream()
                .anyMatch(warning -> warning.contains("not available")));
    }
}
