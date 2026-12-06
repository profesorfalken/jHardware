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
package org.jutils.jhardware.info.storage.windows;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.Arrays;
import org.junit.jupiter.api.Test;
import org.jutils.jhardware.TestData;
import org.jutils.jhardware.info.ParsedData;

class WindowsStorageInfoTest {

    @Test
    void parsesDisksAndAssociatedPartitions() {
        ParsedData data = WindowsStorageInfo.parseWmi(
                Arrays.asList(TestData.map(
                        "Index", "0",
                        "Model", "Samsung SSD 980",
                        "SerialNumber", "SN123",
                        "Size", "1000000000000",
                        "MediaType", "Fixed hard disk media",
                        "InterfaceType", "SCSI")),
                Arrays.asList(
                        TestData.map("DiskIndex", "0",
                                "Name", "Disk #0, Partition #0",
                                "Size", "500000000000"),
                        TestData.map("DiskIndex", "1",
                                "Name", "Disk #1, Partition #0",
                                "Size", "100000000000")));

        assertEquals("1", data.get("disk_count"));
        assertEquals("Samsung SSD 980", data.get("disk_0_model"));
        assertEquals("SN123", data.get("disk_0_serial"));
        assertEquals("1000000000000", data.get("disk_0_size_bytes"));
        assertEquals("SSD", data.get("disk_0_type"));
        assertEquals("1", data.get("disk_0_partition_count"));
        assertEquals("Disk #0, Partition #0",
                data.get("disk_0_partition_0_name"));
    }

    @Test
    void emptyDriveListProducesEmptyData() {
        ParsedData data = WindowsStorageInfo.parseWmi(
                Arrays.asList(), Arrays.asList());

        assertEquals("0", data.get("disk_count"));
    }
}
