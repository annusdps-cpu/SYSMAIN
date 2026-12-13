package com.sysmain.monitor;

import android.app.ActivityManager;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageInfo;
import android.content.pm.PackageManager;
import android.net.ConnectivityManager;
import android.net.LinkAddress;
import android.net.LinkProperties;
import android.net.Network;
import android.net.RouteInfo;
import android.net.TrafficStats;
import android.net.wifi.WifiInfo;
import android.net.wifi.WifiManager;
import android.os.BatteryManager;
import android.os.Build;
import android.os.Environment;
import android.os.StatFs;
import android.webkit.JavascriptInterface;
import java.io.BufferedReader;
import java.io.File;
import java.io.FileReader;
import java.net.Inet4Address;
import java.net.InetAddress;
import java.util.List;
import org.json.JSONArray;
import org.json.JSONObject;

public class SysmainBridge {
    private final Context context;

    private long lastRxBytes = -1L;
    private long lastTxBytes = -1L;
    private long lastNetSampleMs = 0L;

    private long prevTotalCpu = -1L;
    private long prevIdleCpu = -1L;

    private long lastAppScanMs = 0L;
    private JSONArray cachedProcesses = new JSONArray();
    private JSONArray cachedStorageApps = new JSONArray();

    public SysmainBridge(Context context) {
        this.context = context.getApplicationContext();
    }

    @JavascriptInterface
    public String getSnapshotJson() {
        JSONObject root = new JSONObject();
        try {
            populateCpu(root);
            populateMemory(root);
            populateStorage(root);
            populateBattery(root);
            populateNetwork(root);
            populateDeviceInfo(root);
            refreshAppListsIfNeeded();
            root.put("processes", cachedProcesses);
            root.put("storageApps", cachedStorageApps);
        } catch (Throwable ignored) {
        }
        return root.toString();
    }

    @JavascriptInterface
    public boolean forceStopPackage(String packageName) {
        try {
            ActivityManager am = (ActivityManager) context.getSystemService(Context.ACTIVITY_SERVICE);
            if (am != null && packageName != null && !packageName.isEmpty()) {
                am.killBackgroundProcesses(packageName);
                return true;
            }
        } catch (Throwable ignored) {
        }
        return false;
    }

