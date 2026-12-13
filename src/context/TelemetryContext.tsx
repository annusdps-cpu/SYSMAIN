import React, {
  createContext,
  useCallback,
  useContext,
  useEffect,
  useMemo,
  useRef,
  useState,
} from 'react';
import type {
  AppRoute,
  FloatingPrefs,
  LargeFileItem,
  MainTab,
  NativeBridgePayload,
  NetUnit,
  OperationMode,
  PermissionItem,
  ProcessItem,
  StorageAppItem,
  TelemetrySnapshot,
  TempUnit,
  ThemePreference,
} from '../types/sysmain';

interface BatteryManagerLike extends EventTarget {
  charging: boolean;
  chargingTime: number;
  dischargingTime: number;
  level: number;
}

interface NetworkInfoLike extends EventTarget {
  type?: string;
  effectiveType?: string;
  downlink?: number;
  rtt?: number;
  saveData?: boolean;
}

interface NavigatorExtended extends Navigator {
  getBattery?: () => Promise<BatteryManagerLike>;
  connection?: NetworkInfoLike;
  mozConnection?: NetworkInfoLike;
  webkitConnection?: NetworkInfoLike;
  deviceMemory?: number;
  userAgentData?: {
    platform?: string;
    brands?: { brand: string; version: string }[];
    getHighEntropyValues?: (hints: string[]) => Promise<{
      model?: string;
      platform?: string;
      platformVersion?: string;
      architecture?: string;
      bitness?: string;
      uaFullVersion?: string;
    }>;
  };
}

interface PerformanceMemoryLike {
  usedJSHeapSize: number;
  totalJSHeapSize: number;
  jsHeapSizeLimit: number;
}

const INITIAL_PERMISSIONS: PermissionItem[] = [
  {
    id: 'notifications',
    title: 'Notifications',
    description: 'Persistent status & thermal alerts',
    icon: 'notifications',
    iconBgClass: 'bg-primary-tint',
    iconTextClass: 'text-primary',
    group: 'system',
    granted: false,
  },
  {
    id: 'accessibility',
    title: 'Accessibility',
    description: 'Detect active foreground window (APK)',
    icon: 'accessibility_new',
    iconBgClass: 'bg-surface-container',
    iconTextClass: 'text-on-surface-variant',
    group: 'system',
    granted: false,
  },
  {
    id: 'usage-access',
    title: 'Usage Access',
    description: 'Per-app CPU, memory & battery stats (APK)',
    icon: 'query_stats',
    iconBgClass: 'bg-primary-tint',
    iconTextClass: 'text-primary',
    group: 'system',
    granted: false,
  },
  {
    id: 'overlay',
    title: 'Draw Over Other Apps',
    description: 'System-wide floating telemetry window (APK)',
    icon: 'picture_in_picture_alt',
    iconBgClass: 'bg-primary-tint',
    iconTextClass: 'text-primary',
    group: 'system',
    granted: true,
  },
  {
    id: 'all-files',
    title: 'All Files Access',
    description: 'Scan /storage/emulated/0 large files (APK)',
    icon: 'folder_open',
    iconBgClass: 'bg-secondary-container',
    iconTextClass: 'text-on-secondary-container',
    group: 'system',
    granted: false,
  },
  {
    id: 'network-usage',
    title: 'Network Usage',
    description: 'Read per-app Wi-Fi & mobile bytes (APK)',
    icon: 'data_usage',
    iconBgClass: 'bg-secondary-container',
    iconTextClass: 'text-on-secondary-container',
    group: 'system',
    granted: true,
  },
  {
    id: 'shizuku',
    title: 'Shizuku Access',
    description: 'ADB-level process & cache control (APK)',
    icon: 'terminal',
    iconBgClass: 'bg-warning-container',
    iconTextClass: 'text-on-warning-container',
    group: 'elevated',
    granted: false,
  },
  {
    id: 'root',
    title: 'Root Access',
    description: 'Kernel thermal sensors & force stop (APK)',
    icon: 'admin_panel_settings',
    iconBgClass: 'bg-error-container',
    iconTextClass: 'text-on-error-container',
    group: 'elevated',
    granted: false,
  },
];

const DEFAULT_FLOATING_PREFS: FloatingPrefs = {
  showCpu: true,
  showRam: true,
  showNet: true,
  showBattery: true,
  opacity: 85,
  compactPill: false,
  snapToEdges: true,
};

function formatDurationSeconds(sec: number, suffix: string): string {
  if (!Number.isFinite(sec) || sec <= 0) return 'Calculating...';
  const totalMin = Math.round(sec / 60);
  const h = Math.floor(totalMin / 60);
  const m = totalMin % 60;
  if (h > 0) return `~${h}h ${m}m ${suffix}`;
  return `~${m}m ${suffix}`;
}

function formatSessionUptime(ms: number): string {
  const totalSec = Math.max(0, Math.floor(ms / 1000));
  const h = Math.floor(totalSec / 3600);
  const m = Math.floor((totalSec % 3600) / 60);
  const s = totalSec % 60;
  if (h > 0) return `${h}h ${m}m ${s}s`;
  if (m > 0) return `${m}m ${s}s`;
  return `${s}s`;
}

