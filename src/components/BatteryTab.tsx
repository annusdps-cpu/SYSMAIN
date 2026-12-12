import React, { useState } from 'react';
import { useTelemetry } from '../context/TelemetryContext';

type BatRange = '6h' | '12h' | '24h' | 'last';

const BASE_SERIES: Record<
  BatRange,
  {
    durationLabel: string;
    charge: string;
    chargeArea: string;
    dischargeX: number[];
  }
> = {
  '6h': {
    durationLabel: 'Last 6h',
    charge: '0,38 60,12',
    chargeArea: '0,70 0,38 60,12 60,70',
    dischargeX: [60, 120, 180, 240, 300],
  },
  '12h': {
    durationLabel: 'Last 12h',
    charge: '0,48 90,8',
    chargeArea: '0,70 0,48 90,8 90,70',
    dischargeX: [90, 150, 210, 270, 300],
  },
  '24h': {
    durationLabel: 'Last 24h',
    charge: '0,56 75,8',
    chargeArea: '0,70 0,56 75,8 75,70',
    dischargeX: [75, 135, 195, 255, 300],
  },
  last: {
    durationLabel: 'Since last charge',
    charge: '0,54 45,8',
    chargeArea: '0,70 0,54 45,8 45,70',
    dischargeX: [45, 110, 175, 240, 300],
  },
};

const APP_USAGE_BY_RANGE: Record<
  BatRange,
  {
    name: string;
    icon: string;
    iconColor: string;
    barColor: string;
    pct: number;
    mah: number;
  }[]
> = {
  '6h': [
    { name: 'Screen (LTPO OLED)', icon: 'smartphone', iconColor: 'text-primary', barColor: 'bg-primary', pct: 28, mah: 324 },
    { name: 'Chrome', icon: 'public', iconColor: 'text-primary', barColor: 'bg-primary-container', pct: 18, mah: 208 },
    { name: 'Spotify', icon: 'music_note', iconColor: 'text-success', barColor: 'bg-secondary', pct: 11, mah: 127 },
  ],
  '12h': [
    { name: 'Screen (LTPO OLED)', icon: 'smartphone', iconColor: 'text-primary', barColor: 'bg-primary', pct: 31, mah: 612 },
    { name: 'Chrome', icon: 'public', iconColor: 'text-primary', barColor: 'bg-primary-container', pct: 16, mah: 318 },
    { name: 'Spotify', icon: 'music_note', iconColor: 'text-success', barColor: 'bg-secondary', pct: 14, mah: 274 },
  ],
  '24h': [
    { name: 'Screen (LTPO OLED)', icon: 'smartphone', iconColor: 'text-primary', barColor: 'bg-primary', pct: 34, mah: 1180 },
    { name: 'Chrome', icon: 'public', iconColor: 'text-primary', barColor: 'bg-primary-container', pct: 15, mah: 520 },
    { name: 'Spotify', icon: 'music_note', iconColor: 'text-success', barColor: 'bg-secondary', pct: 12, mah: 416 },
  ],
  last: [
    { name: 'Screen (LTPO OLED)', icon: 'smartphone', iconColor: 'text-primary', barColor: 'bg-primary', pct: 26, mah: 265 },
    { name: 'Chrome', icon: 'public', iconColor: 'text-primary', barColor: 'bg-primary-container', pct: 19, mah: 194 },
    { name: 'Spotify', icon: 'music_note', iconColor: 'text-success', barColor: 'bg-secondary', pct: 9, mah: 92 },
  ],
};

