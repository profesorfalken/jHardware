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

import java.io.Serializable;

/**
 * A physical memory module (DIMM/SO-DIMM).
 */
public class MemoryModule implements Serializable {

    private static final long serialVersionUID = 1L;

    private String slot;
    private Long sizeBytes;
    private Integer speedMhz;
    private String type;
    private String manufacturer;
    private String partNumber;

    /**
     * @return slot/locator, for example {@code DIMM_A1}
     */
    public String getSlot() {
        return slot;
    }

    public void setSlot(String slot) {
        this.slot = slot;
    }

    public Long getSizeBytes() {
        return sizeBytes;
    }

    public void setSizeBytes(Long sizeBytes) {
        this.sizeBytes = sizeBytes;
    }

    public Integer getSpeedMhz() {
        return speedMhz;
    }

    public void setSpeedMhz(Integer speedMhz) {
        this.speedMhz = speedMhz;
    }

    /**
     * @return memory type such as {@code DDR4} or {@code DDR5}, when known
     */
    public String getType() {
        return type;
    }

    public void setType(String type) {
        this.type = type;
    }

    public String getManufacturer() {
        return manufacturer;
    }

    public void setManufacturer(String manufacturer) {
        this.manufacturer = manufacturer;
    }

    public String getPartNumber() {
        return partNumber;
    }

    public void setPartNumber(String partNumber) {
        this.partNumber = partNumber;
    }
}