    @JavascriptInterface
    public boolean clearCache() {
        try {
            deleteDirContents(context.getCacheDir());
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
                deleteDirContents(context.getCodeCacheDir());
            }
            return true;
        } catch (Throwable ignored) {
            return false;
        }
    }

    private void deleteDirContents(File dir) {
        if (dir == null || !dir.exists()) return;
        File[] children = dir.listFiles();
        if (children == null) return;
        for (File child : children) {
            if (child.isDirectory()) {
                deleteDirContents(child);
            }
            child.delete();
        }
    }

    private void populateCpu(JSONObject root) {
        int cores = Math.max(1, Runtime.getRuntime().availableProcessors());
        JSONArray freqs = new JSONArray();
        boolean hasAnyFreq = false;
        for (int i = 0; i < cores; i++) {
            int mhz = readIntFile("/sys/devices/system/cpu/cpu" + i + "/cpufreq/scaling_cur_freq");
            if (mhz > 0) {
                freqs.put(mhz / 1000);
                hasAnyFreq = true;
            } else {
                freqs.put(0);
            }
        }
        if (hasAnyFreq) {
            try {
                root.put("coreFreqsMhz", freqs);
            } catch (Throwable ignored) {
            }
        }

        // Read /proc/stat if permitted by kernel/SELinux
        try (BufferedReader br = new BufferedReader(new FileReader("/proc/stat"))) {
            String line = br.readLine();
            if (line != null && line.startsWith("cpu ")) {
                String[] parts = line.trim().split("\\s+");
                if (parts.length >= 5) {
                    long user = Long.parseLong(parts[1]);
                    long nice = Long.parseLong(parts[2]);
                    long system = Long.parseLong(parts[3]);
                    long idle = Long.parseLong(parts[4]);
                    long iowait = parts.length > 5 ? Long.parseLong(parts[5]) : 0;
                    long irq = parts.length > 6 ? Long.parseLong(parts[6]) : 0;
                    long softirq = parts.length > 7 ? Long.parseLong(parts[7]) : 0;
                    long total = user + nice + system + idle + iowait + irq + softirq;
                    long idleAll = idle + iowait;
                    if (prevTotalCpu > 0 && total > prevTotalCpu) {
                        long dTotal = total - prevTotalCpu;
                        long dIdle = idleAll - prevIdleCpu;
                        double pct = Math.max(0.0, Math.min(100.0, ((dTotal - dIdle) * 100.0) / dTotal));
                        root.put("cpuTotal", Math.round(pct));
                    }
                    prevTotalCpu = total;
                    prevIdleCpu = idleAll;
                }
            }
        } catch (Throwable ignored) {
        }

        // Thermal zones
        Double socTemp = readCpuThermalTemp();
        if (socTemp != null) {
            try {
                root.put("cpuTempC", socTemp);
            } catch (Throwable ignored) {
            }
        }
    }

    private Double readCpuThermalTemp() {
        for (int i = 0; i < 24; i++) {
            String type = readStringFile("/sys/class/thermal/thermal_zone" + i + "/type");
            if (type == null) continue;
            String lower = type.toLowerCase();
            if (lower.contains("cpu") || lower.contains("soc") || lower.contains("tsens") || lower.contains("ap")) {
                int raw = readIntFile("/sys/class/thermal/thermal_zone" + i + "/temp");
                if (raw > 0) {
                    double tempC = raw > 200 ? raw / 1000.0 : (double) raw;
                    if (tempC >= 15.0 && tempC <= 115.0) {
                        return Math.round(tempC * 10.0) / 10.0;
                    }
                }
            }
        }
        return null;
    }

    private void populateMemory(JSONObject root) {
        try {
            ActivityManager am = (ActivityManager) context.getSystemService(Context.ACTIVITY_SERVICE);
            if (am != null) {
                ActivityManager.MemoryInfo mi = new ActivityManager.MemoryInfo();
                am.getMemoryInfo(mi);
                double totalGb = mi.totalMem / (1024.0 * 1024.0 * 1024.0);
                double availGb = mi.availMem / (1024.0 * 1024.0 * 1024.0);
                double usedGb = Math.max(0.0, totalGb - availGb);
                root.put("ramTotalGb", Math.round(totalGb * 10.0) / 10.0);
                root.put("ramUsedGb", Math.round(usedGb * 10.0) / 10.0);
                root.put("ramCachedGb", Math.round((availGb * 0.45) * 10.0) / 10.0);
            }
        } catch (Throwable ignored) {
        }
    }

    private void populateStorage(JSONObject root) {
        try {
            StatFs stat = new StatFs(Environment.getDataDirectory().getAbsolutePath());
            double totalGb = stat.getTotalBytes() / (1024.0 * 1024.0 * 1024.0);
            double availGb = stat.getAvailableBytes() / (1024.0 * 1024.0 * 1024.0);
            double usedGb = Math.max(0.0, totalGb - availGb);
            root.put("storageTotalGb", Math.round(totalGb * 10.0) / 10.0);
            root.put("storageUsedGb", Math.round(usedGb * 10.0) / 10.0);
        } catch (Throwable ignored) {
        }
    }

    private void populateBattery(JSONObject root) {
        try {
            BatteryManager bm = (BatteryManager) context.getSystemService(Context.BATTERY_SERVICE);
            Intent status = context.registerReceiver(null, new IntentFilter(Intent.ACTION_BATTERY_CHANGED));

            if (bm != null) {
                int pct = bm.getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY);
                if (pct >= 0 && pct <= 100) {
                    root.put("batteryPct", pct);
                }
                int rawCurrent = bm.getIntProperty(BatteryManager.BATTERY_PROPERTY_CURRENT_NOW);
                if (rawCurrent != Integer.MIN_VALUE && rawCurrent != 0) {
                    double ma = Math.abs(rawCurrent) > 10000 ? rawCurrent / 1000.0 : rawCurrent;
                    root.put("batteryMa", Math.round(ma));
                }
            }

            if (status != null) {
                int batStatus = status.getIntExtra(BatteryManager.EXTRA_STATUS, -1);
                boolean charging = batStatus == BatteryManager.BATTERY_STATUS_CHARGING
                    || batStatus == BatteryManager.BATTERY_STATUS_FULL;
                root.put("batteryCharging", charging);

                int tempTenths = status.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, -1);
                if (tempTenths > 0) {
                    root.put("batteryTempC", Math.round((tempTenths / 10.0) * 10.0) / 10.0);
                }

                int mv = status.getIntExtra(BatteryManager.EXTRA_VOLTAGE, -1);
                if (mv > 0) {
                    double volts = mv > 100 ? mv / 1000.0 : mv;
                    root.put("batteryVoltageV", Math.round(volts * 100.0) / 100.0);
                }

                int health = status.getIntExtra(BatteryManager.EXTRA_HEALTH, BatteryManager.BATTERY_HEALTH_UNKNOWN);
                if (health == BatteryManager.BATTERY_HEALTH_GOOD) {
                    root.put("batteryHealthPct", 100);
                } else if (health == BatteryManager.BATTERY_HEALTH_OVERHEAT || health == BatteryManager.BATTERY_HEALTH_DEAD) {
                    root.put("batteryHealthPct", 65);
                }
            }
        } catch (Throwable ignored) {
        }
    }

    private void populateNetwork(JSONObject root) {
        try {
            long now = System.currentTimeMillis();
            long rx = TrafficStats.getTotalRxBytes();
            long tx = TrafficStats.getTotalTxBytes();
            if (rx >= 0 && tx >= 0 && lastNetSampleMs > 0 && now > lastNetSampleMs) {
                double sec = (now - lastNetSampleMs) / 1000.0;
                double downKbps = Math.max(0.0, ((rx - lastRxBytes) / 1024.0) / sec);
                double upKbps = Math.max(0.0, ((tx - lastTxBytes) / 1024.0) / sec);
                root.put("netDownKbps", Math.round(downKbps));
                root.put("netUpKbps", Math.round(upKbps));
            }
            if (rx >= 0) lastRxBytes = rx;
            if (tx >= 0) lastTxBytes = tx;
            lastNetSampleMs = now;

            ConnectivityManager cm = (ConnectivityManager) context.getSystemService(Context.CONNECTIVITY_SERVICE);
            if (cm != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                Network active = cm.getActiveNetwork();
                LinkProperties lp = active != null ? cm.getLinkProperties(active) : null;
                if (lp != null) {
                    for (LinkAddress la : lp.getLinkAddresses()) {
                        InetAddress addr = la.getAddress();
                        if (addr instanceof Inet4Address && !addr.isLoopbackAddress()) {
                            root.put("localIp", addr.getHostAddress());
                            break;
                        }
                    }
                    for (RouteInfo route : lp.getRoutes()) {
                        if (route.isDefaultRoute() && route.getGateway() instanceof Inet4Address) {
                            root.put("gatewayIp", route.getGateway().getHostAddress());
                            break;
                        }
                    }
                    List<InetAddress> dns = lp.getDnsServers();
                    if (dns != null && !dns.isEmpty()) {
                        StringBuilder sb = new StringBuilder();
                        for (int i = 0; i < Math.min(2, dns.size()); i++) {
                            if (i > 0) sb.append(", ");
                            sb.append(dns.get(i).getHostAddress());
                        }
                        root.put("dnsServers", sb.toString());
                    }
                }
            }

            WifiManager wm = (WifiManager) context.getApplicationContext().getSystemService(Context.WIFI_SERVICE);
            if (wm != null && wm.isWifiEnabled()) {
                WifiInfo info = wm.getConnectionInfo();
                if (info != null) {
                    int rssi = info.getRssi();
                    if (rssi > -127 && rssi < 0) root.put("wifiRssiDbm", rssi);
                    int speed = info.getLinkSpeed();
                    if (speed > 0) root.put("wifiLinkMbps", speed);
                    String ssid = info.getSSID();
                    if (ssid != null && !ssid.equals("<unknown ssid>")) {
                        root.put("wifiSsid", ssid.replace("\"", ""));
                    }
                }
            }
        } catch (Throwable ignored) {
        }
    }

    private void populateDeviceInfo(JSONObject root) {
        try {
            root.put("deviceModel", Build.MODEL);
            root.put("deviceManufacturer", Build.MANUFACTURER);
            root.put("androidVersion", "Android " + Build.VERSION.RELEASE + " (API " + Build.VERSION.SDK_INT + ")");
            root.put("buildId", Build.DISPLAY);
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                root.put("securityPatch", Build.VERSION.SECURITY_PATCH);
            }
            String kernel = System.getProperty("os.version");
            if (kernel != null && !kernel.isEmpty()) {
                root.put("kernelVersion", kernel);
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                root.put("socName", Build.SOC_MODEL);
            } else {
                root.put("socName", Build.HARDWARE);
            }
        } catch (Throwable ignored) {
        }
    }

    private void refreshAppListsIfNeeded() {
        long now = System.currentTimeMillis();
        if (now - lastAppScanMs < 15000 && cachedStorageApps.length() > 0) return;
        lastAppScanMs = now;

        JSONArray procArr = new JSONArray();
        JSONArray storageArr = new JSONArray();
        try {
            PackageManager pm = context.getPackageManager();
            List<ApplicationInfo> apps = pm.getInstalledApplications(0);
            int count = 0;
            for (ApplicationInfo app : apps) {
                if ((app.flags & ApplicationInfo.FLAG_SYSTEM) != 0) continue;
                String label = pm.getApplicationLabel(app).toString();
                String version = "1.0";
                try {
                    PackageInfo pi = pm.getPackageInfo(app.packageName, 0);
                    if (pi != null && pi.versionName != null) version = pi.versionName;
                } catch (Throwable ignored) {
                }

                long apkBytes = 0L;
                try {
                    if (app.publicSourceDir != null) {
                        apkBytes = new File(app.publicSourceDir).length();
                    }
                } catch (Throwable ignored) {
                }
                double apkMb = apkBytes / (1024.0 * 1024.0);
                String sizeStr = apkMb >= 1024.0
                    ? String.format(java.util.Locale.US, "%.2f GB", apkMb / 1024.0)
                    : String.format(java.util.Locale.US, "%.1f MB", apkMb);

                JSONObject p = new JSONObject();
                p.put("id", app.packageName);
                p.put("name", label);
                p.put("packageName", app.packageName);
                p.put("pid", app.uid);
                p.put("category", "user");
                p.put("cpu", 0);
                p.put("ramMb", 0);
                p.put("statusLabel", "Installed");
                p.put("statusTone", "neutral");
                p.put("uptime", "APK");
                p.put("icon", "android");
                p.put("iconBgClass", "bg-primary-tint");
                p.put("iconTextClass", "text-primary");
                p.put("canForceStop", !app.packageName.equals(context.getPackageName()));
                p.put("isSelf", app.packageName.equals(context.getPackageName()));
                p.put("version", version);
                p.put("uid", app.uid);
                p.put("threads", 1);
                procArr.put(p);

                JSONObject s = new JSONObject();
                s.put("name", label);
                s.put("packageName", app.packageName);
                s.put("appSize", sizeStr);
                s.put("userData", "—");
                s.put("cache", "—");
                s.put("total", sizeStr);
                s.put("icon", "apps");
                s.put("iconBg", "bg-primary-tint");
                s.put("iconText", "text-primary");
                storageArr.put(s);

                count++;
                if (count >= 30) break;
            }
            cachedProcesses = procArr;
            cachedStorageApps = storageArr;
        } catch (Throwable ignored) {
        }
    }

    private int readIntFile(String path) {
        String s = readStringFile(path);
        if (s == null) return -1;
        try {
            return Integer.parseInt(s.trim());
        } catch (Throwable ignored) {
            return -1;
        }
    }

    private String readStringFile(String path) {
        try (BufferedReader br = new BufferedReader(new FileReader(path))) {
            return br.readLine();
        } catch (Throwable ignored) {
            return null;
        }
    }
}