function parseInitialDeviceInfo(): TelemetrySnapshot['deviceInfo'] {
  if (typeof navigator === 'undefined') {
    return {
      model: 'Unknown Device',
      manufacturer: 'Unknown',
      osLabel: 'Web',
      architecture: 'Unknown',
      logicalCores: 0,
      deviceMemoryGb: null,
      screenResolution: '0 × 0',
      dpr: 1,
      refreshRateHz: 60,
      userAgentVersion: 'WebEngine',
      sessionUptime: '0s',
      kernelVersion: null,
      buildId: null,
      securityPatch: null,
      selinuxStatus: null,
      socName: null,
    };
  }

  const nav = navigator as NavigatorExtended;
  const ua = nav.userAgent || '';
  const androidMatch = ua.match(/Android\s+([0-9.]+)/i);
  const modelMatch = ua.match(/Android\s+[0-9.]+;\s*([^;)]+)/i);
  const chromeMatch = ua.match(/Chrome\/([0-9.]+)/i);

  const rawModel = modelMatch?.[1]?.replace(/\s*Build\/.*/i, '').trim();
  const dpr = typeof window !== 'undefined' ? window.devicePixelRatio || 1 : 1;
  const pxW = typeof screen !== 'undefined' ? Math.round(screen.width * dpr) : 0;
  const pxH = typeof screen !== 'undefined' ? Math.round(screen.height * dpr) : 0;

  let osLabel = nav.platform || 'Browser';
  if (androidMatch) osLabel = `Android ${androidMatch[1]}`;
  else if (/Linux/i.test(ua)) osLabel = 'Linux';
  else if (/Mac OS/i.test(ua)) osLabel = 'macOS';
  else if (/Windows/i.test(ua)) osLabel = 'Windows';

  return {
    model: rawModel && rawModel !== 'K' ? rawModel : androidMatch ? 'Android Device' : 'Desktop / Browser',
    manufacturer: androidMatch ? 'Android' : nav.vendor || 'Browser',
    osLabel,
    architecture: /arm|aarch64/i.test(ua) ? 'arm64-v8a' : /x86_64|win64|x64/i.test(ua) ? 'x86_64' : 'Unknown',
    logicalCores: nav.hardwareConcurrency || 0,
    deviceMemoryGb: typeof nav.deviceMemory === 'number' ? nav.deviceMemory : null,
    screenResolution: `${pxW} × ${pxH}`,
    dpr: Number(dpr.toFixed(2)),
    refreshRateHz: 60,
    userAgentVersion: chromeMatch ? `Chromium ${chromeMatch[1]}` : 'WebView',
    sessionUptime: '0s',
    kernelVersion: null,
    buildId: null,
    securityPatch: null,
    selinuxStatus: null,
    socName: null,
  };
}

function getInitialSnapshot(): TelemetrySnapshot {
  const nav = typeof navigator !== 'undefined' ? (navigator as NavigatorExtended) : null;
  const conn = nav ? nav.connection || nav.mozConnection || nav.webkitConnection : undefined;
  const mem =
    typeof performance !== 'undefined'
      ? (performance as Performance & { memory?: PerformanceMemoryLike }).memory
      : undefined;
  const deviceMem = typeof nav?.deviceMemory === 'number' ? nav.deviceMemory : null;
  const selfRamMb = mem ? Number((mem.usedJSHeapSize / (1024 * 1024)).toFixed(1)) : null;
  const jsHeapTotalMb = mem ? Number((mem.totalJSHeapSize / (1024 * 1024)).toFixed(1)) : null;
  const jsHeapLimitMb = mem ? Number((mem.jsHeapSizeLimit / (1024 * 1024)).toFixed(0)) : null;
  const downlinkMbps = typeof conn?.downlink === 'number' ? conn.downlink : null;
  const downKbps = downlinkMbps !== null ? Math.round((downlinkMbps * 1000) / 8) : 0;

  return {
    source: typeof window !== 'undefined' && window.SysmainNative?.getSnapshotJson ? 'native-bridge' : 'web-api',
    selfCpu: 0,
    selfRamMb,
    jsHeapTotalMb,
    jsHeapLimitMb,

    cpuTotal: 0,
    cpuTempC: null,
    logicalCores: nav?.hardwareConcurrency || 0,
    coreFreqsMhz: null,
    coreLoadsPct: null,

    ramTotalGb: deviceMem,
    ramUsedGb: null,
    ramPct:
      mem && mem.jsHeapSizeLimit > 0
        ? Math.min(100, Math.max(1, Math.round((mem.usedJSHeapSize / mem.jsHeapSizeLimit) * 100)))
        : null,
    ramCachedGb: null,
    ramSwapText: null,

    webStorageUsedMb: null,
    webStorageQuotaGb: null,
    webStoragePct: null,
    nativeStorageTotalGb: null,
    nativeStorageUsedGb: null,
    nativeStorageAppsGb: null,
    nativeStorageSystemGb: null,
    nativeStorageMediaGb: null,
    nativeStorageCacheGb: null,

    batterySupported: typeof nav?.getBattery === 'function',
    batteryPct: null,
    batteryCharging: null,
    batteryRemainingText: typeof nav?.getBattery === 'function' ? 'Reading battery...' : 'Unavailable in browser',
    batteryMa: null,
    batteryWatts: null,
    batteryTempC: null,
    batteryVoltage: null,
    batteryHealthPct: null,
    batteryDesignMah: null,

    netOnline: typeof navigator !== 'undefined' ? navigator.onLine : true,
    netTypeLabel: conn?.type ? conn.type.toUpperCase() : conn?.effectiveType ? conn.effectiveType.toUpperCase() : 'UNKNOWN',
    netEffectiveType: conn?.effectiveType ? conn.effectiveType.toUpperCase() : 'N/A',
    netDownlinkMbps: downlinkMbps,
    netDownKbps: downKbps,
    netUpKbps: 0,
    netLatencyMs: typeof conn?.rtt === 'number' && conn.rtt > 0 ? conn.rtt : null,
    netSaveData: Boolean(conn?.saveData),
    wifiSsid: null,
    wifiLinkMbps: null,
    wifiRssiDbm: null,
    localIp: null,
    gatewayIp: null,
    dnsServers: null,

    cpuHistory: { '15s': [68], '30s': [68], '1m': [68] },
    ramHistory: { '15s': [65], '30s': [65], '1m': [65] },
    batteryHistory: { '6h': [35], '12h': [35], '24h': [35], '1w': [35] },
    netHistory: {
      '15s': { total: [66], down: [66], up: [68] },
      '30s': { total: [66], down: [66], up: [68] },
      '1m': { total: [66], down: [66], up: [68] },
    },
    deviceInfo: parseInitialDeviceInfo(),
  };
}

