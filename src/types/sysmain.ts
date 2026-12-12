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

export interface TelemetrySnapshot {
  selfCpu: number;
  selfRamMb: number;
  cpuTotal: number;
  cpuTempC: number;
  cores: {
    x3Freq: number;
    x3Load: number;
    a715Freqs: [number, number, number];
    a715Loads: [number, number, number];
    a510Loads: [number, number, number, number];
  };
  ramUsedGb: number;
  ramPct: number;
  batteryPct: number;
  batteryMa: number;
  batteryWatts: number;
  batteryTempC: number;
  batteryVoltage: number;
  netDownKbps: number;
  netUpKbps: number;
  netLatencyMs: number;
  cpuHistory: Record<'15s' | '30s' | '1m', number[]>;
  ramHistory: Record<'15s' | '30s' | '1m', number[]>;
  batteryHistory: Record<'6h' | '12h' | '24h' | '1w', number[]>;
  netHistory: Record<'15s' | '30s' | '1m', { total: number[]; down: number[]; up: number[] }>;
  batTabDischargePoints: number[];
}