export const BatteryTab: React.FC = () => {
  const { telemetry, formatTemp } = useTelemetry();
  const [range, setRange] = useState<BatRange>('6h');

  const cfg = BASE_SERIES[range];
  const dischargePts = cfg.dischargeX
    .map((x, i) => `${x},${telemetry.batTabDischargePoints[i] ?? 32}`)
    .join(' ');
  const dischargeAreaPts = `${cfg.dischargeX[0]},70 ${dischargePts} 300,70`;

  return (
    <main className="flex-1 p-page-margin flex flex-col gap-gutter-md pb-gutter-xl">
      {/* Battery Charge & Power Overview Card */}
      <article className="bg-surface-container-lowest border border-outline-variant rounded-lg p-gutter-lg flex flex-col gap-gutter-md">
        <header className="flex items-start justify-between gap-gutter-sm">
          <div className="flex flex-col gap-0.5">
            <div className="flex items-baseline gap-gutter-sm">
              <span className="font-headline text-display-lg-mobile text-on-surface tabular-nums">
                {telemetry.batteryPct}%
              </span>
              <span className="inline-flex items-center gap-gutter-xs px-gutter-sm py-0.5 rounded-full bg-warning-container text-on-warning-container">
                <span className="material-symbols-outlined text-[14px]" aria-hidden="true">
                  battery_horiz_075
                </span>
                <span className="font-body text-label-sm">Discharging</span>
              </span>
            </div>
            <p className="font-body text-body-sm text-on-surface-variant">
              ~11h 40m remaining • Screen-on est. 5h 15m
            </p>
          </div>
          <div className="w-10 h-10 rounded-md bg-success-container text-on-success-container flex items-center justify-center shrink-0">
            <span className="material-symbols-outlined text-[22px]" aria-hidden="true">
              battery_charging_80
            </span>
          </div>
        </header>

        {/* Charge Level Track */}
        <div className="w-full h-3 rounded-full bg-surface-container-high overflow-hidden">
          <div
            className="h-full rounded-full bg-success"
            style={{ width: `${telemetry.batteryPct}%` }}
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
            {telemetry.batteryMa} mA • {telemetry.batteryWatts.toFixed(1)} W
          </span>
        </div>

        {/* Compact 3-Column Metrics Strip */}
        <div className="grid grid-cols-3 gap-gutter-xs">
          <div className="bg-surface-container-low border border-outline-variant rounded-md p-gutter-sm flex flex-col gap-0.5">
            <span className="font-body text-body-sm text-on-surface-variant">Temp</span>
            <span className="font-mono text-mono-sm text-on-surface tabular-nums">
              {formatTemp(telemetry.batteryTempC)}
            </span>
          </div>
          <div className="bg-surface-container-low border border-outline-variant rounded-md p-gutter-sm flex flex-col gap-0.5">
            <span className="font-body text-body-sm text-on-surface-variant">Voltage</span>
            <span className="font-mono text-mono-sm text-on-surface tabular-nums">
              {telemetry.batteryVoltage.toFixed(2)} V
            </span>
          </div>
          <div className="bg-surface-container-low border border-outline-variant rounded-md p-gutter-sm flex flex-col gap-0.5">
            <span className="font-body text-body-sm text-on-surface-variant">Health</span>
            <span className="font-mono text-mono-sm text-success tabular-nums">
              Good (96%)
            </span>
          </div>
        </div>
      </article>

      {/* Battery History Card (Non-collapsible) */}
      <article className="bg-surface-container-lowest border border-outline-variant rounded-lg p-gutter-lg flex flex-col gap-gutter-md">
        <header className="flex items-baseline justify-between gap-gutter-sm">
          <h2 className="font-headline text-headline-md text-on-surface">
            Battery History
          </h2>
          <span className="font-mono text-mono-sm text-on-surface-variant tabular-nums">
            -3.6% / hr avg
          </span>
        </header>

        <div className="flex items-center justify-between gap-gutter-sm">
          <div className="flex items-center gap-gutter-md">
            <div className="flex items-center gap-gutter-xs">
              <span className="w-2.5 h-2.5 rounded-full bg-success" />
              <span className="font-body text-label-sm text-on-surface">Charging</span>
            </div>
            <div className="flex items-center gap-gutter-xs">
              <span className="w-2.5 h-2.5 rounded-full bg-warning" />
              <span className="font-body text-label-sm text-on-surface">
                Discharging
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
              aria-label="Since last full charge"
              title="Since last full charge"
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
            aria-label="Battery charging and discharging history chart"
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
              points={cfg.chargeArea}
              fill="var(--sys-chart-bat-area)"
              opacity="0.55"
            />
            <polygon
              points={dischargeAreaPts}
              fill="var(--sys-chart-bat-discharge-area)"
              opacity="0.75"
            />
            <polyline
              points={cfg.charge}
              fill="none"
              stroke="var(--sys-success)"
              strokeWidth="2"
              strokeLinecap="round"
              strokeLinejoin="round"
            />
            <polyline
              points={dischargePts}
              fill="none"
              stroke="var(--sys-warning)"
              strokeWidth="2"
              strokeLinecap="round"
              strokeLinejoin="round"
            />
          </svg>
        </div>

        {/* Last Full Charge Date & Time */}
        <div className="flex items-center justify-between gap-gutter-sm bg-surface-container-low border border-outline-variant rounded-md px-gutter-md py-gutter-sm">
          <div className="flex items-center gap-gutter-xs">
            <span className="material-symbols-outlined text-success text-[18px]" aria-hidden="true">
              event_available
            </span>
            <span className="font-body text-body-sm text-on-surface">
              Last Full Charge
            </span>
          </div>
          <span className="font-mono text-mono-sm text-on-surface tabular-nums">
            Dec 12, 2026 • 06:15 AM
          </span>
        </div>

        <div className="grid grid-cols-2 gap-gutter-sm">
          <div className="bg-surface-container-low border border-outline-variant rounded-md p-gutter-sm flex flex-col gap-0.5">
            <span className="font-body text-body-sm text-on-surface-variant">
              Screen On
            </span>
            <span className="font-mono text-mono-md text-on-surface tabular-nums">
              3h 42m
            </span>
          </div>
          <div className="bg-surface-container-low border border-outline-variant rounded-md p-gutter-sm flex flex-col gap-0.5">
            <span className="font-body text-body-sm text-on-surface-variant">
              Deep Sleep
            </span>
            <span className="font-mono text-mono-md text-on-surface tabular-nums">
              4h 18m (92%)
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
              {cfg.durationLabel}
            </span>
          </div>
        </summary>

        <div className="px-gutter-lg pb-gutter-lg pt-gutter-sm border-t border-outline-variant bg-surface-container-low flex flex-col gap-gutter-sm">
          {APP_USAGE_BY_RANGE[range].map((app) => (
            <div
              key={app.name}
              className="bg-surface-container-lowest border border-outline-variant rounded-md px-gutter-md py-gutter-sm flex flex-col gap-gutter-xs"
            >
              <div className="flex items-center justify-between gap-gutter-sm">
                <div className="flex items-center gap-gutter-sm min-w-0">
                  <span className={`material-symbols-outlined ${app.iconColor} text-[18px]`} aria-hidden="true">
                    {app.icon}
                  </span>
                  <span className="font-body text-title-md text-on-surface truncate">
                    {app.name}
                  </span>
                </div>
                <span className="font-mono text-mono-sm text-primary tabular-nums shrink-0">
                  {app.pct}% • {app.mah.toLocaleString()} mAh
                </span>
              </div>
              <div className="w-full h-1.5 rounded-full bg-surface-container-high overflow-hidden">
                <div className={`h-full rounded-full ${app.barColor}`} style={{ width: `${app.pct}%` }} />
              </div>
            </div>
          ))}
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
              184 cycles
            </span>
          </div>
        </summary>

        <div className="px-gutter-lg pb-gutter-lg pt-gutter-sm border-t border-outline-variant bg-surface-container-low flex flex-col gap-gutter-sm">
          <div className="flex items-center justify-between py-1 border-b border-outline-variant">
            <span className="font-body text-body-sm text-on-surface-variant">
              Technology
            </span>
            <span className="font-mono text-mono-sm text-on-surface">
              Li-Ion Polymer
            </span>
          </div>
          <div className="flex items-center justify-between py-1 border-b border-outline-variant">
            <span className="font-body text-body-sm text-on-surface-variant">
              Design Capacity
            </span>
            <span className="font-mono text-mono-sm text-on-surface tabular-nums">
              4,575 mAh
            </span>
          </div>
          <div className="flex items-center justify-between py-1 border-b border-outline-variant">
            <span className="font-body text-body-sm text-on-surface-variant">
              Est. Full Capacity
            </span>
            <span className="font-mono text-mono-sm text-on-surface tabular-nums">
              4,392 mAh
            </span>
          </div>
          <div className="flex items-center justify-between py-1">
            <span className="font-body text-body-sm text-on-surface-variant">
              Fast Charge
            </span>
            <span className="font-mono text-mono-sm text-on-surface">
              USB-PD 3.0 PPS (30W)
            </span>
          </div>
        </div>
      </details>
    </main>
  );
};