interface TelemetryContextValue {
  route: AppRoute;
  setRoute: (route: AppRoute) => void;
  previousRoute: AppRoute;
  navigateTo: (route: AppRoute, tab?: MainTab) => void;
  goBack: () => void;
  activeTab: MainTab;
  setActiveTab: (tab: MainTab) => void;

  themePreference: ThemePreference;
  setThemePreference: (theme: ThemePreference) => void;
  isDark: boolean;

  tempUnit: TempUnit;
  setTempUnit: (unit: TempUnit) => void;
  formatTemp: (celsius: number | null, decimals?: number) => string;

  netUnit: NetUnit;
  setNetUnit: (unit: NetUnit) => void;
  formatSpeed: (kbps: number, compact?: boolean) => string;

  keepScreenOn: boolean;
  setKeepScreenOn: (val: boolean) => void;

  operationMode: OperationMode;
  setOperationMode: (mode: OperationMode) => void;
  toggleOperationMode: () => void;

  permissions: PermissionItem[];
  togglePermission: (id: string) => void;
  grantedCount: number;

  processes: ProcessItem[];
  forceStopProcess: (id: string) => void;
  boostSelectedProcesses: (ids: string[]) => void;

  cacheCleared: boolean;
  clearAppCache: () => void;
  largeFiles: LargeFileItem[];
  toggleLargeFileCheck: (id: string) => void;
  deleteCheckedLargeFiles: () => void;
  storageApps: StorageAppItem[];

  floatingOpen: boolean;
  setFloatingOpen: (open: boolean) => void;
  floatingPrefs: FloatingPrefs;
  updateFloatingPrefs: (patch: Partial<FloatingPrefs>) => void;

  resetPreferences: () => void;
  telemetry: TelemetrySnapshot;
  completeOnboarding: () => void;
}

const TelemetryContext = createContext<TelemetryContextValue | null>(null);

function loadJson<T>(key: string, fallback: T): T {
  try {
    const raw = localStorage.getItem(key);
    if (!raw) return fallback;
    return JSON.parse(raw) as T;
  } catch {
    return fallback;
  }
}

function appendSeries(arr: number[], yVal: number, maxLen: number): number[] {
  const clamped = Math.max(4, Math.min(68, Math.round(yVal)));
  const next = [...arr, clamped];
  return next.length > maxLen ? next.slice(next.length - maxLen) : next;
}

