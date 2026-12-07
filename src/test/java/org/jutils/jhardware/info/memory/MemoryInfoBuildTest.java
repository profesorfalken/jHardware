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
package org.jutils.jhardware.info.memory;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.Map;
import org.junit.jupiter.api.Test;
import org.jutils.jhardware.TestData;
import org.jutils.jhardware.model.MemoryInfo;

class MemoryInfoBuildTest {

    @Test
    void buildsTypedMemoryModules() {
        Map<String, String> values = TestData.map(
                "module_count", "1",
                "module_0_slot", "DIMM_A1",
                "module_0_size_bytes", "8589934592",
                "module_0_speed_mhz", "3200",
                "module_0_type", "DDR4",
                "module_0_manufacturer", "Test",
                "module_0_part_number", "PN1");

        MemoryInfo info = new TestMemoryInfo(values).getInfo();

        assertEquals(1, info.getModules().size());
        assertEquals("DIMM_A1", info.getModules().get(0).getSlot());
        assertEquals(8589934592L, info.getModules().get(0).getSizeBytes());
        assertEquals(3200, info.getModules().get(0).getSpeedMhz());
        assertEquals("DDR4", info.getModules().get(0).getType());
    }

    private static final class TestMemoryInfo extends AbstractMemoryInfo {

        private final Map<String, String> values;

        TestMemoryInfo(Map<String, String> values) {
            this.values = values;
        }

        @Override
        protected Map<String, String> parseInfo() {
            return values;
        }
    }
}
