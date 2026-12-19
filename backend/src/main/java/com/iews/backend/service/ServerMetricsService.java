package com.iews.backend.service;

import com.iews.backend.dto.ServerMetrics;
import org.springframework.stereotype.Service;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileInputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.FileStore;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.Map;

/**
 * 单机 Ubuntu 22.04 服务器性能指标采集（轻量，无Prometheus依赖）
 */
@Service
public class ServerMetricsService {

    private final Object netLock = new Object();
    private long lastNetTs = 0;
    private long lastRxBytes = 0;
    private long lastTxBytes = 0;

    public ServerMetrics collect() {
        ServerMetrics m = new ServerMetrics();
        m.setTimestamp(System.currentTimeMillis());

        // load
        double[] load = readLoadAvg();
        m.setLoad1(load[0]);
        m.setLoad5(load[1]);
        m.setLoad15(load[2]);

        // cpu
        m.setCpuUsagePercent(readCpuUsagePercent());

        // mem/swap
        Map<String, Long> meminfo = readMemInfo();
        long memTotal = meminfo.getOrDefault("MemTotal", 0L) * 1024;
        long memAvailable = meminfo.getOrDefault("MemAvailable", 0L) * 1024;
        long memFree = meminfo.getOrDefault("MemFree", 0L) * 1024;
        long buffers = meminfo.getOrDefault("Buffers", 0L) * 1024;
        long cached = meminfo.getOrDefault("Cached", 0L) * 1024;

        // Linux 真实可用更推荐 MemAvailable；若无则用 free+buffers+cached 兜底
        if (memAvailable <= 0) {
            memAvailable = memFree + buffers + cached;
        }
        long memUsed = Math.max(0, memTotal - memAvailable);
        double memUsagePercent = memTotal > 0 ? (memUsed * 100.0 / memTotal) : 0;

        m.setMemTotal(memTotal);
        m.setMemAvailable(memAvailable);
        m.setMemUsed(memUsed);
        m.setMemUsagePercent(round2(memUsagePercent));

        long swapTotal = meminfo.getOrDefault("SwapTotal", 0L) * 1024;
        long swapFree = meminfo.getOrDefault("SwapFree", 0L) * 1024;
        long swapUsed = Math.max(0, swapTotal - swapFree);
        m.setSwapTotal(swapTotal);
        m.setSwapFree(swapFree);
        m.setSwapUsed(swapUsed);

        // disk (/) 
        fillDisk(m, Path.of("/"));

        // inode
        fillInode(m, "/");

        // network rate
        fillNetworkRate(m);

        // uptime
        m.setUptimeSeconds(readUptimeSeconds());

        // extra
        Map<String, Object> extra = new HashMap<>();
        extra.put("memBuffers", buffers);
        extra.put("memCached", cached);
        m.setExtra(extra);

        return m;
    }

    private void fillDisk(ServerMetrics m, Path mountPath) {
        try {
            FileStore store = Files.getFileStore(mountPath);
            long total = store.getTotalSpace();
            long free = store.getUsableSpace();
            long used = Math.max(0, total - free);
            double usage = total > 0 ? used * 100.0 / total : 0;

            m.setDiskTotal(total);
            m.setDiskFree(free);
            m.setDiskUsed(used);
            m.setDiskUsagePercent(round2(usage));
        } catch (Exception e) {
            // ignore
        }
    }

    private void fillInode(ServerMetrics m, String mountPoint) {
        // 用 stat -f 获取 inode，Ubuntu 22.04 默认有 coreutils
        try {
            // 优先用 df -i（更直观稳定）
            Process p = new ProcessBuilder("bash", "-lc", "df -iP " + mountPoint + " | tail -n 1").start();
            try (BufferedReader br = new BufferedReader(new InputStreamReader(p.getInputStream(), StandardCharsets.UTF_8))) {
                String line = br.readLine();
                if (line != null && !line.trim().isEmpty()) {
                    // Filesystem Inodes IUsed IFree IUse% Mounted on
                    // /dev/vda1  5242880  12345 5230535   1% /
                    String[] parts = line.trim().split("\\s+");
                    if (parts.length >= 6) {
                        long total = parseLongSafe(parts[1]);
                        long used = parseLongSafe(parts[2]);
                        long free = parseLongSafe(parts[3]);
                        double usage = total > 0 ? used * 100.0 / total : 0;

                        if (total > 0) {
                            m.setInodeTotal(total);
                            m.setInodeFree(free);
                            m.setInodeUsed(used);
                            m.setInodeUsagePercent(round2(usage));
                            return;
                        }
                    }
                }
            }

            // 兜底：stat -f
            Process p2 = new ProcessBuilder("bash", "-lc", "stat -f -c '%i %f' " + mountPoint).start();
            try (BufferedReader br2 = new BufferedReader(new InputStreamReader(p2.getInputStream(), StandardCharsets.UTF_8))) {
                String line2 = br2.readLine();
                if (line2 != null && !line2.trim().isEmpty()) {
                    String[] parts2 = line2.trim().split("\\s+");
                    if (parts2.length >= 2) {
                        long total = parseLongSafe(parts2[0]);
                        long free = parseLongSafe(parts2[1]);
                        long used = Math.max(0, total - free);
                        double usage = total > 0 ? used * 100.0 / total : 0;
                        if (total > 0) {
                            m.setInodeTotal(total);
                            m.setInodeFree(free);
                            m.setInodeUsed(used);
                            m.setInodeUsagePercent(round2(usage));
                            return;
                        }
                    }
                }
            }
        } catch (Exception ignored) {
        }

        // 失败则标记不可用
        m.setInodeTotal(-1);
        m.setInodeFree(-1);
        m.setInodeUsed(-1);
        m.setInodeUsagePercent(0);
    }

