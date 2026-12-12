import React, { useState } from 'react';
import { useTelemetry } from '../context/TelemetryContext';

function toNetPts(ys: number[]): string {
  const step = 300 / Math.max(1, ys.length - 1);
  return ys.map((y, idx) => `${Math.round(idx * step)},${y}`).join(' ');
}

const NET_SECTIONS = ['throughput', 'interface', 'apps'] as const;
type NetSection = (typeof NET_SECTIONS)[number];

export const NetworkTab: React.FC = () => {
  const { telemetry, formatSpeed, netUnit } = useTelemetry();
  const [openMap, setOpenMap] = useState<Partial<Record<NetSection, boolean>>>({});
  const [tf, setTf] = useState<'15s' | '30s' | '1m'>('15s');

  const toggleSection = (key: NetSection) => {
    setOpenMap((prev) => ({ ...prev, [key]: !prev[key] }));
  };
  const allOpen = NET_SECTIONS.every((k) => Boolean(openMap[k]));
  const anyOpen = NET_SECTIONS.some((k) => Boolean(openMap[k]));

  const totalKbps = telemetry.netDownKbps + telemetry.netUpKbps;
  const series = telemetry.netHistory[tf];

  return (
    <main className="flex-1 p-page-margin flex flex-col gap-gutter-md pb-gutter-xl">
      {/* Active Connection Card */}
      <article className="bg-surface-container-lowest border border-outline-variant rounded-lg p-gutter-lg flex flex-col gap-gutter-md">
        <header className="flex items-start justify-between gap-gutter-sm">
          <div className="flex items-center gap-gutter-sm min-w-0">
            <div className="w-10 h-10 rounded-md bg-primary-tint text-primary flex items-center justify-center shrink-0">
              <span className="material-symbols-outlined text-[22px]" aria-hidden="true">
                wifi
              </span>
            </div>
            <div className="flex flex-col min-w-0">
              <div className="flex items-center gap-gutter-sm">
                <h2 className="font-headline text-headline-md text-on-surface truncate">
                  PixelNet_5G
                </h2>
                <span className="px-gutter-sm py-0.5 rounded-full bg-success-container text-on-success-container shrink-0">
                  <span className="font-body text-label-sm">Connected</span>
                </span>
              </div>
              <p className="font-body text-body-sm text-on-surface-variant">
                Wi-Fi 6E • 5 GHz • 1,200 Mbps link
              </p>
            </div>
          </div>
        </header>

        {/* Compact 3-Column Throughput Strip */}
        <div className="grid grid-cols-3 gap-gutter-xs">
          <div className="bg-surface-container-low border border-outline-variant rounded-md p-gutter-sm flex flex-col gap-0.5">
            <span className="font-body text-body-sm text-on-surface-variant">
              Download
            </span>
            <span className="font-mono text-mono-sm text-primary tabular-nums">
              {formatSpeed(telemetry.netDownKbps)}
            </span>
          </div>
          <div className="bg-surface-container-low border border-outline-variant rounded-md p-gutter-sm flex flex-col gap-0.5">
            <span className="font-body text-body-sm text-on-surface-variant">
              Upload
            </span>
            <span className="font-mono text-mono-sm text-secondary tabular-nums">
              {formatSpeed(telemetry.netUpKbps)}
            </span>
          </div>
          <div className="bg-surface-container-low border border-outline-variant rounded-md p-gutter-sm flex flex-col gap-0.5">
            <span className="font-body text-body-sm text-on-surface-variant">
              Latency
            </span>
            <span className="font-mono text-mono-sm text-on-surface tabular-nums">
              {telemetry.netLatencyMs} ms
            </span>
          </div>
        </div>
      </article>

      <div className="flex items-center justify-between gap-gutter-sm px-gutter-xs">
        <span className="font-body text-label-sm text-on-surface-variant uppercase">
          Network Diagnostics
        </span>
        <div className="flex items-center gap-gutter-xs">
          {!allOpen && (
            <button
              type="button"
              onClick={() => setOpenMap({ throughput: true, interface: true, apps: true })}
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

      {/* Live Throughput History Accordion */}
      <details
        open={Boolean(openMap.throughput)}
        className="bg-surface-container-lowest border border-outline-variant rounded-lg overflow-hidden"
      >
        <summary
          onClick={(e) => {
            e.preventDefault();
            toggleSection('throughput');
          }}
          className="list-none cursor-pointer p-gutter-lg flex items-center gap-gutter-md select-none hover:bg-surface-container-low transition-colors duration-state-change"
        >
          <span
            className="material-symbols-outlined accordion-chevron text-on-surface-variant text-[22px] transition-transform duration-surface-enter shrink-0"
            aria-hidden="true"
          >
            expand_more
          </span>
          <div className="flex-1 min-w-0 flex items-baseline justify-between gap-gutter-sm">
            <span className="font-headline text-headline-md text-on-surface">
              Throughput
            </span>
            <span className="font-mono text-mono-sm text-primary tabular-nums">
              {formatSpeed(totalKbps)} total
            </span>
          </div>
        </summary>

        <div className="px-gutter-lg pb-gutter-lg pt-gutter-md border-t border-outline-variant bg-surface-container-low flex flex-col gap-gutter-md">
          <div className="flex items-center justify-between gap-gutter-sm">
            <div className="flex items-center gap-gutter-md">
              <div className="flex items-center gap-gutter-xs">
                <span className="w-2.5 h-2.5 rounded-full bg-primary" />
                <span className="font-body text-label-sm text-on-surface">Down</span>
              </div>
              <div className="flex items-center gap-gutter-xs">
                <span className="w-2.5 h-2.5 rounded-full bg-secondary" />
                <span className="font-body text-label-sm text-on-surface">Up</span>
              </div>
            </div>
            <div className="flex items-center gap-gutter-xs" role="group" aria-label="Network graph timeframe">
              {(['15s', '30s', '1m'] as const).map((item) => (
                <button
                  key={item}
                  type="button"
                  aria-pressed={tf === item}
                  onClick={() => setTf(item)}
                  className={`px-gutter-sm py-0.5 rounded-full transition-colors duration-state-change ${
                    tf === item
                      ? 'bg-primary text-on-primary'
                      : 'bg-surface-container-lowest border border-outline-variant text-on-surface-variant hover:bg-surface-container'
                  }`}
                >
                  <span className="font-mono text-label-sm">{item}</span>
                </button>
              ))}
            </div>
          </div>

          <div className="bg-surface-container-lowest border border-outline-variant rounded-md p-gutter-sm">
            <svg
              viewBox="0 0 300 72"
              className="w-full h-24 overflow-visible"
              role="img"
              aria-label="Network download and upload throughput chart"
            >
              <defs>
                <pattern id="grid-net-tab" width="15" height="14" patternUnits="userSpaceOnUse">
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
                fill="url(#grid-net-tab)"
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
                {netUnit === 'Mbps' ? '8.0 Mbps' : '1 MB/s'}
              </text>
              <text x="4" y="33" fill="var(--sys-chart-text)" fontSize="9" fontFamily="Spline Sans Mono">
                {netUnit === 'Mbps' ? '4.0 Mbps' : '500 KB/s'}
              </text>
              <text x="4" y="67" fill="var(--sys-chart-text)" fontSize="9" fontFamily="Spline Sans Mono">
                0
              </text>
              <polyline
                points={toNetPts(series.down)}
                fill="none"
                stroke="var(--sys-primary)"
                strokeWidth="2"
                strokeLinecap="round"
                strokeLinejoin="round"
              />
              <polyline
                points={toNetPts(series.up)}
                fill="none"
                stroke="var(--sys-secondary)"
                strokeWidth="2"
                strokeLinecap="round"
                strokeLinejoin="round"
              />
            </svg>
          </div>
        </div>
      </details>

      {/* Interface & IP Details Accordion */}
      <details
        open={Boolean(openMap.interface)}
        className="bg-surface-container-lowest border border-outline-variant rounded-lg overflow-hidden"
      >
        <summary
          onClick={(e) => {
            e.preventDefault();
            toggleSection('interface');
          }}
          className="list-none cursor-pointer p-gutter-lg flex items-center gap-gutter-md select-none hover:bg-surface-container-low transition-colors duration-state-change"
        >
          <span
            className="material-symbols-outlined accordion-chevron text-on-surface-variant text-[22px] transition-transform duration-surface-enter shrink-0"
            aria-hidden="true"
          >
            expand_more
          </span>
          <div className="flex-1 min-w-0 flex items-baseline justify-between gap-gutter-sm">
            <span className="font-headline text-headline-md text-on-surface">
              Interface (wlan0)
            </span>
            <span className="font-mono text-mono-sm text-on-surface-variant tabular-nums">
              -52 dBm
            </span>
          </div>
        </summary>

        <div className="px-gutter-lg pb-gutter-lg pt-gutter-sm border-t border-outline-variant bg-surface-container-low flex flex-col gap-gutter-sm">
          <div className="flex items-center justify-between py-1 border-b border-outline-variant">
            <span className="font-body text-body-sm text-on-surface-variant">
              IPv4 Address
            </span>
            <span className="font-mono text-mono-sm text-on-surface tabular-nums">
              192.168.1.142
            </span>
          </div>
          <div className="flex items-center justify-between py-1 border-b border-outline-variant">
            <span className="font-body text-body-sm text-on-surface-variant">
              Gateway
            </span>
            <span className="font-mono text-mono-sm text-on-surface tabular-nums">
              192.168.1.1
            </span>
          </div>
          <div className="flex items-center justify-between py-1 border-b border-outline-variant">
            <span className="font-body text-body-sm text-on-surface-variant">
              DNS Servers
            </span>
            <span className="font-mono text-mono-sm text-on-surface tabular-nums">
              1.1.1.1, 8.8.8.8
            </span>
          </div>
          <div className="flex items-center justify-between py-1">
            <span className="font-body text-body-sm text-on-surface-variant">
              MAC Address
            </span>
            <span className="font-mono text-mono-sm text-on-surface tabular-nums">
              A4:83:E7:2B:91:04
            </span>
          </div>
        </div>
      </details>

      {/* Per-App Data Usage Accordion */}
      <details
        open={Boolean(openMap.apps)}
        className="bg-surface-container-lowest border border-outline-variant rounded-lg overflow-hidden"
      >
        <summary
          onClick={(e) => {
            e.preventDefault();
            toggleSection('apps');
          }}
          className="list-none cursor-pointer p-gutter-lg flex items-center gap-gutter-md select-none hover:bg-surface-container-low transition-colors duration-state-change"
        >
          <span
            className="material-symbols-outlined accordion-chevron text-on-surface-variant text-[22px] transition-transform duration-surface-enter shrink-0"
            aria-hidden="true"
          >
            expand_more
          </span>
          <div className="flex-1 min-w-0 flex items-baseline justify-between gap-gutter-sm">
            <span className="font-headline text-headline-md text-on-surface">
              App Data Usage
            </span>
            <span className="font-mono text-mono-sm text-on-surface-variant tabular-nums">
              3.09 GB today
            </span>
          </div>
        </summary>

        <div className="px-gutter-lg pb-gutter-lg pt-gutter-sm border-t border-outline-variant bg-surface-container-low flex flex-col gap-gutter-sm">
          <div className="bg-surface-container-lowest border border-outline-variant rounded-md px-gutter-md py-gutter-sm flex items-center justify-between gap-gutter-sm">
            <div className="flex items-center gap-gutter-sm min-w-0">
              <span className="material-symbols-outlined text-error text-[18px]" aria-hidden="true">
                play_circle
              </span>
              <span className="font-body text-title-md text-on-surface truncate">
                YouTube
              </span>
            </div>
            <span className="font-mono text-mono-sm text-primary tabular-nums shrink-0">
              1.84 GB
            </span>
          </div>

          <div className="bg-surface-container-lowest border border-outline-variant rounded-md px-gutter-md py-gutter-sm flex items-center justify-between gap-gutter-sm">
            <div className="flex items-center gap-gutter-sm min-w-0">
              <span className="material-symbols-outlined text-primary text-[18px]" aria-hidden="true">
                public
              </span>
              <span className="font-body text-title-md text-on-surface truncate">
                Chrome
              </span>
            </div>
            <span className="font-mono text-mono-sm text-on-surface tabular-nums shrink-0">
              842 MB
            </span>
          </div>

          <div className="bg-surface-container-lowest border border-outline-variant rounded-md px-gutter-md py-gutter-sm flex items-center justify-between gap-gutter-sm">
            <div className="flex items-center gap-gutter-sm min-w-0">
              <span className="material-symbols-outlined text-success text-[18px]" aria-hidden="true">
                music_note
              </span>
              <span className="font-body text-title-md text-on-surface truncate">
                Spotify
              </span>
            </div>
            <span className="font-mono text-mono-sm text-on-surface tabular-nums shrink-0">
              410 MB
            </span>
          </div>
        </div>
      </details>
    </main>
  );
};
