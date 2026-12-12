import React, {
  createContext,
  useCallback,
  useContext,
  useEffect,
  useMemo,
  useState,
} from 'react';
import type {
  AppRoute,
  FloatingPrefs,
  LargeFileItem,
  MainTab,
  NetUnit,
  OperationMode,
  PermissionItem,
  ProcessItem,
  TelemetrySnapshot,
  TempUnit,
  ThemePreference,
} from '../types/sysmain';

const INITIAL_PERMISSIONS: PermissionItem[] = [
  {
    id: 'notifications',
    title: 'Notifications',
    description: 'Persistent status & thermal alerts',
    icon: 'notifications',
    iconBgClass: 'bg-primary-tint',
    iconTextClass: 'text-primary',
    group: 'system',
    granted: true,
  },
  {
    id: 'accessibility',
    title: 'Accessibility',
    description: 'Detect active foreground window',
    icon: 'accessibility_new',
    iconBgClass: 'bg-surface-container',
    iconTextClass: 'text-on-surface-variant',
    group: 'system',
    granted: false,
  },
  {
    id: 'usage-access',
    title: 'Usage Access',
    description: 'Per-app CPU, memory & battery stats',
    icon: 'query_stats',
    iconBgClass: 'bg-primary-tint',
    iconTextClass: 'text-primary',
    group: 'system',
    granted: true,
  },
  {
    id: 'overlay',
    title: 'Draw Over Other Apps',
    description: 'Required for floating telemetry window',
    icon: 'picture_in_picture_alt',
    iconBgClass: 'bg-primary-tint',
    iconTextClass: 'text-primary',
    group: 'system',
    granted: true,
  },
  {
    id: 'all-files',
    title: 'All Files Access',
    description: 'Scan large files & reclaimable cache',
    icon: 'folder_open',
    iconBgClass: 'bg-secondary-container',
    iconTextClass: 'text-on-secondary-container',
    group: 'system',
    granted: false,
  },
  {
    id: 'network-usage',
    title: 'Network Usage',
    description: 'Read per-app Wi-Fi & mobile bytes',
    icon: 'data_usage',
    iconBgClass: 'bg-secondary-container',
    iconTextClass: 'text-on-secondary-container',
    group: 'system',
    granted: true,
  },
  {
    id: 'shizuku',
    title: 'Shizuku Access',
    description: 'ADB-level process & cache control',
    icon: 'terminal',
    iconBgClass: 'bg-warning-container',
    iconTextClass: 'text-on-warning-container',
    group: 'elevated',
    granted: false,
  },
  {
    id: 'root',
    title: 'Root Access',
    description: 'Kernel thermal sensors & force stop',
    icon: 'admin_panel_settings',
    iconBgClass: 'bg-error-container',
    iconTextClass: 'text-on-error-container',
    group: 'elevated',
    granted: false,
  },
];

