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
 * A single display device.
 */
public class Display implements Serializable {

    private static final long serialVersionUID = 1L;

    private String name;
    private String currentResolution;
    private String refreshRate;
    private String[] supportedResolutions = new String[0];
    private String manufacturer;
    private String model;
    private String serialNumber;
    private Double diagonalInches;
    private String connector;
    private Boolean primary;
    private Integer brightnessPercent;

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    /**
     * @return current resolution in {@code WIDTHxHEIGHT} form
     */
    public String getCurrentResolution() {
        return currentResolution;
    }

    public void setCurrentResolution(String currentResolution) {
        this.currentResolution = currentResolution;
    }

    /**
     * @return refresh rate in Hz, when available
     */
    public String getRefreshRate() {
        return refreshRate;
    }

    public void setRefreshRate(String refreshRate) {
        this.refreshRate = refreshRate;
    }

    /**
     * @return supported modes in {@code WIDTHxHEIGHT@REFRESH} form when a
     *         refresh rate is available, otherwise {@code WIDTHxHEIGHT}; never
     *         {@code null}
     */
    public String[] getSupportedResolutions() {
        return supportedResolutions.clone();
    }

    /**
     * @param supportedResolutions supported modes; {@code null} is treated as
     *                             empty
     */
    public void setSupportedResolutions(String[] supportedResolutions) {
        this.supportedResolutions = supportedResolutions == null
                ? new String[0] : supportedResolutions.clone();
    }

    public String getManufacturer() {
        return manufacturer;
    }

    public void setManufacturer(String manufacturer) {
        this.manufacturer = manufacturer;
    }

    /**
     * @return platform-specific model: EDID product code on Linux, friendly
     *         monitor name on Windows
     */
    public String getModel() {
        return model;
    }

    public void setModel(String model) {
        this.model = model;
    }

    public String getSerialNumber() {
        return serialNumber;
    }

    public void setSerialNumber(String serialNumber) {
        this.serialNumber = serialNumber;
    }

    /**
     * @return diagonal size in inches, when available
     */
    public Double getDiagonalInches() {
        return diagonalInches;
    }

    public void setDiagonalInches(Double diagonalInches) {
        this.diagonalInches = diagonalInches;
    }

    /**
     * @return connector name such as {@code HDMI-A-1} or {@code eDP-1}
     */
    public String getConnector() {
        return connector;
    }

    public void setConnector(String connector) {
        this.connector = connector;
    }

    /**
     * @return whether this is the primary display, or {@code null} when unknown
     */
    public Boolean getPrimary() {
        return primary;
    }

    public void setPrimary(Boolean primary) {
        this.primary = primary;
    }

    public Integer getBrightnessPercent() {
        return brightnessPercent;
    }

    public void setBrightnessPercent(Integer brightnessPercent) {
        this.brightnessPercent = brightnessPercent;
    }

    /**
     * @return the current width in pixels, or {@code null} when unavailable
     */
    public Integer getWidth() {
        int[] dimensions = dimensions();
        return dimensions == null ? null : dimensions[0];
    }

    /**
     * @return the current height in pixels, or {@code null} when unavailable
     */
    public Integer getHeight() {
        int[] dimensions = dimensions();
        return dimensions == null ? null : dimensions[1];
    }

    private int[] dimensions() {
        if (currentResolution == null) {
            return null;
        }
        String[] parts = currentResolution.trim().split("[xX]");
        if (parts.length != 2) {
            return null;
        }
        try {
            int width = Integer.parseInt(parts[0].trim());
            int height = Integer.parseInt(parts[1].trim());
            return width > 0 && height > 0 ? new int[] {width, height} : null;
        } catch (NumberFormatException ex) {
            return null;
        }
    }
}
