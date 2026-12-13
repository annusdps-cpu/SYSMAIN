export type MainTab =
  | 'summary'
  | 'processes'
  | 'storage'
  | 'battery'
  | 'network'
  | 'device-info';

export type AppRoute =
  | 'welcome'
  | 'dashboard'
  | 'settings'
  | 'permissions';

export type ThemePreference = 'auto' | 'light' | 'dark';
export type TempUnit = 'C' | 'F';
export type NetUnit = 'KB/s' | 'Mbps';
export type OperationMode = 'native' | 'shizuku-full';
export type TelemetrySource = 'web-api' | 'native-bridge';

export interface PermissionItem {
  id: string;
  title: string;
  description: string;
  icon: string;
  iconBgClass: string;
  iconTextClass: string;
  group: 'system' | 'elevated';
  granted: boolean;
}

export interface ProcessItem {
  id: string;
  name: string;
  packageName: string;
  pid: number;
  category: 'user' | 'system';
  cpu: number;
  ramMb: number;
  statusLabel: string;
  statusTone: 'success' | 'primary' | 'neutral';
  uptime: string;
  icon: string;
  iconBgClass: string;
  iconTextClass: string;
  canForceStop: boolean;
  isSelf?: boolean;
  version: string;
  uid: number;
  threads: number;
}

export interface LargeFileItem {
  id: string;
  name: string;
  path: string;
  sizeGb: number;
  sizeLabel: string;
  checked: boolean;
}

export interface FloatingPrefs {
  showCpu: boolean;
  showRam: boolean;
  showNet: boolean;
  showBattery: boolean;
  opacity: number;
  compactPill: boolean;
  snapToEdges: boolean;
}

export interface DeviceInfoSnapshot {
  model: string;
  manufacturer: string;
  osLabel: string;
  architecture: string;
  logicalCores: number;
  deviceMemoryGb: number | null;
  screenResolution: string;
  dpr: number;
  refreshRateHz: number;
  userAgentVersion: string;
  sessionUptime: string;
  kernelVersion: string | null;
  buildId: string | null;
  securityPatch: string | null;
  selinuxStatus: string | null;
  socName: string | null;
}

export interface StorageAppItem {
  name: string;
  packageName: string;
  appSize: string;
  userData: string;
  cache: string;
  total: string;
  icon: string;
  iconBg: string;
  iconText: string;
}

export interface TelemetrySnapshot {
  source: TelemetrySource;
  selfCpu: number;
  selfRamMb: number | null;
  jsHeapTotalMb: number | null;
  jsHeapLimitMb: number | null;

  cpuTotal: number;
  cpuTempC: number | null;
  logicalCores: number;
  coreFreqsMhz: number[] | null;
  coreLoadsPct: number[] | null;

  ramTotalGb: number | null;
  ramUsedGb: number | null;
  ramPct: number | null;
  ramCachedGb: number | null;
  ramSwapText: string | null;

  webStorageUsedMb: number | null;
  webStorageQuotaGb: number | null;
  webStoragePct: number | null;
  nativeStorageTotalGb: number | null;
  nativeStorageUsedGb: number | null;
  nativeStorageAppsGb: number | null;
  nativeStorageSystemGb: number | null;
  nativeStorageMediaGb: number | null;
  nativeStorageCacheGb: number | null;

  batterySupported: boolean;
  batteryPct: number | null;
  batteryCharging: boolean | null;
  batteryRemainingText: string;
  batteryMa: number | null;
  batteryWatts: number | null;
  batteryTempC: number | null;
  batteryVoltage: number | null;
  batteryHealthPct: number | null;
  batteryDesignMah: number | null;

  netOnline: boolean;
  netTypeLabel: string;
  netEffectiveType: string;
  netDownlinkMbps: number | null;
  netDownKbps: number;
  netUpKbps: number;
  netLatencyMs: number | null;
  netSaveData: boolean;
  wifiSsid: string | null;
  wifiLinkMbps: number | null;
  wifiRssiDbm: number | null;
  localIp: string | null;
  gatewayIp: string | null;
  dnsServers: string | null;

  cpuHistory: Record<'15s' | '30s' | '1m', number[]>;
  ramHistory: Record<'15s' | '30s' | '1m', number[]>;
  batteryHistory: Record<'6h' | '12h' | '24h' | '1w', number[]>;
  netHistory: Record<'15s' | '30s' | '1m', { total: number[]; down: number[]; up: number[] }>;
  deviceInfo: DeviceInfoSnapshot;
}

export interface NativeBridgePayload {
  cpuTotal?: number;
  cpuTempC?: number | null;
  coreFreqsMhz?: number[];
  coreLoadsPct?: number[];
  ramTotalGb?: number;
  ramUsedGb?: number;
  ramCachedGb?: number;
  ramSwapText?: string;
  storageTotalGb?: number;
  storageUsedGb?: number;
  storageAppsGb?: number;
  storageSystemGb?: number;
  storageMediaGb?: number;
  storageCacheGb?: number;
  batteryPct?: number;
  batteryCharging?: boolean;
  batteryRemainingText?: string;
  batteryMa?: number | null;
  batteryTempC?: number | null;
  batteryVoltageV?: number | null;
  batteryHealthPct?: number | null;
  batteryDesignMah?: number | null;
  netDownKbps?: number;
  netUpKbps?: number;
  netLatencyMs?: number;
  wifiSsid?: string | null;
  wifiLinkMbps?: number | null;
  wifiRssiDbm?: number | null;
  localIp?: string | null;
  gatewayIp?: string | null;
  dnsServers?: string | null;
  deviceModel?: string;
  deviceManufacturer?: string;
  androidVersion?: string;
  securityPatch?: string;
  kernelVersion?: string;
  buildId?: string;
  selinuxStatus?: string;
  socName?: string;
  processes?: ProcessItem[];
  largeFiles?: LargeFileItem[];
  storageApps?: StorageAppItem[];
}

declare global {
  interface Window {
    SysmainNative?: {
      getSnapshotJson?: () => string;
      forceStopPackage?: (pkg: string) => boolean;
      clearCache?: () => boolean;
    };
    /**
     * Hardware Back hook, installed by the SPA and called from
     * `SysmainWebActivity`. Return `true` when the SPA handled the press
     * (navigated back, closed settings, reset to the Summary tab).
     */
    __sysmainBack?: () => boolean;
  }
}
