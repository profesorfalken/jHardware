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
import java.time.Instant;
import java.time.OffsetDateTime;
import java.time.format.DateTimeParseException;

/**
 * A single graphics card.
 */
public class GraphicsCard implements Serializable {

    private static final long serialVersionUID = 1L;

    private String name;
    private String manufacturer;
    private String chipType;
    private String dacType;
    private String deviceType;
    private String temperature;
    private String fanSpeed;
    private Long vramBytes;
    private String driverVersion;
    private String driverDate;
    private String pciId;
    private String currentMode;
    private String status;

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getManufacturer() {
        return manufacturer;
    }

    public void setManufacturer(String manufacturer) {
        this.manufacturer = manufacturer;
    }

    public String getChipType() {
        return chipType;
    }

    public void setChipType(String chipType) {
        this.chipType = chipType;
    }

    public String getDacType() {
        return dacType;
    }

    public void setDacType(String dacType) {
        this.dacType = dacType;
    }

    public String getDeviceType() {
        return deviceType;
    }

    public void setDeviceType(String deviceType) {
        this.deviceType = deviceType;
    }

    /**
     * @return temperature in degrees Celsius, when available
     */
    public String getTemperature() {
        return temperature;
    }

    public void setTemperature(String temperature) {
        this.temperature = temperature;
    }

    /**
     * @return fan speed as reported by the platform, when available
     */
    public String getFanSpeed() {
        return fanSpeed;
    }

    public void setFanSpeed(String fanSpeed) {
        this.fanSpeed = fanSpeed;
    }

    public Long getVramBytes() {
        return vramBytes;
    }

    public void setVramBytes(Long vramBytes) {
        this.vramBytes = vramBytes;
    }

    public String getDriverVersion() {
        return driverVersion;
    }

    public void setDriverVersion(String driverVersion) {
        this.driverVersion = driverVersion;
    }

    /**
     * @return driver date as an ISO-8601 string, when available
     */
    public String getDriverDate() {
        return driverDate;
    }

    public void setDriverDate(String driverDate) {
        this.driverDate = driverDate;
    }

    /**
     * @return the driver date as an {@link Instant}, or {@code null}
     */
    public Instant getDriverDateInstant() {
        if (driverDate == null || driverDate.trim().isEmpty()) {
            return null;
        }
        try {
            return OffsetDateTime.parse(driverDate.trim()).toInstant();
        } catch (DateTimeParseException ex) {
            return null;
        }
    }

    public String getPciId() {
        return pciId;
    }

    public void setPciId(String pciId) {
        this.pciId = pciId;
    }

    public String getCurrentMode() {
        return currentMode;
    }

    public void setCurrentMode(String currentMode) {
        this.currentMode = currentMode;
    }

    /**
     * @return platform-specific status; Linux reports the kernel driver name,
     *         Windows reports the WMI status such as {@code OK}
     */
    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }
}