const INITIAL_PROCESSES: ProcessItem[] = [
  {
    id: 'chrome',
    name: 'Chrome',
    packageName: 'com.android.chrome',
    pid: 19402,
    category: 'user',
    cpu: 14.6,
    ramMb: 642,
    statusLabel: 'Foreground',
    statusTone: 'success',
    uptime: '2h 14m',
    icon: 'public',
    iconBgClass: 'bg-primary-tint',
    iconTextClass: 'text-primary',
    canForceStop: true,
    version: '132.0.6834.88',
    uid: 10248,
    threads: 42,
  },
  {
    id: 'systemui',
    name: 'System UI',
    packageName: 'com.android.systemui',
    pid: 2140,
    category: 'system',
    cpu: 7.8,
    ramMb: 318,
    statusLabel: 'Protected',
    statusTone: 'neutral',
    uptime: '4d 11h',
    icon: 'android',
    iconBgClass: 'bg-secondary-container',
    iconTextClass: 'text-on-secondary-container',
    canForceStop: false,
    version: '17-BP2A',
    uid: 10042,
    threads: 28,
  },
  {
    id: 'spotify',
    name: 'Spotify',
    packageName: 'com.spotify.music',
    pid: 21088,
    category: 'user',
    cpu: 5.4,
    ramMb: 284,
    statusLabel: 'Audio Service',
    statusTone: 'primary',
    uptime: '1h 08m',
    icon: 'music_note',
    iconBgClass: 'bg-success-container',
    iconTextClass: 'text-on-success-container',
    canForceStop: true,
    version: '8.9.96.420',
    uid: 10291,
    threads: 19,
  },
  {
    id: 'surfaceflinger',
    name: 'surfaceflinger',
    packageName: '/system/bin/surfaceflinger',
    pid: 912,
    category: 'system',
    cpu: 4.1,
    ramMb: 196,
    statusLabel: 'Protected',
    statusTone: 'neutral',
    uptime: '4d 11h',
    icon: 'layers',
    iconBgClass: 'bg-surface-container',
    iconTextClass: 'text-on-surface-variant',
    canForceStop: false,
    version: 'Native Daemon',
    uid: 1000,
    threads: 14,
  },
  {
    id: 'sysmain',
    name: 'SYSMAIN (Self)',
    packageName: 'com.sysmain.monitor',
    pid: 14820,
    category: 'user',
    cpu: 3.2,
    ramMb: 84,
    statusLabel: 'This App',
    statusTone: 'primary',
    uptime: '18m',
    icon: 'monitoring',
    iconBgClass: 'bg-primary',
    iconTextClass: 'text-on-primary',
    canForceStop: false,
    isSelf: true,
    version: '2.4.0',
    uid: 10315,
    threads: 8,
  },
  {
    id: 'gms',
    name: 'Google Play Services',
    packageName: 'com.google.android.gms',
    pid: 3890,
    category: 'system',
    cpu: 2.4,
    ramMb: 412,
    statusLabel: 'System Service',
    statusTone: 'neutral',
    uptime: '4d 11h',
    icon: 'settings_applications',
    iconBgClass: 'bg-surface-container',
    iconTextClass: 'text-on-surface-variant',
    canForceStop: false,
    version: '24.47.34',
    uid: 10112,
    threads: 54,
  },
  {
    id: 'camera',
    name: 'Camera',
    packageName: 'com.google.android.GoogleCamera',
    pid: 22410,
    category: 'user',
    cpu: 0.9,
    ramMb: 210,
    statusLabel: 'Cached',
    statusTone: 'neutral',
    uptime: '32m',
    icon: 'photo_camera',
    iconBgClass: 'bg-warning-container',
    iconTextClass: 'text-on-warning-container',
    canForceStop: true,
    version: '9.6.080',
    uid: 10204,
    threads: 11,
  },
];

const INITIAL_LARGE_FILES: LargeFileItem[] = [
  {
    id: 'vid',
    name: 'VID_20261204_4K.mp4',
    path: '/DCIM/Camera',
    sizeGb: 3.4,
    sizeLabel: '3.4 GB',
    checked: false,
  },
  {
    id: 'backup',
    name: 'backup_pixel_2026.tar.gz',
    path: '/Download',
    sizeGb: 2.1,
    sizeLabel: '2.1 GB',
    checked: false,
  },
  {
    id: 'gsi',
    name: 'android_17_gsi_arm64.img',
    path: '/Download',
    sizeGb: 1.8,
    sizeLabel: '1.8 GB',
    checked: false,
  },
];

const DEFAULT_FLOATING_PREFS: FloatingPrefs = {
  showCpu: true,
  showRam: true,
  showNet: true,
  showBattery: true,
  opacity: 85,
  compactPill: true,
  snapToEdges: true,
};

