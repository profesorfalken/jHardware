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

/**
 * Battery and power-supply information.
 */
public class BatteryInfo extends AbstractComponentInfo {

    private static final long serialVersionUID = 1L;

    private Boolean present;
    private String status;
    private Integer chargePercent;
    private Double designCapacityWh;
    private Double fullChargeCapacityWh;
    private Integer cycleCount;
    private Double voltageVolts;
    private Double powerDrawWatts;
    private Integer healthPercent;
    private Long timeRemainingSeconds;

    /**
     * @return whether a battery is present, or {@code null} when unknown
     */
    public Boolean getPresent() {
        return present;
    }

    public void setPresent(Boolean present) {
        this.present = present;
    }

    /**
     * @return platform-specific charging state. Linux usually returns the raw
     *         sysfs value; Windows maps WMI codes to values such as
     *         {@code Charging} or {@code Fully Charged}.
     */
    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public Integer getChargePercent() {
        return chargePercent;
    }

    public void setChargePercent(Integer chargePercent) {
        this.chargePercent = chargePercent;
    }

    public Double getDesignCapacityWh() {
        return designCapacityWh;
    }

    public void setDesignCapacityWh(Double designCapacityWh) {
        this.designCapacityWh = designCapacityWh;
    }

    public Double getFullChargeCapacityWh() {
        return fullChargeCapacityWh;
    }

    public void setFullChargeCapacityWh(Double fullChargeCapacityWh) {
        this.fullChargeCapacityWh = fullChargeCapacityWh;
    }

    public Integer getCycleCount() {
        return cycleCount;
    }

    public void setCycleCount(Integer cycleCount) {
        this.cycleCount = cycleCount;
    }

    public Double getVoltageVolts() {
        return voltageVolts;
    }

    public void setVoltageVolts(Double voltageVolts) {
        this.voltageVolts = voltageVolts;
    }

    /**
     * @return power draw in watts when the platform exposes it (Linux sysfs);
     *         may be {@code null} on Windows
     */
    public Double getPowerDrawWatts() {
        return powerDrawWatts;
    }

    public void setPowerDrawWatts(Double powerDrawWatts) {
        this.powerDrawWatts = powerDrawWatts;
    }

    /**
     * @return battery health as a percentage, or {@code null} when unavailable
     */
    public Integer getHealthPercent() {
        if (healthPercent != null) {
            return Math.max(0, Math.min(100, healthPercent));
        }
        if (designCapacityWh != null && fullChargeCapacityWh != null
                && designCapacityWh > 0.0) {
            int percent = (int) Math.round(
                    100.0 * fullChargeCapacityWh / designCapacityWh);
            return Math.max(0, Math.min(100, percent));
        }
        return null;
    }

    public void setHealthPercent(Integer healthPercent) {
        this.healthPercent = healthPercent;
    }

    public Long getTimeRemainingSeconds() {
        return timeRemainingSeconds;
    }

    public void setTimeRemainingSeconds(Long timeRemainingSeconds) {
        this.timeRemainingSeconds = timeRemainingSeconds;
    }
}
