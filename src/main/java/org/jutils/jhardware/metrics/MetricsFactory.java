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
package org.jutils.jhardware.metrics;

import org.jutils.jhardware.UnsupportedOperatingSystemException;
import org.jutils.jhardware.util.CommandRunner;
import org.jutils.jhardware.util.OsFamily;
import org.jutils.jhardware.util.SystemCommandRunner;

/**
 * Creates the metrics implementation for an operating-system family.
 */
public final class MetricsFactory {

    private MetricsFactory() {
    }

    /**
     * @param os target family, or {@code null} for the current OS
     * @param runner command runner for implementations that need one
     * @return a metrics instance
     */
    public static HardwareMetrics create(OsFamily os, CommandRunner runner) {
        OsFamily family = os == null ? OsFamily.current() : os;
        CommandRunner commandRunner = runner == null
                ? SystemCommandRunner.defaultRunner() : runner;
        switch (family) {
            case LINUX:
                return new DefaultHardwareMetrics(
                        new LinuxMetricsReader());
            case WINDOWS:
                return new DefaultHardwareMetrics(
                        new WindowsMetricsReader());
            case MACOS:
                throw new UnsupportedOperatingSystemException(
                        "macOS is not supported by jHardware 1.x; supported systems "
                        + "are Linux and Windows");
            case UNKNOWN:
                throw new UnsupportedOperatingSystemException(
                        "Unsupported operating system: "
                        + System.getProperty("os.name"));
            default:
                throw new UnsupportedOperatingSystemException(
                        "Unsupported operating system family: " + family);
        }
    }
}
