package com.iews.backend.dto;

import java.util.Map;

/**
 * 服务器性能监控指标DTO（单机 Ubuntu 22.04）
 */
public class ServerMetrics {

    // 时间戳（ms）
    private long timestamp;

    // CPU
    private double cpuUsagePercent; // 0-100

    // Load Average
    private double load1;
    private double load5;
    private double load15;

    // 内存（bytes）
    private long memTotal;
    private long memAvailable;
    private long memUsed;
    private double memUsagePercent; // 0-100

    // Swap（bytes）
    private long swapTotal;
    private long swapFree;
    private long swapUsed;

    // 磁盘（根分区 /）
    private long diskTotal;
    private long diskFree;
    private long diskUsed;
    private double diskUsagePercent; // 0-100

    // inode（如果无法获取则为 -1）
    private long inodeTotal;
    private long inodeFree;
    private long inodeUsed;
    private double inodeUsagePercent; // 0-100

    // 网络速率（bytes/s）
    private long netRxBytesPerSec;
    private long netTxBytesPerSec;

    // 运行时长（seconds）
    private long uptimeSeconds;

    // 可选：一些补充信息
    private Map<String, Object> extra;

    public long getTimestamp() {
        return timestamp;
    }

    public void setTimestamp(long timestamp) {
        this.timestamp = timestamp;
    }

    public double getCpuUsagePercent() {
        return cpuUsagePercent;
    }

    public void setCpuUsagePercent(double cpuUsagePercent) {
        this.cpuUsagePercent = cpuUsagePercent;
    }

    public double getLoad1() {
        return load1;
    }

    public void setLoad1(double load1) {
        this.load1 = load1;
    }

    public double getLoad5() {
        return load5;
    }

    public void setLoad5(double load5) {
        this.load5 = load5;
    }

    public double getLoad15() {
        return load15;
    }

    public void setLoad15(double load15) {
        this.load15 = load15;
    }

    public long getMemTotal() {
        return memTotal;
    }

    public void setMemTotal(long memTotal) {
        this.memTotal = memTotal;
    }

    public long getMemAvailable() {
        return memAvailable;
    }

    public void setMemAvailable(long memAvailable) {
        this.memAvailable = memAvailable;
    }

    public long getMemUsed() {
        return memUsed;
    }

    public void setMemUsed(long memUsed) {
        this.memUsed = memUsed;
    }

    public double getMemUsagePercent() {
        return memUsagePercent;
    }

    public void setMemUsagePercent(double memUsagePercent) {
        this.memUsagePercent = memUsagePercent;
    }

    public long getSwapTotal() {
        return swapTotal;
    }

    public void setSwapTotal(long swapTotal) {
        this.swapTotal = swapTotal;
    }

    public long getSwapFree() {
        return swapFree;
    }

    public void setSwapFree(long swapFree) {
        this.swapFree = swapFree;
    }

    public long getSwapUsed() {
        return swapUsed;
    }

    public void setSwapUsed(long swapUsed) {
        this.swapUsed = swapUsed;
    }

    public long getDiskTotal() {
        return diskTotal;
    }

    public void setDiskTotal(long diskTotal) {
        this.diskTotal = diskTotal;
    }

    public long getDiskFree() {
        return diskFree;
    }

    public void setDiskFree(long diskFree) {
        this.diskFree = diskFree;
    }

    public long getDiskUsed() {
        return diskUsed;
    }

    public void setDiskUsed(long diskUsed) {
        this.diskUsed = diskUsed;
    }

    public double getDiskUsagePercent() {
        return diskUsagePercent;
    }

    public void setDiskUsagePercent(double diskUsagePercent) {
        this.diskUsagePercent = diskUsagePercent;
    }

    public long getInodeTotal() {
        return inodeTotal;
    }

    public void setInodeTotal(long inodeTotal) {
        this.inodeTotal = inodeTotal;
    }

    public long getInodeFree() {
        return inodeFree;
    }

    public void setInodeFree(long inodeFree) {
        this.inodeFree = inodeFree;
    }

    public long getInodeUsed() {
        return inodeUsed;
    }

    public void setInodeUsed(long inodeUsed) {
        this.inodeUsed = inodeUsed;
    }

    public double getInodeUsagePercent() {
        return inodeUsagePercent;
    }

    public void setInodeUsagePercent(double inodeUsagePercent) {
        this.inodeUsagePercent = inodeUsagePercent;
    }

    public long getNetRxBytesPerSec() {
        return netRxBytesPerSec;
    }

    public void setNetRxBytesPerSec(long netRxBytesPerSec) {
        this.netRxBytesPerSec = netRxBytesPerSec;
    }

    public long getNetTxBytesPerSec() {
        return netTxBytesPerSec;
    }

    public void setNetTxBytesPerSec(long netTxBytesPerSec) {
        this.netTxBytesPerSec = netTxBytesPerSec;
    }

    public long getUptimeSeconds() {
        return uptimeSeconds;
    }

    public void setUptimeSeconds(long uptimeSeconds) {
        this.uptimeSeconds = uptimeSeconds;
    }

    public Map<String, Object> getExtra() {
        return extra;
    }

    public void setExtra(Map<String, Object> extra) {
        this.extra = extra;
    }
}

