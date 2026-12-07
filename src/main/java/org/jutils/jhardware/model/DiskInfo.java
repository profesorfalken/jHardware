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
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * A physical disk.
 */
public class DiskInfo implements Serializable {

    private static final long serialVersionUID = 1L;

    private String name;
    private String model;
    private String serialNumber;
    private Long sizeBytes;
    private String type;
    private String interfaceType;
    private Boolean removable;
    private ArrayList<PartitionInfo> partitions = new ArrayList<>();

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getModel() {
        return model;
    }

    public void setModel(String model) {
        this.model = model;
    }

    /**
     * @return hardware serial number, when the platform exposes it
     */
    public String getSerialNumber() {
        return serialNumber;
    }

    public void setSerialNumber(String serialNumber) {
        this.serialNumber = serialNumber;
    }

    public Long getSizeBytes() {
        return sizeBytes;
    }

    public void setSizeBytes(Long sizeBytes) {
        this.sizeBytes = sizeBytes;
    }

    /**
     * @return {@code SSD}, {@code HDD}, {@code NVMe}, {@code SCM}, {@code eMMC},
     *         {@code Optical}, {@code Removable} or {@code Unknown}
     */
    public String getType() {
        return type;
    }

    public void setType(String type) {
        this.type = type;
    }

    /**
     * @return bus/interface such as {@code NVMe}, {@code SATA}, {@code USB} or
     *         {@code SCSI}, when known
     */
    public String getInterfaceType() {
        return interfaceType;
    }

    public void setInterfaceType(String interfaceType) {
        this.interfaceType = interfaceType;
    }

    public Boolean getRemovable() {
        return removable;
    }

    public void setRemovable(Boolean removable) {
        this.removable = removable;
    }

    /**
     * @return an unmodifiable list of partitions; never {@code null}
     */
    public List<PartitionInfo> getPartitions() {
        return Collections.unmodifiableList(new ArrayList<>(partitions));
    }

    public void setPartitions(List<PartitionInfo> partitions) {
        this.partitions = partitions == null
                ? new ArrayList<>() : new ArrayList<>(partitions);
    }
}
