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

import java.time.Instant;
import java.time.LocalDateTime;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.time.format.DateTimeParseException;

/**
 * Operating-system information.
 */
public class OSInfo extends AbstractComponentInfo {

    private static final long serialVersionUID = 1L;

    private String version;
    private String lastBootTime;
    private String name;
    private String manufacturer;
    private String buildNumber;
    private String architecture;
    private String installDate;
    private Long uptimeSeconds;
    private String hostname;
    private String locale;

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

    public String getBuildNumber() {
        return buildNumber;
    }

    public void setBuildNumber(String buildNumber) {
        this.buildNumber = buildNumber;
    }

    /**
     * @return platform-specific architecture string (for example {@code amd64}
     *         on Linux or {@code 64-bit} on Windows)
     */
    public String getArchitecture() {
        return architecture;
    }

    public void setArchitecture(String architecture) {
        this.architecture = architecture;
    }

    /**
     * @return installation date as an ISO-8601 string, when available
     */
    public String getInstallDate() {
        return installDate;
    }

    public void setInstallDate(String installDate) {
        this.installDate = installDate;
    }

    public Long getUptimeSeconds() {
        return uptimeSeconds;
    }

    public void setUptimeSeconds(Long uptimeSeconds) {
        this.uptimeSeconds = uptimeSeconds;
    }

    public String getHostname() {
        return hostname;
    }

    public void setHostname(String hostname) {
        this.hostname = hostname;
    }

    /**
     * @return platform-specific locale string (for example {@code en-US} on
     *         Linux or a Windows LCID such as {@code 0409})
     */
    public String getLocale() {
        return locale;
    }

    public void setLocale(String locale) {
        this.locale = locale;
    }

    /**
     * @return the last boot time as an {@link Instant}, or {@code null} when
     *         unavailable/not parseable; values without an offset are
     *         interpreted as UTC
     */
    public Instant getLastBootInstant() {
        return parseInstant(lastBootTime);
    }

    /**
     * @return the installation date as an {@link Instant}, or {@code null}
     */
    public Instant getInstallInstant() {
        return parseInstant(installDate);
    }

    private static Instant parseInstant(String value) {
        if (value == null || value.trim().isEmpty()) {
            return null;
        }
        String normalized = value.trim();
        try {
            // OffsetDateTime, unlike Instant.parse on Java 8/11, accepts
            // offsets such as +01:00 emitted by the Windows CIM formatter.
            return OffsetDateTime.parse(normalized).toInstant();
        } catch (DateTimeParseException ex) {
            try {
                // CIM values without an offset are treated as UTC.
                return LocalDateTime.parse(normalized).toInstant(ZoneOffset.UTC);
            } catch (DateTimeParseException ignored) {
                return null;
            }
        }
    }
}
