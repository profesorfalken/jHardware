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
 * Operating-system information.
 */
public class OSInfo extends AbstractComponentInfo {

    private static final long serialVersionUID = 1L;

    private String version;
    private String lastBootTime;
    private String name;
    private String manufacturer;

    public String getVersion() {
        return version;
    }

    public void setVersion(String version) {
        this.version = version;
    }

    /**
     * @return last boot time as an ISO-8601 string when it can be determined
     */
    public String getLastBootTime() {
        return lastBootTime;
    }

    public void setLastBootTime(String lastBootTime) {
        this.lastBootTime = lastBootTime;
    }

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

    /**
     * @return the last boot time as an {@link Instant}, or {@code null} when
     *         unavailable/not parseable
     */
    public java.time.Instant getLastBootInstant() {
        if (lastBootTime == null || lastBootTime.trim().isEmpty()) {
            return null;
        }
        try {
            return java.time.Instant.parse(lastBootTime.trim());
        } catch (java.time.format.DateTimeParseException ex) {
            return null;
        }
    }
}
