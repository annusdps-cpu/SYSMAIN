import React, { useState } from 'react';
import { useTelemetry } from '../context/TelemetryContext';

function toPolylinePoints(ys: number[]): string {
  if (ys.length === 0) return '0,68 300,68';
  if (ys.length === 1) return `0,${ys[0]} 300,${ys[0]}`;
  const step = 300 / (ys.length - 1);
  return ys.map((y, idx) => `${Math.round(idx * step)},${y}`).join(' ');
}

function toAreaPoints(ys: number[]): string {
  return `0,70 ${toPolylinePoints(ys)} 300,70`;
}

const SUMMARY_SECTIONS = ['cpu', 'ram', 'storage', 'battery', 'network'] as const;
type SummarySection = (typeof SUMMARY_SECTIONS)[number];

export const SummaryTab: React.FC = () => {
  const {
    telemetry,
    setActiveTab,
    formatTemp,
    formatSpeed,
    netUnit,
    cacheCleared,
  } = useTelemetry();

  const [openMap, setOpenMap] = useState<Partial<Record<SummarySection, boolean>>>({});
  const [cpuTf, setCpuTf] = useState<'15s' | '30s' | '1m'>('15s');
  const [ramTf, setRamTf] = useState<'15s' | '30s' | '1m'>('15s');
  const [batTf, setBatTf] = useState<'6h' | '12h' | '24h' | '1w'>('6h');
  const [netTf, setNetTf] = useState<'15s' | '30s' | '1m'>('15s');

  const toggleSection = (key: SummarySection) => {
    setOpenMap((prev) => ({ ...prev, [key]: !prev[key] }));
  };
  const allOpen = SUMMARY_SECTIONS.every((k) => Boolean(openMap[k]));
  const anyOpen = SUMMARY_SECTIONS.some((k) => Boolean(openMap[k]));

  const cpuPts = telemetry.cpuHistory[cpuTf];
  const ramPts = telemetry.ramHistory[ramTf];
  const batPts = telemetry.batteryHistory[batTf];
  const netSeries = telemetry.netHistory[netTf];

  const totalNet = telemetry.netDownKbps + telemetry.netUpKbps;
  const isNative = telemetry.source === 'native-bridge';

  const storagePct =
    telemetry.nativeStorageTotalGb && telemetry.nativeStorageUsedGb !== null
      ? Math.round((telemetry.nativeStorageUsedGb / telemetry.nativeStorageTotalGb) * 100)
      : telemetry.webStoragePct ?? 0;

  const storageSubtitle =
    telemetry.nativeStorageTotalGb && telemetry.nativeStorageUsedGb !== null
      ? `${telemetry.nativeStorageUsedGb.toFixed(1)} / ${telemetry.nativeStorageTotalGb} GB • Device`
      : telemetry.webStorageUsedMb !== null && telemetry.webStorageQuotaGb !== null
        ? `${telemetry.webStorageUsedMb} MB / ${telemetry.webStorageQuotaGb} GB • Web Quota`
        : 'Reading storage estimate...';

  const ramSubtitle =
    telemetry.ramUsedGb !== null && telemetry.ramTotalGb !== null
      ? `${telemetry.ramUsedGb.toFixed(1)} / ${telemetry.ramTotalGb} GB • System`
      : telemetry.selfRamMb !== null
        ? `Heap ${telemetry.selfRamMb} MB${telemetry.ramTotalGb ? ` • ${telemetry.ramTotalGb} GB Device` : ''}`
        : telemetry.ramTotalGb
          ? `${telemetry.ramTotalGb} GB Device`
          : 'Browser Memory';

  const batPct = telemetry.batteryPct ?? 0;

  return (
    <main className="flex-1 p-page-margin flex flex-col gap-gutter-md pb-gutter-xl">
      <div className="flex items-center justify-between gap-gutter-sm px-gutter-xs">
        <span className="font-body text-label-sm text-on-surface-variant uppercase">
          {isNative ? 'Live Device Telemetry' : 'Live Web Telemetry'}
        </span>
        <div className="flex items-center gap-gutter-xs">
          {!allOpen && (
            <button
              type="button"
              onClick={() =>
                setOpenMap({ cpu: true, ram: true, storage: true, battery: true, network: true })
              }
              className="inline-flex items-center gap-1 px-gutter-sm py-0.5 rounded-full bg-primary-tint text-primary hover:bg-primary hover:text-on-primary transition-colors duration-state-change"
            >
              <span className="material-symbols-outlined text-[14px]" aria-hidden="true">
                unfold_more
              </span>
              <span className="font-body text-label-sm">Expand All</span>
            </button>
          )}
          {anyOpen && (
            <button
              type="button"
              onClick={() => setOpenMap({})}
              className="inline-flex items-center gap-1 px-gutter-sm py-0.5 rounded-full bg-surface-container-lowest border border-outline-variant text-on-surface-variant hover:bg-surface-container transition-colors duration-state-change"
            >
              <span className="material-symbols-outlined text-[14px]" aria-hidden="true">
                unfold_less
              </span>
              <span className="font-body text-label-sm">Collapse All</span>
            </button>
          )}
        </div>
      </div>

      {/* 1. CPU ACCORDION */}
      <details
        open={Boolean(openMap.cpu)}
        className="bg-surface-container-lowest border border-outline-variant rounded-lg overflow-hidden"
      >
        <summary
          onClick={(e) => {
            e.preventDefault();
            toggleSection('cpu');
          }}
          className="list-none cursor-pointer p-gutter-lg flex items-center gap-gutter-md select-none hover:bg-surface-container-low transition-colors duration-state-change"
        >
          <span
            className="material-symbols-outlined accordion-chevron text-on-surface-variant text-[22px] transition-transform duration-surface-enter shrink-0"
            aria-hidden="true"
          >
            expand_more
          </span>
          <div className="flex-1 min-w-0 flex flex-col gap-gutter-sm">
            <div className="flex items-baseline justify-between gap-gutter-sm">
              <div className="flex items-baseline gap-gutter-sm min-w-0">
                <span className="font-headline text-headline-md text-on-surface">
                  CPU
                </span>
                <span className="font-body text-body-sm text-on-surface-variant truncate">
                  {telemetry.deviceInfo.socName ??
                    `${telemetry.logicalCores} LOGICAL CORES (${telemetry.deviceInfo.architecture})`}
                </span>
              </div>
              <span className="font-mono text-mono-md text-primary tabular-nums shrink-0">
                {telemetry.cpuTotal}%
              </span>
            </div>
            <div className="w-full h-2 rounded-full bg-surface-container-high overflow-hidden">
              <div
                className="h-full rounded-full bg-primary-container transition-all duration-300"
                style={{ width: `${telemetry.cpuTotal}%` }}
              />
            </div>
          </div>
        </summary>

        <div className="px-gutter-lg pb-gutter-lg pt-gutter-md border-t border-outline-variant bg-surface-container-low flex flex-col gap-gutter-md">
          <div className="flex items-center justify-between gap-gutter-sm">
            <span className="font-body text-label-lg text-on-surface">
              {isNative ? 'CPU Load History' : 'Main-Thread Load History'}
            </span>
            <div className="flex items-center gap-gutter-xs" role="group" aria-label="CPU graph timeframe">
              {(['15s', '30s', '1m'] as const).map((tf) => (
                <button
                  key={tf}
                  type="button"
                  aria-pressed={cpuTf === tf}
                  onClick={() => setCpuTf(tf)}
                  className={`px-gutter-sm py-0.5 rounded-full transition-colors duration-state-change ${
                    cpuTf === tf
                      ? 'bg-primary text-on-primary'
                      : 'bg-surface-container-lowest border border-outline-variant text-on-surface-variant hover:bg-surface-container'
                  }`}
                >
                  <span className="font-mono text-label-sm">{tf}</span>
                </button>
              ))}
            </div>
          </div>

          <div className="bg-surface-container-lowest border border-outline-variant rounded-md p-gutter-sm">
            <svg
              viewBox="0 0 300 72"
              className="w-full h-24 overflow-visible"
              role="img"
              aria-label="Live CPU load history line chart"
            >
              <defs>
                <pattern id="grid-cpu" width="15" height="14" patternUnits="userSpaceOnUse">
                  <path
                    d="M 15 0 L 0 0 0 14"
                    fill="none"
                    stroke="var(--sys-grid-line)"
                    strokeWidth="1"
                  />
                </pattern>
              </defs>
              <rect
                x="0"
                y="0"
                width="300"
                height="70"
                fill="url(#grid-cpu)"
                stroke="var(--sys-chart-axis)"
                strokeWidth="1"
              />
              <line
                x1="0"
                y1="35"
                x2="300"
                y2="35"
                stroke="var(--sys-chart-axis)"
                strokeWidth="1"
                strokeDasharray="2 2"
              />
              <text x="4" y="10" fill="var(--sys-chart-text)" fontSize="9" fontFamily="Spline Sans Mono">
                100%
              </text>
              <text x="4" y="33" fill="var(--sys-chart-text)" fontSize="9" fontFamily="Spline Sans Mono">
                50%
              </text>
              <text x="4" y="67" fill="var(--sys-chart-text)" fontSize="9" fontFamily="Spline Sans Mono">
                0%
              </text>
              <polygon
                points={toAreaPoints(cpuPts)}
                fill="var(--sys-chart-cpu-area)"
                opacity="0.55"
              />
              <polyline
                points={toPolylinePoints(cpuPts)}
                fill="none"
                stroke="var(--sys-primary)"
                strokeWidth="2"
                strokeLinecap="round"
                strokeLinejoin="round"
              />
            </svg>
          </div>

          {/* Core Telemetry */}
          {telemetry.coreFreqsMhz && telemetry.coreLoadsPct ? (
            <div className="grid grid-cols-2 gap-gutter-xs">
              {telemetry.coreFreqsMhz.map((freq, idx) => (
                <div
                  key={idx}
                  className="bg-surface-container-lowest border border-outline-variant rounded-md px-gutter-sm py-1.5 flex items-center justify-between"
                >
                  <span className="font-mono text-mono-sm text-on-surface">
                    Core {idx}
                  </span>
                  <span className="font-mono text-mono-sm text-on-surface-variant tabular-nums">
                    {freq} MHz
                  </span>
                  <span className="font-mono text-mono-sm text-primary tabular-nums">
                    {telemetry.coreLoadsPct?.[idx] ?? 0}%
                  </span>
                </div>
              ))}
            </div>
          ) : (
            <div className="bg-surface-container-lowest border border-outline-variant rounded-md p-gutter-sm flex flex-col gap-gutter-xs">
              <div className="flex items-center justify-between">
                <span className="font-body text-body-sm text-on-surface-variant">
                  Hardware Concurrency
                </span>
                <span className="font-mono text-mono-sm text-on-surface tabular-nums">
                  {telemetry.logicalCores} Cores
                </span>
              </div>
              <div className="flex items-center justify-between">
                <span className="font-body text-body-sm text-on-surface-variant">
                  Per-Core Clocks (/proc/stat)
                </span>
                <span className="font-mono text-mono-sm text-on-surface-variant">
                  Requires Android APK
                </span>
              </div>
            </div>
          )}

          {/* Thermal Status */}
          <div className="flex items-center justify-between gap-gutter-sm bg-surface-container-lowest border border-outline-variant rounded-md px-gutter-md py-gutter-sm">
            <div className="flex items-center gap-gutter-xs">
              <span className="material-symbols-outlined text-primary text-[18px]" aria-hidden="true">
                thermostat
              </span>
              <span className="font-body text-body-sm text-on-surface">
                SoC Temperature
              </span>
            </div>
            <span className="font-mono text-mono-md text-on-surface tabular-nums">
              {telemetry.cpuTempC !== null ? formatTemp(telemetry.cpuTempC) : 'APK Req.'}
            </span>
          </div>

          <div className="flex justify-end">
            <button
              type="button"
              onClick={() => setActiveTab('processes')}
              className="inline-flex items-center justify-center gap-gutter-sm px-gutter-lg py-gutter-sm rounded-full bg-primary-tint text-primary hover:bg-primary hover:text-on-primary transition-colors duration-state-change ease-state-change"
            >
              <span className="material-symbols-outlined text-[18px]" aria-hidden="true">
                list_alt
              </span>
              <span className="font-body text-label-lg">Show Processes</span>
            </button>
          </div>
        </div>
      </details>

      {/* 2. RAM ACCORDION */}
      <details
        open={Boolean(openMap.ram)}
        className="bg-surface-container-lowest border border-outline-variant rounded-lg overflow-hidden"
      >
        <summary
          onClick={(e) => {
            e.preventDefault();
            toggleSection('ram');
          }}
          className="list-none cursor-pointer p-gutter-lg flex items-center gap-gutter-md select-none hover:bg-surface-container-low transition-colors duration-state-change"
        >
          <span
            className="material-symbols-outlined accordion-chevron text-on-surface-variant text-[22px] transition-transform duration-surface-enter shrink-0"
            aria-hidden="true"
          >
            expand_more
          </span>
          <div className="flex-1 min-w-0 flex flex-col gap-gutter-sm">
            <div className="flex items-baseline justify-between gap-gutter-sm">
              <div className="flex items-baseline gap-gutter-sm min-w-0">
                <span className="font-headline text-headline-md text-on-surface">
                  RAM
                </span>
                <span className="font-body text-body-sm text-on-surface-variant truncate">
                  {ramSubtitle}
                </span>
              </div>
              <span className="font-mono text-mono-md text-primary tabular-nums shrink-0">
                {telemetry.ramPct !== null ? `${telemetry.ramPct}%` : '—'}
              </span>
            </div>
            <div className="w-full h-2 rounded-full bg-surface-container-high overflow-hidden">
              <div
                className="h-full rounded-full bg-primary-container transition-all duration-300"
                style={{ width: `${telemetry.ramPct ?? 0}%` }}
              />
            </div>
          </div>
        </summary>

        <div className="px-gutter-lg pb-gutter-lg pt-gutter-md border-t border-outline-variant bg-surface-container-low flex flex-col gap-gutter-md">
          <div className="flex items-center justify-between gap-gutter-sm">
            <span className="font-body text-label-lg text-on-surface">
              {isNative ? 'RAM Usage History' : 'JS Heap Usage History'}
            </span>
            <div className="flex items-center gap-gutter-xs" role="group" aria-label="RAM graph timeframe">
              {(['15s', '30s', '1m'] as const).map((tf) => (
                <button
                  key={tf}
                  type="button"
                  aria-pressed={ramTf === tf}
                  onClick={() => setRamTf(tf)}
                  className={`px-gutter-sm py-0.5 rounded-full transition-colors duration-state-change ${
                    ramTf === tf
                      ? 'bg-primary text-on-primary'
                      : 'bg-surface-container-lowest border border-outline-variant text-on-surface-variant hover:bg-surface-container'
                  }`}
                >
                  <span className="font-mono text-label-sm">{tf}</span>
                </button>
              ))}
            </div>
          </div>

          <div className="bg-surface-container-lowest border border-outline-variant rounded-md p-gutter-sm">
            <svg
              viewBox="0 0 300 72"
              className="w-full h-24 overflow-visible"
              role="img"
              aria-label="Live memory usage history line chart"
            >
              <defs>
                <pattern id="grid-ram" width="15" height="14" patternUnits="userSpaceOnUse">
                  <path
                    d="M 15 0 L 0 0 0 14"
                    fill="none"
                    stroke="var(--sys-grid-line)"
                    strokeWidth="1"
                  />
                </pattern>
              </defs>
              <rect
                x="0"
                y="0"
                width="300"
                height="70"
                fill="url(#grid-ram)"
                stroke="var(--sys-chart-axis)"
                strokeWidth="1"
              />
              <line
                x1="0"
                y1="35"
                x2="300"
                y2="35"
                stroke="var(--sys-chart-axis)"
                strokeWidth="1"
                strokeDasharray="2 2"
              />
              <text x="4" y="10" fill="var(--sys-chart-text)" fontSize="9" fontFamily="Spline Sans Mono">
                100%
              </text>
              <text x="4" y="33" fill="var(--sys-chart-text)" fontSize="9" fontFamily="Spline Sans Mono">
                50%
              </text>
              <text x="4" y="67" fill="var(--sys-chart-text)" fontSize="9" fontFamily="Spline Sans Mono">
                0%
              </text>
              <polygon
                points={toAreaPoints(ramPts)}
                fill="var(--sys-chart-cpu-area)"
                opacity="0.55"
              />
              <polyline
                points={toPolylinePoints(ramPts)}
                fill="none"
                stroke="var(--sys-primary)"
                strokeWidth="2"
                strokeLinecap="round"
                strokeLinejoin="round"
              />
            </svg>
          </div>

          <div className="grid grid-cols-2 gap-gutter-sm">
            <div className="bg-surface-container-lowest border border-outline-variant rounded-md p-gutter-sm flex flex-col gap-0.5">
              <span className="font-body text-body-sm text-on-surface-variant">
                Device RAM Hint
              </span>
              <span className="font-mono text-mono-md text-on-surface tabular-nums">
                {telemetry.ramTotalGb !== null ? `${telemetry.ramTotalGb} GB` : 'Unavailable'}
              </span>
            </div>
            <div className="bg-surface-container-lowest border border-outline-variant rounded-md p-gutter-sm flex flex-col gap-0.5">
              <span className="font-body text-body-sm text-on-surface-variant">
                JS Heap Used
              </span>
              <span className="font-mono text-mono-md text-on-surface tabular-nums">
                {telemetry.selfRamMb !== null ? `${telemetry.selfRamMb} MB` : 'Unavailable'}
              </span>
            </div>
            <div className="bg-surface-container-lowest border border-outline-variant rounded-md p-gutter-sm flex flex-col gap-0.5">
              <span className="font-body text-body-sm text-on-surface-variant">
                Heap Allocated
              </span>
              <span className="font-mono text-mono-md text-on-surface tabular-nums">
                {telemetry.jsHeapTotalMb !== null ? `${telemetry.jsHeapTotalMb} MB` : 'Unavailable'}
              </span>
            </div>
            <div className="bg-surface-container-lowest border border-outline-variant rounded-md p-gutter-sm flex flex-col gap-0.5">
              <span className="font-body text-body-sm text-on-surface-variant">
                {isNative ? 'ZRAM / Swap' : 'Heap Limit'}
              </span>
              <span className="font-mono text-mono-md text-on-surface tabular-nums">
                {telemetry.ramSwapText ??
                  (telemetry.jsHeapLimitMb !== null ? `${telemetry.jsHeapLimitMb} MB` : 'Unavailable')}
              </span>
            </div>
          </div>
        </div>
      </details>

      {/* 3. STORAGE ACCORDION */}
      <details
        open={Boolean(openMap.storage)}
        className="bg-surface-container-lowest border border-outline-variant rounded-lg overflow-hidden"
      >
        <summary
          onClick={(e) => {
            e.preventDefault();
            toggleSection('storage');
          }}
          className="list-none cursor-pointer p-gutter-lg flex items-center gap-gutter-md select-none hover:bg-surface-container-low transition-colors duration-state-change"
        >
          <span
            className="material-symbols-outlined accordion-chevron text-on-surface-variant text-[22px] transition-transform duration-surface-enter shrink-0"
            aria-hidden="true"
          >
            expand_more
          </span>
          <div className="flex-1 min-w-0 flex flex-col gap-gutter-sm">
            <div className="flex items-baseline justify-between gap-gutter-sm">
              <div className="flex items-baseline gap-gutter-sm min-w-0">
                <span className="font-headline text-headline-md text-on-surface">
                  STORAGE
                </span>
                <span className="font-body text-body-sm text-on-surface-variant truncate">
                  {storageSubtitle}
                </span>
              </div>
              <span className="font-mono text-mono-md text-primary tabular-nums shrink-0">
                {storagePct}%
              </span>
            </div>
            <div className="w-full h-2 rounded-full bg-surface-container-high overflow-hidden">
              <div
                className="h-full rounded-full bg-primary-container transition-all duration-300"
                style={{ width: `${storagePct}%` }}
              />
            </div>
          </div>
        </summary>

        <div className="px-gutter-lg pb-gutter-lg pt-gutter-md border-t border-outline-variant bg-surface-container-low flex flex-col gap-gutter-md">
          <div className="grid grid-cols-2 gap-gutter-sm">
            <div className="bg-surface-container-lowest border border-outline-variant rounded-md p-gutter-sm flex flex-col gap-0.5">
              <span className="font-body text-body-sm text-on-surface-variant">
                {isNative ? 'Device Used' : 'App Origin Used'}
              </span>
              <span className="font-mono text-mono-md text-on-surface tabular-nums">
                {telemetry.nativeStorageUsedGb !== null
                  ? `${telemetry.nativeStorageUsedGb.toFixed(1)} GB`
                  : telemetry.webStorageUsedMb !== null
                    ? `${telemetry.webStorageUsedMb} MB`
                    : '—'}
              </span>
            </div>
            <div className="bg-surface-container-lowest border border-outline-variant rounded-md p-gutter-sm flex flex-col gap-0.5">
              <span className="font-body text-body-sm text-on-surface-variant">
                {isNative ? 'Device Total' : 'Browser Quota'}
              </span>
              <span className="font-mono text-mono-md text-success tabular-nums">
                {telemetry.nativeStorageTotalGb !== null
                  ? `${telemetry.nativeStorageTotalGb} GB`
                  : telemetry.webStorageQuotaGb !== null
                    ? `${telemetry.webStorageQuotaGb} GB`
                    : '—'}
              </span>
            </div>
          </div>

          {cacheCleared && (
            <p className="font-body text-body-sm text-success">
              Web cache storage cleared and storage estimate refreshed.
            </p>
          )}

          <div className="flex justify-end">
            <button
              type="button"
              onClick={() => setActiveTab('storage')}
              className="inline-flex items-center justify-center gap-gutter-sm px-gutter-lg py-gutter-sm rounded-full bg-primary-tint text-primary hover:bg-primary hover:text-on-primary transition-colors duration-state-change ease-state-change"
            >
              <span className="material-symbols-outlined text-[18px]" aria-hidden="true">
                hard_drive
              </span>
              <span className="font-body text-label-lg">Show Storage Usage</span>
            </button>
          </div>
        </div>
      </details>

      {/* 4. BATTERY ACCORDION */}
      <details
        open={Boolean(openMap.battery)}
        className="bg-surface-container-lowest border border-outline-variant rounded-lg overflow-hidden"
      >
        <summary
          onClick={(e) => {
            e.preventDefault();
            toggleSection('battery');
          }}
          className="list-none cursor-pointer p-gutter-lg flex items-center gap-gutter-md select-none hover:bg-surface-container-low transition-colors duration-state-change"
        >
          <span
            className="material-symbols-outlined accordion-chevron text-on-surface-variant text-[22px] transition-transform duration-surface-enter shrink-0"
            aria-hidden="true"
          >
            expand_more
          </span>
          <div className="flex-1 min-w-0 flex flex-col gap-gutter-sm">
            <div className="flex items-baseline justify-between gap-gutter-sm">
              <div className="flex items-baseline gap-gutter-sm min-w-0">
                <span className="font-headline text-headline-md text-on-surface">
                  BATTERY
                </span>
                <span className="font-body text-body-sm text-on-surface-variant truncate">
                  {telemetry.batteryCharging === null
                    ? telemetry.batteryRemainingText
                    : telemetry.batteryCharging
                      ? `Charging • ${telemetry.batteryRemainingText}`
                      : `Discharging • ${telemetry.batteryRemainingText}`}
                </span>
              </div>
              <span className="font-mono text-mono-md text-success tabular-nums shrink-0">
                {telemetry.batteryPct !== null ? `${telemetry.batteryPct}%` : '—'}
              </span>
            </div>
            <div className="w-full h-2 rounded-full bg-surface-container-high overflow-hidden">
              <div
                className="h-full rounded-full bg-success transition-all duration-300"
                style={{ width: `${batPct}%` }}
              />
            </div>
          </div>
        </summary>

        <div className="px-gutter-lg pb-gutter-lg pt-gutter-md border-t border-outline-variant bg-surface-container-low flex flex-col gap-gutter-md">
          <div className="bg-surface-container-lowest border border-outline-variant rounded-md px-gutter-md py-gutter-sm flex items-center justify-between gap-gutter-sm">
            <div className="flex flex-col gap-0.5 min-w-0">
              <div className="flex items-center gap-gutter-xs">
                <span
                  className={`inline-flex items-center gap-gutter-xs px-gutter-sm py-0.5 rounded-full ${
                    telemetry.batteryCharging
                      ? 'bg-success-container text-on-success-container'
                      : 'bg-warning-container text-on-warning-container'
                  }`}
                >
                  <span className="material-symbols-outlined text-[14px]" aria-hidden="true">
                    {telemetry.batteryCharging ? 'battery_charging_full' : 'battery_horiz_075'}
                  </span>
                  <span className="font-body text-label-sm">
                    {telemetry.batteryCharging === null
                      ? 'Unavailable'
                      : telemetry.batteryCharging
                        ? 'Charging'
                        : 'Discharging'}
                  </span>
                </span>
              </div>
              <span className="font-body text-body-sm text-on-surface-variant truncate">
                {telemetry.batteryRemainingText}
              </span>
            </div>
            <div className="flex flex-col items-end shrink-0">
              <span className="font-mono text-mono-md text-on-surface tabular-nums">
                {telemetry.batteryMa !== null ? `${telemetry.batteryMa} mA` : '— mA'}
              </span>
              <span className="font-mono text-mono-sm text-on-surface-variant tabular-nums">
                {telemetry.batteryWatts !== null
                  ? `${telemetry.batteryWatts.toFixed(1)} W draw`
                  : 'APK Req.'}
              </span>
            </div>
          </div>

          <div className="flex items-center justify-between gap-gutter-sm">
            <span className="font-body text-label-lg text-on-surface">
              Recorded Level History
            </span>
            <div className="flex items-center gap-gutter-xs" role="group" aria-label="Battery graph timeframe">
              {(['6h', '12h', '24h', '1w'] as const).map((tf) => (
                <button
                  key={tf}
                  type="button"
                  aria-pressed={batTf === tf}
                  onClick={() => setBatTf(tf)}
                  className={`px-gutter-sm py-0.5 rounded-full transition-colors duration-state-change ${
                    batTf === tf
                      ? 'bg-primary text-on-primary'
                      : 'bg-surface-container-lowest border border-outline-variant text-on-surface-variant hover:bg-surface-container'
                  }`}
                >
                  <span className="font-mono text-label-sm">{tf}</span>
                </button>
              ))}
            </div>
          </div>

          <div className="bg-surface-container-lowest border border-outline-variant rounded-md p-gutter-sm">
            <svg
              viewBox="0 0 300 72"
              className="w-full h-24 overflow-visible"
              role="img"
              aria-label="Live battery level history chart"
            >
              <defs>
                <pattern id="grid-battery" width="15" height="14" patternUnits="userSpaceOnUse">
                  <path
                    d="M 15 0 L 0 0 0 14"
                    fill="none"
                    stroke="var(--sys-grid-line)"
                    strokeWidth="1"
                  />
                </pattern>
              </defs>
              <rect
                x="0"
                y="0"
                width="300"
                height="70"
                fill="url(#grid-battery)"
                stroke="var(--sys-chart-axis)"
                strokeWidth="1"
              />
              <line
                x1="0"
                y1="35"
                x2="300"
                y2="35"
                stroke="var(--sys-chart-axis)"
                strokeWidth="1"
                strokeDasharray="2 2"
              />
              <text x="4" y="10" fill="var(--sys-chart-text)" fontSize="9" fontFamily="Spline Sans Mono">
                100%
              </text>
              <text x="4" y="33" fill="var(--sys-chart-text)" fontSize="9" fontFamily="Spline Sans Mono">
                50%
              </text>
              <text x="4" y="67" fill="var(--sys-chart-text)" fontSize="9" fontFamily="Spline Sans Mono">
                0%
              </text>
              <polygon
                points={toAreaPoints(batPts)}
                fill="var(--sys-chart-bat-area)"
                opacity="0.45"
              />
              <polyline
                points={toPolylinePoints(batPts)}
                fill="none"
                stroke="var(--sys-success)"
                strokeWidth="2"
                strokeLinecap="round"
                strokeLinejoin="round"
              />
            </svg>
          </div>

          <div className="grid grid-cols-3 gap-gutter-xs">
            <div className="bg-surface-container-lowest border border-outline-variant rounded-md p-gutter-sm flex flex-col gap-0.5">
              <span className="font-body text-body-sm text-on-surface-variant">
                Temp
              </span>
              <span className="font-mono text-mono-sm text-on-surface tabular-nums">
                {telemetry.batteryTempC !== null ? formatTemp(telemetry.batteryTempC) : 'APK Req.'}
              </span>
            </div>
            <div className="bg-surface-container-lowest border border-outline-variant rounded-md p-gutter-sm flex flex-col gap-0.5">
              <span className="font-body text-body-sm text-on-surface-variant">
                Voltage
              </span>
              <span className="font-mono text-mono-sm text-on-surface tabular-nums">
                {telemetry.batteryVoltage !== null
                  ? `${telemetry.batteryVoltage.toFixed(2)} V`
                  : 'APK Req.'}
              </span>
            </div>
            <div className="bg-surface-container-lowest border border-outline-variant rounded-md p-gutter-sm flex flex-col gap-0.5">
              <span className="font-body text-body-sm text-on-surface-variant">
                Session
              </span>
              <span className="font-mono text-mono-sm text-on-surface tabular-nums">
                {telemetry.deviceInfo.sessionUptime}
              </span>
            </div>
          </div>

          <div className="flex justify-end">
            <button
              type="button"
              onClick={() => setActiveTab('battery')}
              className="inline-flex items-center justify-center gap-gutter-sm px-gutter-lg py-gutter-sm rounded-full bg-primary-tint text-primary hover:bg-primary hover:text-on-primary transition-colors duration-state-change ease-state-change"
            >
              <span className="material-symbols-outlined text-[18px]" aria-hidden="true">
                battery_charging_full
              </span>
              <span className="font-body text-label-lg">Show Battery Usage</span>
            </button>
          </div>
        </div>
      </details>

      {/* 5. NETWORK ACCORDION */}
      <details
        open={Boolean(openMap.network)}
        className="bg-surface-container-lowest border border-outline-variant rounded-lg overflow-hidden"
      >
        <summary
          onClick={(e) => {
            e.preventDefault();
            toggleSection('network');
          }}
          className="list-none cursor-pointer p-gutter-lg flex items-center gap-gutter-md select-none hover:bg-surface-container-low transition-colors duration-state-change"
        >
          <span
            className="material-symbols-outlined accordion-chevron text-on-surface-variant text-[22px] transition-transform duration-surface-enter shrink-0"
            aria-hidden="true"
          >
            expand_more
          </span>
          <div className="flex-1 min-w-0 flex flex-col gap-gutter-sm">
            <div className="flex items-baseline justify-between gap-gutter-sm">
              <div className="flex items-baseline gap-gutter-sm min-w-0">
                <span className="font-headline text-headline-md text-on-surface">
                  NETWORK
                </span>
                <span className="font-body text-body-sm text-on-surface-variant truncate">
                  {telemetry.netOnline
                    ? `${telemetry.netTypeLabel} • ${telemetry.netEffectiveType}`
                    : 'Offline'}
                </span>
              </div>
              <span className="font-mono text-mono-md text-primary tabular-nums shrink-0">
                {formatSpeed(totalNet)}
              </span>
            </div>
            <div className="w-full h-2 rounded-full bg-surface-container-high overflow-hidden">
              <div
                className="h-full rounded-full bg-secondary transition-all duration-300"
                style={{ width: `${Math.min(100, Math.round((totalNet / 1500) * 100))}%` }}
              />
            </div>
          </div>
        </summary>

        <div className="px-gutter-lg pb-gutter-lg pt-gutter-md border-t border-outline-variant bg-surface-container-low flex flex-col gap-gutter-md">
          <div className="flex items-center justify-between gap-gutter-sm">
            <span className="font-body text-label-lg text-on-surface">
              Throughput History
            </span>
            <div className="flex items-center gap-gutter-xs" role="group" aria-label="Network graph timeframe">
              {(['15s', '30s', '1m'] as const).map((tf) => (
                <button
                  key={tf}
                  type="button"
                  aria-pressed={netTf === tf}
                  onClick={() => setNetTf(tf)}
                  className={`px-gutter-sm py-0.5 rounded-full transition-colors duration-state-change ${
                    netTf === tf
                      ? 'bg-primary text-on-primary'
                      : 'bg-surface-container-lowest border border-outline-variant text-on-surface-variant hover:bg-surface-container'
                  }`}
                >
                  <span className="font-mono text-label-sm">{tf}</span>
                </button>
              ))}
            </div>
          </div>

          <div className="bg-surface-container-lowest border border-outline-variant rounded-md p-gutter-sm flex flex-col gap-gutter-xs">
            <svg
              viewBox="0 0 300 72"
              className="w-full h-24 overflow-visible"
              role="img"
              aria-label="Live network throughput chart"
            >
              <defs>
                <pattern id="grid-net" width="15" height="14" patternUnits="userSpaceOnUse">
                  <path
                    d="M 15 0 L 0 0 0 14"
                    fill="none"
                    stroke="var(--sys-grid-line)"
                    strokeWidth="1"
                  />
                </pattern>
              </defs>
              <rect
                x="0"
                y="0"
                width="300"
                height="70"
                fill="url(#grid-net)"
                stroke="var(--sys-chart-axis)"
                strokeWidth="1"
              />
              <line
                x1="0"
                y1="35"
                x2="300"
                y2="35"
                stroke="var(--sys-chart-axis)"
                strokeWidth="1"
                strokeDasharray="2 2"
              />
              <text x="4" y="10" fill="var(--sys-chart-text)" fontSize="9" fontFamily="Spline Sans Mono">
                {netUnit === 'Mbps' ? '10 Mbps' : '1.2 MB/s'}
              </text>
              <text x="4" y="33" fill="var(--sys-chart-text)" fontSize="9" fontFamily="Spline Sans Mono">
                {netUnit === 'Mbps' ? '5 Mbps' : '600 KB/s'}
              </text>
              <polyline
                points={toPolylinePoints(netSeries.total)}
                fill="none"
                stroke="var(--sys-primary)"
                strokeWidth="2"
                strokeLinecap="round"
                strokeLinejoin="round"
              />
              <polyline
                points={toPolylinePoints(netSeries.down)}
                fill="none"
                stroke="var(--sys-secondary)"
                strokeWidth="2"
                strokeLinecap="round"
                strokeLinejoin="round"
              />
              <polyline
                points={toPolylinePoints(netSeries.up)}
                fill="none"
                stroke="var(--sys-warning)"
                strokeWidth="2"
                strokeLinecap="round"
                strokeLinejoin="round"
              />
            </svg>
            <div className="flex items-center justify-between pt-gutter-xs border-t border-outline-variant">
              <div className="flex items-center gap-1.5">
                <span className="w-2.5 h-0.5 bg-primary inline-block" />
                <span className="font-mono text-mono-sm text-on-surface tabular-nums">
                  Total {formatSpeed(totalNet)}
                </span>
              </div>
              <div className="flex items-center gap-1.5">
                <span className="w-2.5 h-0.5 bg-secondary inline-block" />
                <span className="font-mono text-mono-sm text-on-surface tabular-nums">
                  ↓ {formatSpeed(telemetry.netDownKbps)}
                </span>
              </div>
              <div className="flex items-center gap-1.5">
                <span className="w-2.5 h-0.5 bg-warning inline-block" />
                <span className="font-mono text-mono-sm text-on-surface tabular-nums">
                  ↑ {formatSpeed(telemetry.netUpKbps)}
                </span>
              </div>
            </div>
          </div>

          <div className="grid grid-cols-2 gap-gutter-sm">
            <div className="bg-surface-container-lowest border border-outline-variant rounded-md p-gutter-sm flex flex-col gap-0.5">
              <span className="font-body text-body-sm text-on-surface-variant">
                Status
              </span>
              <span className="font-mono text-mono-sm text-on-surface">
                {telemetry.netOnline ? `Online (${telemetry.netTypeLabel})` : 'Offline'}
              </span>
            </div>
            <div className="bg-surface-container-lowest border border-outline-variant rounded-md p-gutter-sm flex flex-col gap-0.5">
              <span className="font-body text-body-sm text-on-surface-variant">
                Measured RTT
              </span>
              <span className="font-mono text-mono-sm text-on-surface tabular-nums">
                {telemetry.netLatencyMs !== null ? `${telemetry.netLatencyMs} ms` : '—'}
              </span>
            </div>
            <div className="bg-surface-container-lowest border border-outline-variant rounded-md p-gutter-sm flex flex-col gap-0.5">
              <span className="font-body text-body-sm text-on-surface-variant">
                Downlink Cap
              </span>
              <span className="font-mono text-mono-sm text-on-surface tabular-nums">
                {telemetry.netDownlinkMbps !== null ? `${telemetry.netDownlinkMbps} Mbps` : 'Unavailable'}
              </span>
            </div>
            <div className="bg-surface-container-lowest border border-outline-variant rounded-md p-gutter-sm flex flex-col gap-0.5">
              <span className="font-body text-body-sm text-on-surface-variant">
                Local IP
              </span>
              <span className="font-mono text-mono-sm text-on-surface-variant tabular-nums">
                {telemetry.localIp ?? 'APK Req.'}
              </span>
            </div>
          </div>

          <div className="flex justify-end">
            <button
              type="button"
              onClick={() => setActiveTab('network')}
              className="inline-flex items-center justify-center gap-gutter-sm px-gutter-lg py-gutter-sm rounded-full bg-primary-tint text-primary hover:bg-primary hover:text-on-primary transition-colors duration-state-change ease-state-change"
            >
              <span className="material-symbols-outlined text-[18px]" aria-hidden="true">
                analytics
              </span>
              <span className="font-body text-label-lg">Network Usage</span>
            </button>
          </div>
        </div>
      </details>
    </main>
  );
};
