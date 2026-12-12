import React, { useState } from 'react';
import { useTelemetry } from '../context/TelemetryContext';

type BatRange = '6h' | '12h' | '24h' | 'last';

function toPolylinePoints(ys: number[]): string {
  if (ys.length === 0) return '0,35 300,35';
  if (ys.length === 1) return `0,${ys[0]} 300,${ys[0]}`;
  const step = 300 / (ys.length - 1);
  return ys.map((y, idx) => `${Math.round(idx * step)},${y}`).join(' ');
}

function toAreaPoints(ys: number[]): string {
  return `0,70 ${toPolylinePoints(ys)} 300,70`;
}

export const BatteryTab: React.FC = () => {
  const { telemetry, formatTemp } = useTelemetry();
  const [range, setRange] = useState<BatRange>('6h');

  const histKey = range === 'last' ? '6h' : range;
  const pts = telemetry.batteryHistory[histKey];
  const isCharging = telemetry.batteryCharging === true;

  return (
    <main className="flex-1 p-page-margin flex flex-col gap-gutter-md pb-gutter-xl">
      {/* Live Battery Charge & Power Overview Card */}
      <article className="bg-surface-container-lowest border border-outline-variant rounded-lg p-gutter-lg flex flex-col gap-gutter-md">
        <header className="flex items-start justify-between gap-gutter-sm">
          <div className="flex flex-col gap-0.5">
            <div className="flex items-baseline gap-gutter-sm">
              <span className="font-headline text-display-lg-mobile text-on-surface tabular-nums">
                {telemetry.batteryPct !== null ? `${telemetry.batteryPct}%` : '—'}
              </span>
              <span
                className={`inline-flex items-center gap-gutter-xs px-gutter-sm py-0.5 rounded-full ${
                  telemetry.batteryCharging === null
                    ? 'bg-surface-container text-on-surface-variant'
                    : isCharging
                      ? 'bg-success-container text-on-success-container'
                      : 'bg-warning-container text-on-warning-container'
                }`}
              >
                <span className="material-symbols-outlined text-[14px]" aria-hidden="true">
                  {isCharging ? 'battery_charging_full' : 'battery_horiz_075'}
                </span>
                <span className="font-body text-label-sm">
                  {telemetry.batteryCharging === null
                    ? 'Unavailable'
                    : isCharging
                      ? 'Charging'
                      : 'Discharging'}
                </span>
              </span>
            </div>
            <p className="font-body text-body-sm text-on-surface-variant">
              {telemetry.batteryRemainingText}
            </p>
          </div>
          <div className="w-10 h-10 rounded-md bg-success-container text-on-success-container flex items-center justify-center shrink-0">
            <span className="material-symbols-outlined text-[22px]" aria-hidden="true">
              {isCharging ? 'battery_charging_80' : 'battery_full'}
            </span>
          </div>
        </header>

        {/* Charge Level Track */}
        <div className="w-full h-3 rounded-full bg-surface-container-high overflow-hidden">
          <div
            className="h-full rounded-full bg-success transition-all duration-300"
            style={{ width: `${telemetry.batteryPct ?? 0}%` }}
          />
        </div>

        {/* Live Current & Power Draw */}
        <div className="flex items-center justify-between gap-gutter-sm bg-surface-container-low border border-outline-variant rounded-md px-gutter-md py-gutter-sm">
          <div className="flex items-center gap-gutter-xs">
            <span className="material-symbols-outlined text-warning text-[18px]" aria-hidden="true">
              bolt
            </span>
            <span className="font-body text-body-sm text-on-surface">
              Live Power Draw
            </span>
          </div>
          <span className="font-mono text-mono-md text-on-surface tabular-nums">
            {telemetry.batteryMa !== null && telemetry.batteryWatts !== null
              ? `${telemetry.batteryMa} mA • ${telemetry.batteryWatts.toFixed(1)} W`
              : 'Requires Android APK'}
          </span>
        </div>

        {/* Compact 3-Column Metrics Strip */}
        <div className="grid grid-cols-3 gap-gutter-xs">
          <div className="bg-surface-container-low border border-outline-variant rounded-md p-gutter-sm flex flex-col gap-0.5">
            <span className="font-body text-body-sm text-on-surface-variant">Temp</span>
            <span className="font-mono text-mono-sm text-on-surface tabular-nums">
              {telemetry.batteryTempC !== null ? formatTemp(telemetry.batteryTempC) : 'APK Req.'}
            </span>
          </div>
          <div className="bg-surface-container-low border border-outline-variant rounded-md p-gutter-sm flex flex-col gap-0.5">
            <span className="font-body text-body-sm text-on-surface-variant">Voltage</span>
            <span className="font-mono text-mono-sm text-on-surface tabular-nums">
              {telemetry.batteryVoltage !== null ? `${telemetry.batteryVoltage.toFixed(2)} V` : 'APK Req.'}
            </span>
          </div>
          <div className="bg-surface-container-low border border-outline-variant rounded-md p-gutter-sm flex flex-col gap-0.5">
            <span className="font-body text-body-sm text-on-surface-variant">Health</span>
            <span className="font-mono text-mono-sm text-success tabular-nums">
              {telemetry.batteryHealthPct !== null ? `${telemetry.batteryHealthPct}%` : 'APK Req.'}
            </span>
          </div>
        </div>
      </article>

      {/* Live Recorded Battery History Card */}
      <article className="bg-surface-container-lowest border border-outline-variant rounded-lg p-gutter-lg flex flex-col gap-gutter-md">
        <header className="flex items-baseline justify-between gap-gutter-sm">
          <h2 className="font-headline text-headline-md text-on-surface">
            Battery History
          </h2>
          <span className="font-mono text-mono-sm text-on-surface-variant tabular-nums">
            {telemetry.batterySupported ? 'Live Battery API' : 'API Unsupported'}
          </span>
        </header>

        <div className="flex items-center justify-between gap-gutter-sm">
          <div className="flex items-center gap-gutter-md">
            <div className="flex items-center gap-gutter-xs">
              <span
                className={`w-2.5 h-2.5 rounded-full ${isCharging ? 'bg-success' : 'bg-warning'}`}
              />
              <span className="font-body text-label-sm text-on-surface">
                {isCharging ? 'Charging' : 'Level'}
              </span>
            </div>
          </div>
          <div className="flex items-center gap-gutter-xs" role="group" aria-label="Battery graph timeframe">
            {(['6h', '12h', '24h'] as const).map((tf) => (
              <button
                key={tf}
                type="button"
                aria-pressed={range === tf}
                onClick={() => setRange(tf)}
                className={`px-gutter-sm py-0.5 rounded-full transition-colors duration-state-change ${
                  range === tf
                    ? 'bg-primary text-on-primary'
                    : 'bg-surface-container-lowest border border-outline-variant text-on-surface-variant hover:bg-surface-container'
                }`}
              >
                <span className="font-mono text-label-sm">{tf}</span>
              </button>
            ))}
            <button
              type="button"
              aria-pressed={range === 'last'}
              aria-label="Current session"
              title="Current session"
              onClick={() => setRange('last')}
              className={`inline-flex items-center justify-center px-gutter-sm py-0.5 rounded-full transition-colors duration-state-change ${
                range === 'last'
                  ? 'bg-primary text-on-primary'
                  : 'bg-surface-container-lowest border border-outline-variant text-on-surface-variant hover:bg-surface-container'
              }`}
            >
              <span className="material-symbols-outlined text-[15px]" aria-hidden="true">
                battery_charging_full
              </span>
            </button>
          </div>
        </div>

        <div className="bg-surface-container-low border border-outline-variant rounded-md p-gutter-sm">
          <svg
            viewBox="0 0 300 72"
            className="w-full h-24 overflow-visible"
            role="img"
            aria-label="Live battery level history chart"
          >
            <defs>
              <pattern id="grid-battery-tab" width="15" height="14" patternUnits="userSpaceOnUse">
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
              fill="url(#grid-battery-tab)"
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
              points={toAreaPoints(pts)}
              fill={isCharging ? 'var(--sys-chart-bat-area)' : 'var(--sys-chart-bat-discharge-area)'}
              opacity="0.65"
            />
            <polyline
              points={toPolylinePoints(pts)}
              fill="none"
              stroke={isCharging ? 'var(--sys-success)' : 'var(--sys-warning)'}
              strokeWidth="2"
              strokeLinecap="round"
              strokeLinejoin="round"
            />
          </svg>
        </div>

        <div className="grid grid-cols-2 gap-gutter-sm">
          <div className="bg-surface-container-low border border-outline-variant rounded-md p-gutter-sm flex flex-col gap-0.5">
            <span className="font-body text-body-sm text-on-surface-variant">
              Session Active
            </span>
            <span className="font-mono text-mono-md text-on-surface tabular-nums">
              {telemetry.deviceInfo.sessionUptime}
            </span>
          </div>
          <div className="bg-surface-container-low border border-outline-variant rounded-md p-gutter-sm flex flex-col gap-0.5">
            <span className="font-body text-body-sm text-on-surface-variant">
              Design Capacity
            </span>
            <span className="font-mono text-mono-md text-on-surface tabular-nums">
              {telemetry.batteryDesignMah !== null
                ? `${telemetry.batteryDesignMah.toLocaleString()} mAh`
                : 'APK Req.'}
            </span>
          </div>
        </div>
      </article>

      {/* Per App Battery Usage Accordion */}
      <details className="bg-surface-container-lowest border border-outline-variant rounded-lg overflow-hidden">
        <summary className="list-none cursor-pointer p-gutter-lg flex items-center gap-gutter-md select-none hover:bg-surface-container-low transition-colors duration-state-change">
          <span
            className="material-symbols-outlined accordion-chevron text-on-surface-variant text-[22px] transition-transform duration-surface-enter shrink-0"
            aria-hidden="true"
          >
            expand_more
          </span>
          <div className="flex-1 min-w-0 flex items-baseline justify-between gap-gutter-sm">
            <span className="font-headline text-headline-md text-on-surface shrink-0">
              Per App Battery Usage
            </span>
            <span className="font-mono text-mono-sm text-on-surface-variant truncate">
              APK Required
            </span>
          </div>
        </summary>

        <div className="px-gutter-lg pb-gutter-lg pt-gutter-sm border-t border-outline-variant bg-surface-container-low">
          <p className="font-body text-body-sm text-on-surface-variant text-pretty">
            Android restricts per-app mAh drain history to native system apps/APK bridges with BatteryStats / Usage Access permissions. Your live battery percentage and charging status above are read directly from your device.
          </p>
        </div>
      </details>

      {/* Hardware & Cell Specifications Accordion */}
      <details className="bg-surface-container-lowest border border-outline-variant rounded-lg overflow-hidden">
        <summary className="list-none cursor-pointer p-gutter-lg flex items-center gap-gutter-md select-none hover:bg-surface-container-low transition-colors duration-state-change">
          <span
            className="material-symbols-outlined accordion-chevron text-on-surface-variant text-[22px] transition-transform duration-surface-enter shrink-0"
            aria-hidden="true"
          >
            expand_more
          </span>
          <div className="flex-1 min-w-0 flex items-baseline justify-between gap-gutter-sm">
            <span className="font-headline text-headline-md text-on-surface">
              Cell Specifications
            </span>
            <span className="font-mono text-mono-sm text-on-surface-variant tabular-nums">
              {telemetry.batterySupported ? 'Web Battery API' : 'APK Required'}
            </span>
          </div>
        </summary>

        <div className="px-gutter-lg pb-gutter-lg pt-gutter-sm border-t border-outline-variant bg-surface-container-low flex flex-col gap-gutter-sm">
          <div className="flex items-center justify-between py-1 border-b border-outline-variant">
            <span className="font-body text-body-sm text-on-surface-variant">
              Battery Status API
            </span>
            <span className="font-mono text-mono-sm text-on-surface">
              {telemetry.batterySupported ? 'Active' : 'Unsupported'}
            </span>
          </div>
          <div className="flex items-center justify-between py-1 border-b border-outline-variant">
            <span className="font-body text-body-sm text-on-surface-variant">
              Design Capacity
            </span>
            <span className="font-mono text-mono-sm text-on-surface-variant tabular-nums">
              {telemetry.batteryDesignMah !== null
                ? `${telemetry.batteryDesignMah.toLocaleString()} mAh`
                : 'Requires Android APK'}
            </span>
          </div>
          <div className="flex items-center justify-between py-1">
            <span className="font-body text-body-sm text-on-surface-variant">
              Instant Current / Temp
            </span>
            <span className="font-mono text-mono-sm text-on-surface-variant">
              {telemetry.batteryMa !== null ? `${telemetry.batteryMa} mA` : 'Requires Android APK'}
            </span>
          </div>
        </div>
      </details>
    </main>
  );
};