export function TelemetryProvider({ children }: { children: React.ReactNode }) {
  const [route, setRouteState] = useState<AppRoute>(() => {
    try {
      return localStorage.getItem('sysmain_onboarded') === 'true'
        ? 'dashboard'
        : 'welcome';
    } catch {
      return 'welcome';
    }
  });
  const [previousRoute, setPreviousRoute] = useState<AppRoute>('dashboard');
  const [activeTab, setActiveTab] = useState<MainTab>('summary');

  const [themePreference, setThemePreferenceState] = useState<ThemePreference>(() =>
    loadJson<ThemePreference>('sysmain_theme', 'light')
  );
  const [systemPrefersDark, setSystemPrefersDark] = useState<boolean>(() => {
    if (typeof window !== 'undefined' && window.matchMedia) {
      return window.matchMedia('(prefers-color-scheme: dark)').matches;
    }
    return false;
  });

  const [tempUnit, setTempUnitState] = useState<TempUnit>(() =>
    loadJson<TempUnit>('sysmain_temp_unit', 'C')
  );
  const [netUnit, setNetUnitState] = useState<NetUnit>(() =>
    loadJson<NetUnit>('sysmain_net_unit', 'KB/s')
  );
  const [keepScreenOn, setKeepScreenOnState] = useState<boolean>(() =>
    loadJson<boolean>('sysmain_keep_screen_on', false)
  );
  const [operationMode, setOperationModeState] = useState<OperationMode>(() =>
    loadJson<OperationMode>('sysmain_op_mode', 'native')
  );

  const [permissions, setPermissions] = useState<PermissionItem[]>(() => {
    const saved = loadJson<boolean[] | null>('sysmain_permissions', null);
    if (Array.isArray(saved) && saved.length === INITIAL_PERMISSIONS.length) {
      return INITIAL_PERMISSIONS.map((p, idx) => ({
        ...p,
        granted: Boolean(saved[idx]),
      }));
    }
    return INITIAL_PERMISSIONS;
  });

  const [nativeProcesses, setNativeProcesses] = useState<ProcessItem[] | null>(null);
  const [cacheCleared, setCacheCleared] = useState<boolean>(false);
  const [largeFiles, setLargeFiles] = useState<LargeFileItem[]>([]);
  const [storageApps, setStorageApps] = useState<StorageAppItem[]>([]);

  const [floatingOpen, setFloatingOpen] = useState(false);
  const [floatingPrefs, setFloatingPrefs] = useState<FloatingPrefs>(() =>
    loadJson<FloatingPrefs>('sysmain_floating_prefs', DEFAULT_FLOATING_PREFS)
  );

  const [telemetry, setTelemetry] = useState<TelemetrySnapshot>(getInitialSnapshot);

  // Refs for real frame rate, event-loop load, network timing, and resource transfer bytes
  const frameCountRef = useRef(0);
  const slowFramesRef = useRef(0);
  const lastFrameTsRef = useRef(0);
  const lastTickTsRef = useRef(typeof performance !== 'undefined' ? performance.now() : Date.now());
  const measuredHzRef = useRef(60);
  const measuredLatencyRef = useRef<number | null>(null);
  const lastResourceBytesRef = useRef(0);
  const batteryMgrRef = useRef<BatteryManagerLike | null>(null);

  useEffect(() => {
    if (!window.matchMedia) return;
    const mq = window.matchMedia('(prefers-color-scheme: dark)');
    const handler = (e: MediaQueryListEvent) => setSystemPrefersDark(e.matches);
    if (typeof mq.addEventListener === 'function') {
      mq.addEventListener('change', handler);
      return () => mq.removeEventListener('change', handler);
    }
    mq.addListener(handler);
    return () => mq.removeListener(handler);
  }, []);

  const isDark =
    themePreference === 'dark' ||
    (themePreference === 'auto' && systemPrefersDark);

  useEffect(() => {
    document.documentElement.classList.toggle('dark', isDark);
    const meta = document.querySelector('meta[name="theme-color"]');
    if (meta) {
      meta.setAttribute('content', isDark ? '#0D0F14' : '#FAF8FF');
    }
  }, [isDark]);

  // Screen Wake Lock when Keep Screen On is enabled
  useEffect(() => {
    if (!keepScreenOn) return;
    let active = true;
    let sentinel: { release: () => Promise<void> } | null = null;
    const nav = navigator as Navigator & {
      wakeLock?: { request: (type: 'screen') => Promise<{ release: () => Promise<void> }> };
    };
    if (nav.wakeLock?.request) {
      nav.wakeLock
        .request('screen')
        .then((s) => {
          if (active) sentinel = s;
          else s.release().catch(() => {});
        })
        .catch(() => {});
    }
    return () => {
      active = false;
      sentinel?.release().catch(() => {});
    };
  }, [keepScreenOn]);

  // Query real high-entropy device info (model, Android version, architecture) + Notification permission
  useEffect(() => {
    const nav = navigator as NavigatorExtended;
    if (nav.userAgentData?.getHighEntropyValues) {
      nav.userAgentData
        .getHighEntropyValues([
          'model',
          'platform',
          'platformVersion',
          'architecture',
          'bitness',
          'uaFullVersion',
        ])
        .then((vals) => {
          setTelemetry((prev) => {
            const osLabel =
              vals.platform && vals.platformVersion
                ? `${vals.platform} ${vals.platformVersion.split('.')[0]}`
                : prev.deviceInfo.osLabel;
            const arch = vals.architecture
              ? `${vals.architecture}${vals.bitness === '64' ? '-v8a' : ''}`
              : prev.deviceInfo.architecture;
            return {
              ...prev,
              deviceInfo: {
                ...prev.deviceInfo,
                model: vals.model || prev.deviceInfo.model,
                osLabel,
                architecture: arch,
                userAgentVersion: vals.uaFullVersion
                  ? `Chromium ${vals.uaFullVersion}`
                  : prev.deviceInfo.userAgentVersion,
              },
            };
          });
        })
        .catch(() => {});
    }

    if (typeof Notification !== 'undefined') {
      const granted = Notification.permission === 'granted';
      setPermissions((prev) =>
        prev.map((p) => (p.id === 'notifications' ? { ...p, granted } : p))
      );
    }
  }, []);

  // Real Battery Status API subscription (Android Chrome / WebView)
  useEffect(() => {
    const nav = navigator as NavigatorExtended;
    if (typeof nav.getBattery !== 'function') return;

    let mounted = true;
    let batRef: BatteryManagerLike | null = null;

    const syncBattery = (bat: BatteryManagerLike) => {
      if (!mounted) return;
      const pct = Math.round(bat.level * 100);
      let remaining = 'Calculating...';
      if (bat.charging) {
        remaining = pct >= 100 ? 'Fully charged' : formatDurationSeconds(bat.chargingTime, 'to full');
      } else {
        remaining = formatDurationSeconds(bat.dischargingTime, 'remaining');
      }
      const y = 70 - (pct / 100) * 62;
      setTelemetry((prev) => ({
        ...prev,
        batterySupported: true,
        batteryPct: pct,
        batteryCharging: bat.charging,
        batteryRemainingText: remaining,
        batteryHistory: {
          '6h': appendSeries(prev.batteryHistory['6h'], y, 24),
          '12h': appendSeries(prev.batteryHistory['12h'], y, 24),
          '24h': appendSeries(prev.batteryHistory['24h'], y, 24),
          '1w': appendSeries(prev.batteryHistory['1w'], y, 24),
        },
      }));
    };

    const onChange = () => {
      if (batRef) syncBattery(batRef);
    };

    nav
      .getBattery()
      .then((bat) => {
        if (!mounted) return;
        batRef = bat;
        batteryMgrRef.current = bat;
        syncBattery(bat);
        bat.addEventListener('levelchange', onChange);
        bat.addEventListener('chargingchange', onChange);
        bat.addEventListener('chargingtimechange', onChange);
        bat.addEventListener('dischargingtimechange', onChange);
      })
      .catch(() => {});

    return () => {
      mounted = false;
      if (batRef) {
        batRef.removeEventListener('levelchange', onChange);
        batRef.removeEventListener('chargingchange', onChange);
        batRef.removeEventListener('chargingtimechange', onChange);
        batRef.removeEventListener('dischargingtimechange', onChange);
      }
    };
  }, []);

  // Real Storage Manager API estimate
  const refreshStorageEstimate = useCallback(() => {
    if (!navigator.storage?.estimate) return;
    navigator.storage
      .estimate()
      .then((est) => {
        const usage = est.usage ?? 0;
        const quota = est.quota ?? 0;
        const usedMb = Number((usage / (1024 * 1024)).toFixed(2));
        const quotaGb = Number((quota / (1024 * 1024 * 1024)).toFixed(1));
        const pct = quota > 0 ? Math.min(100, Math.round((usage / quota) * 100)) : 0;
        setTelemetry((prev) => ({
          ...prev,
          webStorageUsedMb: usedMb,
          webStorageQuotaGb: quotaGb,
          webStoragePct: pct,
        }));
      })
      .catch(() => {});
  }, []);

  useEffect(() => {
    refreshStorageEstimate();
    const id = window.setInterval(refreshStorageEstimate, 5000);
    return () => window.clearInterval(id);
  }, [refreshStorageEstimate]);

  // Real Network Information API + live online/offline + live RTT ping
  useEffect(() => {
    const nav = navigator as NavigatorExtended;
    const conn = nav.connection || nav.mozConnection || nav.webkitConnection;

    const syncNet = () => {
      const downlink = typeof conn?.downlink === 'number' ? conn.downlink : null;
      const rtt = typeof conn?.rtt === 'number' && conn.rtt > 0 ? conn.rtt : measuredLatencyRef.current;
      const rawType = conn?.type || conn?.effectiveType || (navigator.onLine ? 'Online' : 'Offline');
      setTelemetry((prev) => ({
        ...prev,
        netOnline: navigator.onLine,
        netTypeLabel: rawType.toUpperCase(),
        netEffectiveType: conn?.effectiveType ? conn.effectiveType.toUpperCase() : 'N/A',
        netDownlinkMbps: downlink,
        netLatencyMs: rtt,
        netSaveData: Boolean(conn?.saveData),
      }));
    };

    const measurePing = () => {
      if (!navigator.onLine) return;
      const t0 = performance.now();
      fetch(window.location.pathname, { method: 'HEAD', cache: 'no-store' })
        .then(() => {
          measuredLatencyRef.current = Math.max(1, Math.round(performance.now() - t0));
          syncNet();
        })
        .catch(() => {});
    };

    syncNet();
    measurePing();
    const pingTimer = window.setInterval(measurePing, 5000);

    window.addEventListener('online', syncNet);
    window.addEventListener('offline', syncNet);
    conn?.addEventListener?.('change', syncNet);

    return () => {
      window.clearInterval(pingTimer);
      window.removeEventListener('online', syncNet);
      window.removeEventListener('offline', syncNet);
      conn?.removeEventListener?.('change', syncNet);
    };
  }, []);

  // Real requestAnimationFrame loop to sample live display Hz & main-thread frame load
  useEffect(() => {
    let rafId = 0;
    const tickRaf = (ts: number) => {
      if (lastFrameTsRef.current > 0) {
        const dt = ts - lastFrameTsRef.current;
        const expected = 1000 / Math.max(30, measuredHzRef.current);
        if (dt > expected * 1.45) {
          slowFramesRef.current += 1;
        }
      }
      lastFrameTsRef.current = ts;
      frameCountRef.current += 1;
      rafId = window.requestAnimationFrame(tickRaf);
    };
    rafId = window.requestAnimationFrame(tickRaf);
    return () => window.cancelAnimationFrame(rafId);
  }, []);

  // 1-second live sampling loop (real JS heap, rAF load, network resource transfer, uptime + native APK bridge if present)
  useEffect(() => {
    const timer = window.setInterval(() => {
      const now = performance.now();
      const elapsed = Math.max(200, now - lastTickTsRef.current);
      lastTickTsRef.current = now;

      const frames = frameCountRef.current;
      const slowFrames = slowFramesRef.current;
      frameCountRef.current = 0;
      slowFramesRef.current = 0;

      const fps = Math.round((frames * 1000) / elapsed);
      if (fps >= 24 && fps <= 240) {
        measuredHzRef.current = fps;
      }

      // Real main-thread busy estimate from timer drift + dropped frames
      const timerDriftMs = Math.max(0, elapsed - 1000);
      const slowRatio = frames > 0 ? (slowFrames / frames) * 100 : 0;
      const liveThreadLoad = Math.min(100, Math.round(timerDriftMs * 0.4 + slowRatio * 0.8 + 2));

      // Real JS heap memory
      const mem = (performance as Performance & { memory?: PerformanceMemoryLike }).memory;
      const selfRamMb = mem ? Number((mem.usedJSHeapSize / (1024 * 1024)).toFixed(1)) : null;
      const jsHeapTotalMb = mem ? Number((mem.totalJSHeapSize / (1024 * 1024)).toFixed(1)) : null;
      const jsHeapLimitMb = mem ? Number((mem.jsHeapSizeLimit / (1024 * 1024)).toFixed(0)) : null;

      // Real transferred bytes from Resource Timing entries
      let resourceBytesTotal = 0;
      try {
        const entries = performance.getEntriesByType('resource') as PerformanceResourceTiming[];
        for (let i = 0; i < entries.length; i += 1) {
          resourceBytesTotal += entries[i].transferSize || 0;
        }
      } catch {
        // ignore
      }
      const deltaBytes = Math.max(0, resourceBytesTotal - lastResourceBytesRef.current);
      lastResourceBytesRef.current = resourceBytesTotal;
      const measuredTransferKbps = Number(((deltaBytes / 1024) * (1000 / elapsed)).toFixed(1));

      // Check optional Android APK native bridge
      let native: NativeBridgePayload | null = null;
      if (window.SysmainNative?.getSnapshotJson) {
        try {
          const raw = window.SysmainNative.getSnapshotJson();
          if (raw) native = JSON.parse(raw) as NativeBridgePayload;
        } catch {
          native = null;
        }
      }

      if (native?.processes) setNativeProcesses(native.processes);
      if (native?.largeFiles) {
        setLargeFiles((prev) => {
          const checkedSet = new Set(prev.filter((f) => f.checked).map((f) => f.path));
          return native!.largeFiles!.map((f) => ({ ...f, checked: checkedSet.has(f.path) }));
        });
      }
      if (native?.storageApps) setStorageApps(native.storageApps);
      if (native?.permissions) {
        const nativePerms = native.permissions;
        setPermissions((prev) => {
          let changed = false;
          const next = prev.map((p) => {
            const val = nativePerms[p.id];
            if (typeof val === 'boolean' && val !== p.granted) {
              changed = true;
              return { ...p, granted: val };
            }
            return p;
          });
          return changed ? next : prev;
        });
      }

      setTelemetry((prev) => {
        const cpuTotal = typeof native?.cpuTotal === 'number' ? Math.round(native.cpuTotal) : liveThreadLoad;
        const ramUsedGb =
          typeof native?.ramUsedGb === 'number' ? Number(native.ramUsedGb.toFixed(1)) : prev.ramUsedGb;
        const ramTotalGb =
          typeof native?.ramTotalGb === 'number' ? native.ramTotalGb : prev.ramTotalGb;
        const ramPct =
          typeof native?.ramUsedGb === 'number' && ramTotalGb && ramTotalGb > 0
            ? Math.min(100, Math.round((native.ramUsedGb / ramTotalGb) * 100))
            : mem && mem.jsHeapSizeLimit > 0
              ? Math.min(100, Math.max(1, Math.round((mem.usedJSHeapSize / mem.jsHeapSizeLimit) * 100)))
              : prev.ramPct;

        const conn =
          (navigator as NavigatorExtended).connection ||
          (navigator as NavigatorExtended).mozConnection ||
          (navigator as NavigatorExtended).webkitConnection;
        const downlinkMbps = typeof conn?.downlink === 'number' ? conn.downlink : prev.netDownlinkMbps;
        const capDownKbps =
          typeof native?.netDownKbps === 'number'
            ? native.netDownKbps
            : measuredTransferKbps > 0
              ? Math.round(measuredTransferKbps)
              : downlinkMbps !== null
                ? Math.round((downlinkMbps * 1000) / 8)
                : 0;
        const upKbps = typeof native?.netUpKbps === 'number' ? native.netUpKbps : 0;
        const totalKbps = capDownKbps + upKbps;

        const cpuY = 70 - (cpuTotal / 100) * 62;
        const ramY = ramPct !== null ? 70 - (ramPct / 100) * 62 : 66;
        const netScaleMax = Math.max(1000, totalKbps);
        const netTotalY = 66 - (totalKbps / netScaleMax) * 56;
        const netDownY = 66 - (capDownKbps / netScaleMax) * 56;
        const netUpY = 66 - (upKbps / netScaleMax) * 56;

        const batWatts =
          typeof native?.batteryMa === 'number' && typeof native?.batteryVoltageV === 'number'
            ? Number(((Math.abs(native.batteryMa) * native.batteryVoltageV) / 1000).toFixed(1))
            : prev.batteryWatts;

        return {
          ...prev,
          source: native ? 'native-bridge' : 'web-api',
          selfCpu: liveThreadLoad,
          selfRamMb,
          jsHeapTotalMb,
          jsHeapLimitMb,

          cpuTotal,
          cpuTempC: typeof native?.cpuTempC === 'number' ? native.cpuTempC : null,
          coreFreqsMhz: native?.coreFreqsMhz ?? null,
          coreLoadsPct: native?.coreLoadsPct ?? null,

          ramTotalGb,
          ramUsedGb,
          ramPct,
          ramCachedGb: typeof native?.ramCachedGb === 'number' ? native.ramCachedGb : null,
          ramSwapText: native?.ramSwapText ?? null,

          nativeStorageTotalGb: native?.storageTotalGb ?? null,
          nativeStorageUsedGb: native?.storageUsedGb ?? null,
          nativeStorageAppsGb: native?.storageAppsGb ?? null,
          nativeStorageSystemGb: native?.storageSystemGb ?? null,
          nativeStorageMediaGb: native?.storageMediaGb ?? null,
          nativeStorageCacheGb: native?.storageCacheGb ?? null,

          batteryPct: typeof native?.batteryPct === 'number' ? native.batteryPct : prev.batteryPct,
          batteryCharging:
            typeof native?.batteryCharging === 'boolean' ? native.batteryCharging : prev.batteryCharging,
          batteryRemainingText: native?.batteryRemainingText ?? prev.batteryRemainingText,
          batteryMa: typeof native?.batteryMa === 'number' ? native.batteryMa : null,
          batteryWatts: batWatts,
          batteryTempC: typeof native?.batteryTempC === 'number' ? native.batteryTempC : null,
          batteryVoltage: typeof native?.batteryVoltageV === 'number' ? native.batteryVoltageV : null,
          batteryHealthPct: typeof native?.batteryHealthPct === 'number' ? native.batteryHealthPct : null,
          batteryDesignMah: typeof native?.batteryDesignMah === 'number' ? native.batteryDesignMah : null,

          netDownlinkMbps: downlinkMbps,
          netDownKbps: capDownKbps,
          netUpKbps: upKbps,
          netLatencyMs:
            typeof native?.netLatencyMs === 'number'
              ? native.netLatencyMs
              : typeof conn?.rtt === 'number' && conn.rtt > 0
                ? conn.rtt
                : measuredLatencyRef.current,
          wifiSsid: native?.wifiSsid ?? null,
          wifiLinkMbps: native?.wifiLinkMbps ?? null,
          wifiRssiDbm: native?.wifiRssiDbm ?? null,
          localIp: native?.localIp ?? null,
          gatewayIp: native?.gatewayIp ?? null,
          dnsServers: native?.dnsServers ?? null,

          cpuHistory: {
            '15s': appendSeries(prev.cpuHistory['15s'], cpuY, 15),
            '30s': appendSeries(prev.cpuHistory['30s'], cpuY, 30),
            '1m': appendSeries(prev.cpuHistory['1m'], cpuY, 60),
          },
          ramHistory: {
            '15s': appendSeries(prev.ramHistory['15s'], ramY, 15),
            '30s': appendSeries(prev.ramHistory['30s'], ramY, 30),
            '1m': appendSeries(prev.ramHistory['1m'], ramY, 60),
          },
          netHistory: {
            '15s': {
              total: appendSeries(prev.netHistory['15s'].total, netTotalY, 15),
              down: appendSeries(prev.netHistory['15s'].down, netDownY, 15),
              up: appendSeries(prev.netHistory['15s'].up, netUpY, 15),
            },
            '30s': {
              total: appendSeries(prev.netHistory['30s'].total, netTotalY, 30),
              down: appendSeries(prev.netHistory['30s'].down, netDownY, 30),
              up: appendSeries(prev.netHistory['30s'].up, netUpY, 30),
            },
            '1m': {
              total: appendSeries(prev.netHistory['1m'].total, netTotalY, 60),
              down: appendSeries(prev.netHistory['1m'].down, netDownY, 60),
              up: appendSeries(prev.netHistory['1m'].up, netUpY, 60),
            },
          },
          deviceInfo: {
            ...prev.deviceInfo,
            model: native?.deviceModel ?? prev.deviceInfo.model,
            manufacturer: native?.deviceManufacturer ?? prev.deviceInfo.manufacturer,
            osLabel: native?.androidVersion ?? prev.deviceInfo.osLabel,
            refreshRateHz: measuredHzRef.current,
            sessionUptime: formatSessionUptime(now),
            kernelVersion: native?.kernelVersion ?? null,
            buildId: native?.buildId ?? null,
            securityPatch: native?.securityPatch ?? null,
            selinuxStatus: native?.selinuxStatus ?? null,
            socName: native?.socName ?? null,
          },
        };
      });
    }, 1000);

    return () => window.clearInterval(timer);
  }, []);

  // Live Self process + any native bridge processes
  const processes: ProcessItem[] = useMemo(() => {
    const selfProc: ProcessItem = {
      id: 'sysmain-self',
      name: 'SYSMAIN (Self)',
      packageName: 'com.sysmain.monitor',
      pid: 0,
      category: 'user',
      cpu: telemetry.selfCpu,
      ramMb: telemetry.selfRamMb ?? 0,
      statusLabel: 'Active WebView',
      statusTone: 'primary',
      uptime: telemetry.deviceInfo.sessionUptime,
      icon: 'monitoring',
      iconBgClass: 'bg-primary',
      iconTextClass: 'text-on-primary',
      canForceStop: false,
      isSelf: true,
      version: telemetry.deviceInfo.userAgentVersion,
      uid: 0,
      threads: telemetry.logicalCores || 1,
    };

    if (nativeProcesses && nativeProcesses.length > 0) {
      return [selfProc, ...nativeProcesses.filter((p) => !p.isSelf)];
    }
    return [selfProc];
  }, [nativeProcesses, telemetry.deviceInfo.sessionUptime, telemetry.deviceInfo.userAgentVersion, telemetry.logicalCores, telemetry.selfCpu, telemetry.selfRamMb]);

  const setRoute = useCallback(
    (next: AppRoute) => {
      setPreviousRoute(route);
      setRouteState(next);
    },
    [route]
  );

  const navigateTo = useCallback(
    (next: AppRoute, tab?: MainTab) => {
      setPreviousRoute(route);
      setRouteState(next);
      if (tab) setActiveTab(tab);
    },
    [route]
  );

  const goBack = useCallback(() => {
    if (route === 'permissions') {
      setRouteState('settings');
      return;
    }
    if (route === 'settings') {
      setRouteState('dashboard');
      return;
    }
    setRouteState(previousRoute === route ? 'dashboard' : previousRoute);
  }, [route, previousRoute]);

  const completeOnboarding = useCallback(() => {
    try {
      localStorage.setItem('sysmain_onboarded', 'true');
    } catch {
      // ignore
    }
    setRouteState('dashboard');
    setActiveTab('summary');
  }, []);

  const setThemePreference = useCallback((theme: ThemePreference) => {
    setThemePreferenceState(theme);
    try {
      localStorage.setItem('sysmain_theme', JSON.stringify(theme));
    } catch {
      // ignore
    }
  }, []);

  const setTempUnit = useCallback((unit: TempUnit) => {
    setTempUnitState(unit);
    try {
      localStorage.setItem('sysmain_temp_unit', JSON.stringify(unit));
    } catch {
      // ignore
    }
  }, []);

  const formatTemp = useCallback(
    (celsius: number | null, decimals = 1) => {
      if (celsius === null || Number.isNaN(celsius)) return '—';
      if (tempUnit === 'F') {
        const f = (celsius * 9) / 5 + 32;
        return `${f.toFixed(decimals)}°F`;
      }
      return `${celsius.toFixed(decimals)}°C`;
    },
    [tempUnit]
  );

  const setNetUnit = useCallback((unit: NetUnit) => {
    setNetUnitState(unit);
    try {
      localStorage.setItem('sysmain_net_unit', JSON.stringify(unit));
    } catch {
      // ignore
    }
  }, []);

  const formatSpeed = useCallback(
    (kbps: number, compact = false) => {
      if (netUnit === 'Mbps') {
        const mbps = (kbps * 8) / 1000;
        return compact ? `${mbps.toFixed(1)}Mbps` : `${mbps.toFixed(2)} Mbps`;
      }
      return compact ? `${Math.round(kbps)}KB/s` : `${Math.round(kbps)} KB/s`;
    },
    [netUnit]
  );

  const setKeepScreenOn = useCallback((val: boolean) => {
    setKeepScreenOnState(val);
    try {
      localStorage.setItem('sysmain_keep_screen_on', JSON.stringify(val));
    } catch {
      // ignore
    }
  }, []);

  const setOperationMode = useCallback((mode: OperationMode) => {
    setOperationModeState(mode);
    try {
      localStorage.setItem('sysmain_op_mode', JSON.stringify(mode));
    } catch {
      // ignore
    }
  }, []);

  const toggleOperationMode = useCallback(() => {
    setOperationMode(operationMode === 'native' ? 'shizuku-full' : 'native');
  }, [operationMode, setOperationMode]);

  const togglePermission = useCallback((id: string) => {
    if (window.SysmainNative?.requestPermission) {
      window.SysmainNative.requestPermission(id);
      return;
    }

    if (id === 'notifications' && typeof Notification !== 'undefined' && Notification.permission === 'default') {
      Notification.requestPermission()
        .then((res) => {
          const granted = res === 'granted';
          setPermissions((prev) =>
            prev.map((p) => (p.id === 'notifications' ? { ...p, granted } : p))
          );
        })
        .catch(() => {});
      return;
    }

    setPermissions((prev) => {
      const next = prev.map((p) =>
        p.id === id ? { ...p, granted: !p.granted } : p
      );
      try {
        localStorage.setItem(
          'sysmain_permissions',
          JSON.stringify(next.map((p) => p.granted))
        );
      } catch {
        // ignore
      }
      return next;
    });
  }, []);

  const grantedCount = useMemo(
    () => permissions.filter((p) => p.granted).length,
    [permissions]
  );

  const forceStopProcess = useCallback((id: string) => {
    setNativeProcesses((prev) => {
      if (!prev) return null;
      const target = prev.find((p) => p.id === id);
      if (target) window.SysmainNative?.forceStopPackage?.(target.packageName);
      return prev.filter((p) => p.id !== id);
    });
  }, []);

  const boostSelectedProcesses = useCallback((ids: string[]) => {
    const idSet = new Set(ids);
    setNativeProcesses((prev) => {
      if (!prev) return null;
      prev.forEach((p) => {
        if (idSet.has(p.id) && p.category === 'user' && !p.isSelf) {
          window.SysmainNative?.forceStopPackage?.(p.packageName);
        }
      });
      return prev.filter((p) => !(idSet.has(p.id) && p.category === 'user' && !p.isSelf));
    });
  }, []);

  const clearAppCache = useCallback(() => {
    if (typeof window !== 'undefined' && 'caches' in window) {
      window.caches
        .keys()
        .then((keys) => Promise.all(keys.map((k) => window.caches.delete(k))))
        .then(() => refreshStorageEstimate())
        .catch(() => {});
    }
    window.SysmainNative?.clearCache?.();
    setCacheCleared(true);
  }, [refreshStorageEstimate]);

  const toggleLargeFileCheck = useCallback((id: string) => {
    setLargeFiles((prev) =>
      prev.map((f) => (f.id === id ? { ...f, checked: !f.checked } : f))
    );
  }, []);

  const deleteCheckedLargeFiles = useCallback(() => {
    setLargeFiles((prev) => {
      prev.forEach((f) => {
        if (f.checked) {
          window.SysmainNative?.deleteFile?.(f.path);
        }
      });
      return prev.filter((f) => !f.checked);
    });
  }, []);

  const updateFloatingPrefs = useCallback((patch: Partial<FloatingPrefs>) => {
    setFloatingPrefs((prev) => {
      const next = { ...prev, ...patch };
      try {
        localStorage.setItem('sysmain_floating_prefs', JSON.stringify(next));
      } catch {
        // ignore
      }
      return next;
    });
  }, []);

  const resetPreferences = useCallback(() => {
    setThemePreference('light');
    setTempUnit('C');
    setNetUnit('KB/s');
    setKeepScreenOn(false);
    setOperationMode('native');
    setFloatingPrefs(DEFAULT_FLOATING_PREFS);
    setCacheCleared(false);
    try {
      localStorage.setItem('sysmain_floating_prefs', JSON.stringify(DEFAULT_FLOATING_PREFS));
    } catch {
      // ignore
    }
  }, [setKeepScreenOn, setNetUnit, setOperationMode, setTempUnit, setThemePreference]);

  const value: TelemetryContextValue = {
    route,
    setRoute,
    previousRoute,
    navigateTo,
    goBack,
    activeTab,
    setActiveTab,
    themePreference,
    setThemePreference,
    isDark,
    tempUnit,
    setTempUnit,
    formatTemp,
    netUnit,
    setNetUnit,
    formatSpeed,
    keepScreenOn,
    setKeepScreenOn,
    operationMode,
    setOperationMode,
    toggleOperationMode,
    permissions,
    togglePermission,
    grantedCount,
    processes,
    forceStopProcess,
    boostSelectedProcesses,
    cacheCleared,
    clearAppCache,
    largeFiles,
    toggleLargeFileCheck,
    deleteCheckedLargeFiles,
    storageApps,
    floatingOpen,
    setFloatingOpen,
    floatingPrefs,
    updateFloatingPrefs,
    resetPreferences,
    telemetry,
    completeOnboarding,
  };

  return (
    <TelemetryContext.Provider value={value}>
      {children}
    </TelemetryContext.Provider>
  );
}

export function useTelemetry(): TelemetryContextValue {
  const ctx = useContext(TelemetryContext);
  if (!ctx) {
    throw new Error('useTelemetry must be used within TelemetryProvider');
  }
  return ctx;
}
