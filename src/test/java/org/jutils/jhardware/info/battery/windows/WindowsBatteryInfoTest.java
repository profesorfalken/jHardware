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
package org.jutils.jhardware.info.battery.windows;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;
import org.jutils.jhardware.TestData;
import org.jutils.jhardware.info.ParsedData;

class WindowsBatteryInfoTest {

    @Test
    void parsesWmiBatteryData() {
        ParsedData data = WindowsBatteryInfo.parseWmi(
                TestData.map("EstimatedChargeRemaining", "75",
                        "BatteryStatus", "6",
                        "DesignCapacity", "50000",
                        "FullChargeCapacity", "45000",
                        "Voltage", "12000"),
                TestData.map("FullChargedCapacity", "45000"),
                TestData.map("CycleCount", "120"));

        assertEquals("true", data.get("present"));
        assertEquals("Charging", data.get("status"));
        assertEquals("75", data.get("charge_percent"));
        assertEquals("50.0", data.get("design_capacity_wh"));
        assertEquals("45.0", data.get("full_charge_capacity_wh"));
        assertEquals("90", data.get("health_percent"));
        assertEquals("12.0", data.get("voltage_volts"));
        assertEquals("120", data.get("cycle_count"));
    }

    @Test
    void mapsRunTimeAndRejectsZeroCapacities() {
        ParsedData data = WindowsBatteryInfo.parseWmi(
                TestData.map("EstimatedChargeRemaining", "50",
                        "BatteryStatus", "1",
                        "DesignCapacity", "0",
                        "FullChargeCapacity", "0",
                        "EstimatedRunTime", "120"),
                TestData.map(), TestData.map());

        assertNull(data.get("design_capacity_wh"));
        assertNull(data.get("full_charge_capacity_wh"));
        assertEquals("7200", data.get("time_remaining_seconds"));
    }

    @Test
    void emptyBatteryProducesEmptyData() {
        ParsedData data = WindowsBatteryInfo.parseWmi(
                TestData.map(), TestData.map(), TestData.map());

        assertTrue(data.isEmpty());
        assertNull(data.get("present"));
    }
}
