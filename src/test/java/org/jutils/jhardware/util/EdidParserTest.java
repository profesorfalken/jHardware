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
package org.jutils.jhardware.util;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;

import org.junit.jupiter.api.Test;

class EdidParserTest {

    @Test
    void parsesManufacturerModelSerialSizeAndName() {
        byte[] edid = new byte[128];
        edid[0] = 0x00;
        for (int i = 1; i <= 6; i++) {
            edid[i] = (byte) 0xff;
        }
        edid[8] = 0x10;
        edid[9] = (byte) 0xac; // DEL
        edid[10] = 0x34;
        edid[11] = 0x12; // product 0x1234
        edid[21] = 30;
        edid[22] = 20;
        descriptor(edid, 54, 0xfc, "Test Monitor");
        descriptor(edid, 72, 0xff, "SN123");

        EdidParser.Data data = EdidParser.parse(edid);

        assertNotNull(data);
        assertEquals("DEL", data.manufacturer());
        assertEquals("1234", data.model());
        assertEquals("SN123", data.serial());
        assertEquals("Test Monitor", data.name());
        assertEquals(14.195, data.diagonalInches(), 0.02);
    }

    @Test
    void rejectsInvalidHeader() {
        assertNull(EdidParser.parse(null));
        assertNull(EdidParser.parse(new byte[10]));
        assertNull(EdidParser.parse(new byte[128]));
    }

    private static void descriptor(byte[] edid, int offset, int type, String text) {
        for (int i = 0; i < 18; i++) {
            edid[offset + i] = ' ';
        }
        edid[offset] = 0x00;
        edid[offset + 1] = 0x00;
        edid[offset + 2] = 0x00;
        edid[offset + 3] = (byte) type;
        edid[offset + 4] = 0x00;
        byte[] bytes = text.getBytes(java.nio.charset.StandardCharsets.US_ASCII);
        for (int i = 0; i < bytes.length && i < 13; i++) {
            edid[offset + 5 + i] = bytes[i];
        }
        edid[offset + 5 + Math.min(bytes.length, 12)] = '\n';
    }
}