    private void fillNetworkRate(ServerMetrics m) {
        long now = System.currentTimeMillis();
        long[] rxTx = readNetBytesAllInterfaces();
        long rx = rxTx[0];
        long tx = rxTx[1];

        synchronized (netLock) {
            if (lastNetTs > 0 && now > lastNetTs) {
                double sec = (now - lastNetTs) / 1000.0;
                long rxRate = (long) ((rx - lastRxBytes) / sec);
                long txRate = (long) ((tx - lastTxBytes) / sec);
                m.setNetRxBytesPerSec(Math.max(0, rxRate));
                m.setNetTxBytesPerSec(Math.max(0, txRate));
            } else {
                m.setNetRxBytesPerSec(0);
                m.setNetTxBytesPerSec(0);
            }
            lastNetTs = now;
            lastRxBytes = rx;
            lastTxBytes = tx;
        }
    }

    private double[] readLoadAvg() {
        try (BufferedReader br = new BufferedReader(new InputStreamReader(new FileInputStream("/proc/loadavg"), StandardCharsets.UTF_8))) {
            String line = br.readLine();
            if (line != null) {
                String[] parts = line.trim().split("\\s+");
                return new double[]{Double.parseDouble(parts[0]), Double.parseDouble(parts[1]), Double.parseDouble(parts[2])};
            }
        } catch (Exception ignored) {
        }
        return new double[]{0, 0, 0};
    }

    private Map<String, Long> readMemInfo() {
        Map<String, Long> map = new HashMap<>();
        try (BufferedReader br = new BufferedReader(new InputStreamReader(new FileInputStream("/proc/meminfo"), StandardCharsets.UTF_8))) {
            String line;
            while ((line = br.readLine()) != null) {
                // 例：MemTotal:       16332672 kB
                String[] parts = line.split(":");
                if (parts.length < 2) continue;
                String key = parts[0].trim();
                String right = parts[1].trim();
                String[] nums = right.split("\\s+");
                if (nums.length > 0) {
                    try {
                        map.put(key, Long.parseLong(nums[0]));
                    } catch (Exception ignored) {
                    }
                }
            }
        } catch (Exception ignored) {
        }
        return map;
    }

    private double readCpuUsagePercent() {
        // 通过 /proc/stat 两次采样计算cpu使用率
        long[] a = readCpuStat();
        sleep(250);
        long[] b = readCpuStat();
        if (a == null || b == null) return 0;

        long idleA = a[3] + a[4];
        long idleB = b[3] + b[4];

        long totalA = 0;
        long totalB = 0;
        for (long v : a) totalA += v;
        for (long v : b) totalB += v;

        long totalDiff = totalB - totalA;
        long idleDiff = idleB - idleA;
        if (totalDiff <= 0) return 0;

        double usage = (totalDiff - idleDiff) * 100.0 / totalDiff;
        if (usage < 0) usage = 0;
        if (usage > 100) usage = 100;
        return round2(usage);
    }

    private long[] readCpuStat() {
        try (BufferedReader br = new BufferedReader(new InputStreamReader(new FileInputStream("/proc/stat"), StandardCharsets.UTF_8))) {
            String line;
            while ((line = br.readLine()) != null) {
                if (line.startsWith("cpu ")) {
                    String[] parts = line.trim().split("\\s+");
                    // cpu user nice system idle iowait irq softirq steal guest guest_nice
                    // parts[0] = cpu
                    long[] v = new long[Math.min(10, parts.length - 1)];
                    for (int i = 1; i < parts.length && i <= 10; i++) {
                        v[i - 1] = Long.parseLong(parts[i]);
                    }
                    return v;
                }
            }
        } catch (Exception ignored) {
        }
        return null;
    }

    private long[] readNetBytesAllInterfaces() {
        // /proc/net/dev: 每行 iface: rxBytes ... txBytes ...
        long rx = 0;
        long tx = 0;
        try (BufferedReader br = new BufferedReader(new InputStreamReader(new FileInputStream("/proc/net/dev"), StandardCharsets.UTF_8))) {
            String line;
            int skip = 0;
            while ((line = br.readLine()) != null) {
                skip++;
                if (skip <= 2) continue; // header
                line = line.trim();
                if (line.isEmpty() || !line.contains(":")) continue;
                String[] sp = line.split(":");
                String iface = sp[0].trim();
                // 排除 loopback
                if ("lo".equals(iface)) continue;

                String[] nums = sp[1].trim().split("\\s+");
                if (nums.length >= 9) {
                    rx += Long.parseLong(nums[0]);
                    tx += Long.parseLong(nums[8]);
                }
            }
        } catch (Exception ignored) {
        }
        return new long[]{rx, tx};
    }

    private long readUptimeSeconds() {
        try (BufferedReader br = new BufferedReader(new InputStreamReader(new FileInputStream("/proc/uptime"), StandardCharsets.UTF_8))) {
            String line = br.readLine();
            if (line != null) {
                String[] parts = line.trim().split("\\s+");
                double sec = Double.parseDouble(parts[0]);
                return (long) sec;
            }
        } catch (Exception ignored) {
        }
        return 0;
    }

    private void sleep(long ms) {
        try {
            Thread.sleep(ms);
        } catch (InterruptedException ignored) {
        }
    }

    private long parseLongSafe(String s) {
        try {
            return Long.parseLong(s);
        } catch (Exception ignored) {
            return 0;
        }
    }

    private double round2(double v) {
        return Math.round(v * 100.0) / 100.0;
    }
}