const INITIAL_TELEMETRY: TelemetrySnapshot = {
  selfCpu: 3.2,
  selfRamMb: 84,
  cpuTotal: 42,
  cpuTempC: 38.4,
  cores: {
    x3Freq: 2910,
    x3Load: 68,
    a715Freqs: [2.37, 2.15, 1.98],
    a715Loads: [49, 44, 38],
    a510Loads: [32, 29, 24, 18],
  },
  ramUsedGb: 8.2,
  ramPct: 68,
  batteryPct: 78,
  batteryMa: -420,
  batteryWatts: 1.6,
  batteryTempC: 34.2,
  batteryVoltage: 3.92,
  netDownKbps: 384,
  netUpKbps: 42,
  netLatencyMs: 14,
  cpuHistory: {
    '15s': [48, 44, 52, 38, 30, 40, 35, 46, 33, 41, 45],
    '30s': [54, 49, 42, 46, 34, 28, 38, 32, 40, 36, 42],
    '1m': [36, 40, 34, 26, 32, 44, 48, 38, 34, 42, 40],
  },
  ramHistory: {
    '15s': [32, 31, 29, 28, 30, 27, 28],
    '30s': [36, 34, 32, 30, 29, 28, 28],
    '1m': [40, 38, 35, 31, 30, 29, 28],
  },
  batteryHistory: {
    '6h': [18, 21, 24, 27, 30, 32],
    '12h': [14, 18, 22, 26, 29, 32],
    '24h': [10, 24, 36, 20, 26, 32],
    '1w': [22, 16, 38, 14, 44, 32],
  },
  netHistory: {
    '15s': {
      total: [42, 30, 36, 22, 28, 18, 26],
      down: [48, 38, 44, 30, 36, 28, 34],
      up: [62, 58, 60, 54, 58, 52, 56],
    },
    '30s': {
      total: [38, 44, 28, 32, 20, 26, 24],
      down: [44, 50, 36, 40, 28, 34, 32],
      up: [60, 62, 56, 58, 52, 54, 56],
    },
    '1m': {
      total: [50, 36, 40, 26, 32, 22, 28],
      down: [54, 42, 46, 34, 38, 30, 36],
      up: [64, 60, 60, 56, 58, 54, 58],
    },
  },
  batTabDischargePoints: [12, 17, 22, 27, 32],
};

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
  formatTemp: (celsius: number, decimals?: number) => string;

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
  restoreProcesses: () => void;

  cacheCleared: boolean;
  clearAppCache: () => void;
  largeFiles: LargeFileItem[];
  toggleLargeFileCheck: (id: string) => void;
  deleteCheckedLargeFiles: () => void;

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

  const [processes, setProcesses] = useState<ProcessItem[]>(INITIAL_PROCESSES);
  const [cacheCleared, setCacheCleared] = useState<boolean>(() =>
    loadJson<boolean>('sysmain_cache_cleared', false)
  );
  const [largeFiles, setLargeFiles] = useState<LargeFileItem[]>(INITIAL_LARGE_FILES);

  const [floatingOpen, setFloatingOpen] = useState(false);
  const [floatingPrefs, setFloatingPrefs] = useState<FloatingPrefs>(() =>
    loadJson<FloatingPrefs>('sysmain_floating_prefs', DEFAULT_FLOATING_PREFS)
  );

  const [telemetry, setTelemetry] = useState<TelemetrySnapshot>(INITIAL_TELEMETRY);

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
          if (active) {
            sentinel = s;
          } else {
            s.release().catch(() => {});
          }
        })
        .catch(() => {});
    }
    return () => {
      active = false;
      sentinel?.release().catch(() => {});
    };
  }, [keepScreenOn]);

  // Live 1-second telemetry loop
  useEffect(() => {
    const shiftArr = (arr: number[], nextVal: number, min: number, max: number) => {
      const clamped = Math.max(min, Math.min(max, Math.round(nextVal)));
      return [...arr.slice(1), clamped];
    };

    const timer = window.setInterval(() => {
      setTelemetry((prev) => {
        const cpuVal = Math.max(22, Math.min(78, 42 + Math.round((Math.random() - 0.5) * 10)));
        const ramVal = Math.max(58, Math.min(76, 68 + Math.round((Math.random() - 0.5) * 4)));
        const ramGb = Number(((ramVal / 100) * 12).toFixed(1));
        const ma = Math.round(-420 + (Math.random() - 0.5) * 54);
        const voltage = Number((3.92 + (Math.random() - 0.5) * 0.04).toFixed(2));
        const watts = Number(((Math.abs(ma) * voltage) / 1000).toFixed(1));
        const down = Math.max(120, Math.round(342 + (Math.random() - 0.5) * 90));
        const up = Math.max(30, Math.round(84 + (Math.random() - 0.5) * 30));
        const total = down + up;
        const latency = Math.max(9, Math.round(14 + (Math.random() - 0.5) * 4));

        const nextCpuY = 70 - (cpuVal / 100) * 60;
        const nextRamY = 70 - (ramVal / 100) * 62;
        const nextBatY = 32 + (Math.random() - 0.5) * 6;

        const nextNetTotalY = 66 - (total / 1000) * 56;
        const nextNetDownY = 66 - (down / 1000) * 56;
        const nextNetUpY = 66 - (up / 1000) * 56;

        const nextDischargeLast = Math.max(
          18,
          Math.min(44, Math.round(32 + (Math.random() - 0.5) * 4))
        );

        return {
          ...prev,
          selfCpu: Number((3.2 + (Math.random() - 0.5) * 0.8).toFixed(1)),
          selfRamMb: Math.round(84 + (Math.random() - 0.5) * 4),
          cpuTotal: cpuVal,
          cpuTempC: Number((38.4 + (Math.random() - 0.5) * 0.6).toFixed(1)),
          cores: {
            x3Freq: Math.round(2910 + (Math.random() - 0.5) * 180),
            x3Load: Math.max(35, Math.min(88, Math.round(68 + (Math.random() - 0.5) * 14))),
            a715Freqs: [
              Number((2.37 + (Math.random() - 0.5) * 0.14).toFixed(2)),
              Number((2.15 + (Math.random() - 0.5) * 0.14).toFixed(2)),
              Number((1.98 + (Math.random() - 0.5) * 0.14).toFixed(2)),
            ],
            a715Loads: [
              Math.max(25, Math.min(72, Math.round(49 + (Math.random() - 0.5) * 10))),
              Math.max(22, Math.min(68, Math.round(44 + (Math.random() - 0.5) * 10))),
              Math.max(18, Math.min(60, Math.round(38 + (Math.random() - 0.5) * 10))),
            ],
            a510Loads: [
              Math.max(14, Math.min(48, Math.round(32 + (Math.random() - 0.5) * 8))),
              Math.max(12, Math.min(44, Math.round(29 + (Math.random() - 0.5) * 8))),
              Math.max(10, Math.min(40, Math.round(24 + (Math.random() - 0.5) * 8))),
              Math.max(8, Math.min(34, Math.round(18 + (Math.random() - 0.5) * 8))),
            ],
          },
          ramUsedGb: ramGb,
          ramPct: ramVal,
          batteryMa: ma,
          batteryWatts: watts,
          batteryTempC: Number((34.2 + (Math.random() - 0.5) * 0.3).toFixed(1)),
          batteryVoltage: voltage,
          netDownKbps: down,
          netUpKbps: up,
          netLatencyMs: latency,
          cpuHistory: {
            ...prev.cpuHistory,
            '15s': shiftArr(prev.cpuHistory['15s'], nextCpuY, 10, 62),
            '30s': shiftArr(prev.cpuHistory['30s'], nextCpuY + 2, 10, 62),
            '1m': shiftArr(prev.cpuHistory['1m'], nextCpuY - 1, 10, 62),
          },
          ramHistory: {
            ...prev.ramHistory,
            '15s': shiftArr(prev.ramHistory['15s'], nextRamY, 16, 46),
            '30s': shiftArr(prev.ramHistory['30s'], nextRamY + 1, 16, 46),
            '1m': shiftArr(prev.ramHistory['1m'], nextRamY + 2, 16, 46),
          },
          batteryHistory: {
            ...prev.batteryHistory,
            '6h': shiftArr(prev.batteryHistory['6h'], nextBatY, 16, 48),
          },
          netHistory: {
            ...prev.netHistory,
            '15s': {
              total: shiftArr(prev.netHistory['15s'].total, nextNetTotalY, 10, 56),
              down: shiftArr(prev.netHistory['15s'].down, nextNetDownY, 16, 60),
              up: shiftArr(prev.netHistory['15s'].up, nextNetUpY, 46, 65),
            },
            '30s': {
              total: shiftArr(prev.netHistory['30s'].total, nextNetTotalY + 2, 10, 56),
              down: shiftArr(prev.netHistory['30s'].down, nextNetDownY + 2, 16, 60),
              up: shiftArr(prev.netHistory['30s'].up, nextNetUpY + 1, 46, 65),
            },
            '1m': {
              total: shiftArr(prev.netHistory['1m'].total, nextNetTotalY - 2, 10, 56),
              down: shiftArr(prev.netHistory['1m'].down, nextNetDownY - 1, 16, 60),
              up: shiftArr(prev.netHistory['1m'].up, nextNetUpY, 46, 65),
            },
          },
          batTabDischargePoints: [
            ...prev.batTabDischargePoints.slice(0, -1),
            nextDischargeLast,
          ],
        };
      });
    }, 1000);

    return () => window.clearInterval(timer);
  }, []);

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
    (celsius: number, decimals = 1) => {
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
    setProcesses((prev) => prev.filter((p) => p.id !== id));
  }, []);

  const boostSelectedProcesses = useCallback((ids: string[]) => {
    const idSet = new Set(ids);
    setProcesses((prev) =>
      prev.filter((p) => !(idSet.has(p.id) && p.category === 'user' && !p.isSelf))
    );
  }, []);

  const restoreProcesses = useCallback(() => {
    setProcesses(INITIAL_PROCESSES);
  }, []);

  const clearAppCache = useCallback(() => {
    setCacheCleared(true);
    try {
      localStorage.setItem('sysmain_cache_cleared', 'true');
    } catch {
      // ignore
    }
  }, []);

  const toggleLargeFileCheck = useCallback((id: string) => {
    setLargeFiles((prev) =>
      prev.map((f) => (f.id === id ? { ...f, checked: !f.checked } : f))
    );
  }, []);

  const deleteCheckedLargeFiles = useCallback(() => {
    setLargeFiles((prev) => prev.filter((f) => !f.checked));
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
    setProcesses(INITIAL_PROCESSES);
    setLargeFiles(INITIAL_LARGE_FILES);
    try {
      localStorage.setItem('sysmain_floating_prefs', JSON.stringify(DEFAULT_FLOATING_PREFS));
      localStorage.setItem('sysmain_cache_cleared', 'false');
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
    restoreProcesses,
    cacheCleared,
    clearAppCache,
    largeFiles,
    toggleLargeFileCheck,
    deleteCheckedLargeFiles,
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
