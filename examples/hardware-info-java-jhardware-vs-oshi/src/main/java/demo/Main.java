package demo;

import java.time.Duration;

import org.jutils.jhardware.CachePolicy;
import org.jutils.jhardware.HardwareInfo;
import org.jutils.jhardware.HardwareInfoService;
import org.jutils.jhardware.HardwareSnapshot;
import org.jutils.jhardware.metrics.HardwareMetrics;
import org.jutils.jhardware.metrics.MetricsSample;
import org.jutils.jhardware.metrics.NetworkCounters;
import org.jutils.jhardware.model.ProcessorInfo;
import org.jutils.jhardware.util.OsFamily;
import org.jutils.jhardware.util.SystemCommandRunner;

public class Main {
    public static void main(String[] args) throws InterruptedException {
        ProcessorInfo cpu = HardwareInfo.getProcessorInfo();
        System.out.println("CPU: " + cpu.getModelName() + " ("
                + cpu.getLogicalCores() + " logical cores)");
        for (String warning : cpu.getWarnings()) {
            System.out.println("Warning: " + warning);
        }

        HardwareSnapshot snapshot = HardwareInfo.getSnapshot();
        System.out.println("Total memory: "
                + snapshot.getMemory().getTotalMemoryBytes() + " bytes");
        System.out.println("Disks: " + snapshot.getStorage().getDisks().size());

        HardwareInfoService service = new HardwareInfoService(
                OsFamily.current(),
                new SystemCommandRunner(),
                CachePolicy.ttl(Duration.ofSeconds(30)));
        System.out.println("Cached CPU: " + service.getProcessorInfo().getModelName());
        service.invalidateAll();

        HardwareMetrics metrics = HardwareInfo.getMetrics();
        MetricsSample first = metrics.sample();
        Thread.sleep(1000);
        MetricsSample second = metrics.sampleSince(first);
        if (second.getCpu() != null) {
            System.out.println("CPU load: " + second.getCpu().getLoadPercent() + "%");
        }
        for (NetworkCounters network : second.getNetwork()) {
            System.out.println("Network " + network.getInterfaceName()
                    + " RX bytes/s: " + network.getRxBytesPerSecond());
        }
    }
}
