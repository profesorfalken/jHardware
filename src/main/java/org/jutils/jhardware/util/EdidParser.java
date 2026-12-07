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

import java.nio.charset.StandardCharsets;

/**
 * Minimal EDID parser for monitor identity fields.
 */
public final class EdidParser {

    private EdidParser() {
    }

    /**
     * @param edid raw EDID bytes
     * @return parsed data, or {@code null} when the header is invalid
     */
    public static Data parse(byte[] edid) {
        if (edid == null || edid.length < 128
                || (edid[0] & 0xff) != 0x00 || (edid[1] & 0xff) != 0xff
                || (edid[2] & 0xff) != 0xff || (edid[3] & 0xff) != 0xff
                || (edid[4] & 0xff) != 0xff || (edid[5] & 0xff) != 0xff
                || (edid[6] & 0xff) != 0xff || (edid[7] & 0xff) != 0x00) {
            return null;
        }
        int manufacturerCode = ((edid[8] & 0xff) << 8) | (edid[9] & 0xff);
        String manufacturer = new String(new char[] {
            (char) ('A' + ((manufacturerCode >> 10) & 0x1f) - 1),
            (char) ('A' + ((manufacturerCode >> 5) & 0x1f) - 1),
            (char) ('A' + (manufacturerCode & 0x1f) - 1)
        });
        int product = (edid[10] & 0xff) | ((edid[11] & 0xff) << 8);
        long serial = (edid[12] & 0xffL)
                | ((edid[13] & 0xffL) << 8)
                | ((edid[14] & 0xffL) << 16)
                | ((edid[15] & 0xffL) << 24);
        int widthCm = edid[21] & 0xff;
        int heightCm = edid[22] & 0xff;
        Double diagonal = null;
        if (widthCm > 0 && heightCm > 0) {
            diagonal = Math.sqrt(widthCm * widthCm + heightCm * heightCm) / 2.54;
        }

        String name = null;
        String serialText = null;
        for (int offset = 54; offset + 18 <= 126; offset += 18) {
            if ((edid[offset] & 0xff) != 0 || (edid[offset + 1] & 0xff) != 0
                    || (edid[offset + 2] & 0xff) != 0) {
                continue;
            }
            int type = edid[offset + 3] & 0xff;
            if (type != 0xfc && type != 0xff && type != 0xfe) {
                continue;
            }
            String text = new String(edid, offset + 5, 13, StandardCharsets.US_ASCII)
                    .replace("\n", "").replace("\r", "").trim();
            if (type == 0xfc && !text.isEmpty()) {
                name = text;
            } else if (type == 0xff && !text.isEmpty()) {
                serialText = text;
            }
        }
        return new Data(manufacturer, String.format("%04X", product),
                serialText == null && serial != 0L ? String.valueOf(serial) : serialText,
                diagonal, name);
    }

    /**
     * Parsed EDID identity.
     */
    public static final class Data {

        private final String manufacturer;
        private final String model;
        private final String serial;
        private final Double diagonalInches;
        private final String name;

        Data(String manufacturer, String model, String serial,
                Double diagonalInches, String name) {
            this.manufacturer = manufacturer;
            this.model = model;
            this.serial = serial;
            this.diagonalInches = diagonalInches;
            this.name = name;
        }

        public String manufacturer() {
            return manufacturer;
        }

        public String model() {
            return model;
        }

        public String serial() {
            return serial;
        }

        public Double diagonalInches() {
            return diagonalInches;
        }

        public String name() {
            return name;
        }
    }
}
