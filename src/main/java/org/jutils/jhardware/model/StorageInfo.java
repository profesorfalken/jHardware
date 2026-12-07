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
 * Storage devices and their partitions.
 */
public class StorageInfo extends AbstractComponentInfo {

    private static final long serialVersionUID = 1L;

    private ArrayList<DiskInfo> disks = new ArrayList<>();

    /**
     * @return an unmodifiable list of disks; never {@code null}
     */
    public List<DiskInfo> getDisks() {
        return Collections.unmodifiableList(new ArrayList<>(disks));
    }

    public void setDisks(List<DiskInfo> disks) {
        this.disks = disks == null ? new ArrayList<>() : new ArrayList<>(disks);
    }
}
