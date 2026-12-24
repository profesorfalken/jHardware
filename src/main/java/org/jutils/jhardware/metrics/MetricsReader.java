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

import java.time.Instant;
import java.util.List;

/**
 * Platform-specific cumulative counter reader.
 */
interface MetricsReader {

    CpuSample readCpu(Instant timestamp, List<String> warnings);

    MemorySample readMemory(Instant timestamp, List<String> warnings);

    List<DiskCounters> readDisks(Instant timestamp, List<String> warnings);

    List<NetworkCounters> readNetwork(Instant timestamp, List<String> warnings);
}
