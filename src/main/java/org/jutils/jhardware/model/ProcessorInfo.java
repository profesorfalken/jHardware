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

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Processor (CPU) information.
 */
public class ProcessorInfo extends AbstractComponentInfo {

    private static final long serialVersionUID = 1L;

    private String vendorId;
    private String family;
    private String model;
    private String modelName;
    private String stepping;
    private String mhz;
    private String cacheSize;
    private String numCores;
    private String temperature;
    private String physicalCores;
    private String logicalCores;
    private String socket;
    private Long cacheSizeBytes;
    private Long l2CacheBytes;
    private Long l3CacheBytes;
    private Boolean virtualization;
    private ArrayList<String> features = new ArrayList<>();

    public String getVendorId() {
        return vendorId;
    }

    public void setVendorId(String vendorId) {
        this.vendorId = vendorId;
    }

    public String getFamily() {
        return family;
    }

    public void setFamily(String family) {
        this.family = family;
    }

    public String getModel() {
        return model;
    }

    public void setModel(String model) {
        this.model = model;
    }

    public String getModelName() {
        return modelName;
    }

    public void setModelName(String modelName) {
        this.modelName = modelName;
    }

    public String getStepping() {
        return stepping;
    }

    public void setStepping(String stepping) {
        this.stepping = stepping;
    }

    /**
     * @return clock speed in MHz; Linux usually reports the current frequency,
     *         Windows reports the maximum clock speed
     */
    public String getMhz() {
        return mhz;
    }

    public void setMhz(String mhz) {
        this.mhz = mhz;
    }

    public String getCacheSize() {
        return cacheSize;
    }

    public void setCacheSize(String cacheSize) {
        this.cacheSize = cacheSize;
    }

    /**
     * @return number of physical cores when it can be computed, otherwise the
     *         number of logical processors
     */
    public String getNumCores() {
        return numCores;
    }

    public void setNumCores(String numCores) {
        this.numCores = numCores;
    }

    /**
     * @return temperature in degrees Celsius, or {@code NOT DETECTED}
     */
    public String getTemperature() {
        return temperature;
    }

    public void setTemperature(String temperature) {
        this.temperature = temperature;
    }

    /**
     * @return physical core count as reported by the platform
     */
    public String getPhysicalCores() {
        return physicalCores;
    }

    public void setPhysicalCores(String physicalCores) {
        this.physicalCores = physicalCores;
    }

    /**
     * @return logical processor count as reported by the platform
     */
    public String getLogicalCores() {
        return logicalCores;
    }

    public void setLogicalCores(String logicalCores) {
        this.logicalCores = logicalCores;
    }

    /**
     * @return CPU socket/package identifier when the platform exposes one
     */
    public String getSocket() {
        return socket;
    }

    public void setSocket(String socket) {
        this.socket = socket;
    }

    /**
     * @return the cache size in bytes, or {@code null} when unknown
     */
    public Long getCacheSizeBytes() {
        if (cacheSizeBytes != null) {
            return cacheSizeBytes;
        }
        return sizeToBytes(cacheSize);
    }

    public void setCacheSizeBytes(Long cacheSizeBytes) {
        this.cacheSizeBytes = cacheSizeBytes;
    }

    public Long getL2CacheBytes() {
        return l2CacheBytes;
    }

    public void setL2CacheBytes(Long l2CacheBytes) {
        this.l2CacheBytes = l2CacheBytes;
    }

    public Long getL3CacheBytes() {
        return l3CacheBytes;
    }

    public void setL3CacheBytes(Long l3CacheBytes) {
        this.l3CacheBytes = l3CacheBytes;
    }

    /**
     * @return whether hardware virtualization is available. On Linux this is
     *         CPU capability ({@code vmx}/{@code svm}); on Windows it reflects
     *         firmware/WMI state. Platform-specific, may be {@code null}.
     */
    public Boolean getVirtualization() {
        return virtualization;
    }

    public void setVirtualization(Boolean virtualization) {
        this.virtualization = virtualization;
    }

    /**
     * @return CPU feature names; never {@code null}
     */
    public List<String> getFeatures() {
        return Collections.unmodifiableList(new ArrayList<>(
                features == null ? Collections.<String>emptyList() : features));
    }

    public void setFeatures(List<String> features) {
        this.features = features == null
                ? new ArrayList<>() : new ArrayList<>(features);
    }

    /**
     * @return the clock speed in MHz, or {@code null} when unavailable/invalid
     */
    public Double getMhzValue() {
        return parseDouble(mhz);
    }

    /**
     * @return the core count, or {@code null} when unavailable/invalid
     */
    public Integer getNumCoresValue() {
        return parseInteger(numCores);
    }

    public Integer getPhysicalCoresValue() {
        return parseInteger(physicalCores);
    }

    public Integer getLogicalCoresValue() {
        return parseInteger(logicalCores);
    }

    /**
     * @return the temperature in Celsius, or {@code null} when unavailable
     */
    public Double getTemperatureCelsius() {
        return parseDouble(temperature);
    }

    private static Double parseDouble(String value) {
        if (value == null || value.trim().isEmpty()) {
            return null;
        }
        try {
            double parsed = Double.parseDouble(value.trim());
            return Double.isFinite(parsed) ? parsed : null;
        } catch (NumberFormatException ex) {
            return null;
        }
    }

    private static Integer parseInteger(String value) {
        if (value == null || value.trim().isEmpty()) {
            return null;
        }
        try {
            return Integer.valueOf(value.trim());
        } catch (NumberFormatException ex) {
            return null;
        }
    }

    private static Long sizeToBytes(String value) {
        if (value == null || value.trim().isEmpty()) {
            return null;
        }
        String normalized = value.trim().toUpperCase(java.util.Locale.ROOT);
        long multiplier = 1L;
        if (normalized.endsWith("KB")) {
            multiplier = 1024L;
            normalized = normalized.substring(0, normalized.length() - 2).trim();
        } else if (normalized.endsWith("MB")) {
            multiplier = 1024L * 1024L;
            normalized = normalized.substring(0, normalized.length() - 2).trim();
        } else if (normalized.endsWith("GB")) {
            multiplier = 1024L * 1024L * 1024L;
            normalized = normalized.substring(0, normalized.length() - 2).trim();
        }
        try {
            return Long.parseLong(normalized) * multiplier;
        } catch (NumberFormatException ex) {
            return null;
        }
    }
}
