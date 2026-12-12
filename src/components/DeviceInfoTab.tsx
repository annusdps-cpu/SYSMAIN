import React, { useState } from 'react';
import { useTelemetry } from '../context/TelemetryContext';

const DEVICE_SECTIONS = ['soc', 'memory', 'display', 'os'] as const;
type DeviceSection = (typeof DEVICE_SECTIONS)[number];

export const DeviceInfoTab: React.FC = () => {
  const { telemetry } = useTelemetry();
  const { deviceInfo } = telemetry;
  const [openMap, setOpenMap] = useState<Partial<Record<DeviceSection, boolean>>>({});

  const toggleSection = (key: DeviceSection) => {
    setOpenMap((prev) => ({ ...prev, [key]: !prev[key] }));
  };
  const allOpen = DEVICE_SECTIONS.every((k) => Boolean(openMap[k]));
  const anyOpen = DEVICE_SECTIONS.some((k) => Boolean(openMap[k]));

  return (
    <main className="flex-1 p-page-margin flex flex-col gap-gutter-md pb-gutter-xl">
      {/* Live Device Identity Card */}
      <article className="bg-surface-container-lowest border border-outline-variant rounded-lg p-gutter-lg flex flex-col gap-gutter-md">
        <header className="flex items-start justify-between gap-gutter-sm">
          <div className="flex items-center gap-gutter-md min-w-0">
            <div className="w-11 h-11 rounded-md bg-primary-tint text-primary flex items-center justify-center shrink-0">
              <span className="material-symbols-outlined text-[24px]" aria-hidden="true">
                smartphone
              </span>
            </div>
            <div className="flex flex-col min-w-0">
              <h2 className="font-headline text-headline-md text-on-surface truncate">
                {deviceInfo.model}
              </h2>
              <p className="font-mono text-mono-sm text-on-surface-variant truncate">
                {deviceInfo.manufacturer} • {deviceInfo.architecture}
              </p>
            </div>
          </div>
          <span className="px-gutter-sm py-0.5 rounded-full bg-success-container text-on-success-container shrink-0">
            <span className="font-body text-label-sm">{deviceInfo.osLabel}</span>
          </span>
        </header>

        <div className="grid grid-cols-2 gap-gutter-sm pt-gutter-xs border-t border-outline-variant">
          <div className="bg-surface-container-low border border-outline-variant rounded-md p-gutter-sm flex flex-col gap-0.5">
            <span className="font-body text-body-sm text-on-surface-variant">
              Session Uptime
            </span>
            <span className="font-mono text-mono-md text-on-surface tabular-nums">
              {deviceInfo.sessionUptime}
            </span>
          </div>
          <div className="bg-surface-container-low border border-outline-variant rounded-md p-gutter-sm flex flex-col gap-0.5">
            <span className="font-body text-body-sm text-on-surface-variant">
              Security Patch
            </span>
            <span className="font-mono text-mono-md text-on-surface tabular-nums">
              {deviceInfo.securityPatch ?? 'APK Req.'}
            </span>
          </div>
        </div>
      </article>

      <div className="flex items-center justify-between gap-gutter-sm px-gutter-xs">
        <span className="font-body text-label-sm text-on-surface-variant uppercase">
          Hardware Specifications
        </span>
        <div className="flex items-center gap-gutter-xs">
          {!allOpen && (
            <button
              type="button"
              onClick={() => setOpenMap({ soc: true, memory: true, display: true, os: true })}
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

      {/* SoC & Compute Accordion */}
      <details
        open={Boolean(openMap.soc)}
        className="bg-surface-container-lowest border border-outline-variant rounded-lg overflow-hidden"
      >
        <summary
          onClick={(e) => {
            e.preventDefault();
            toggleSection('soc');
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
              SoC &amp; Compute
            </span>
            <span className="font-mono text-mono-sm text-primary">
              {deviceInfo.logicalCores} Logical Cores
            </span>
          </div>
        </summary>

        <div className="px-gutter-lg pb-gutter-lg pt-gutter-sm border-t border-outline-variant bg-surface-container-low flex flex-col gap-gutter-sm">
          <div className="flex items-center justify-between py-1 border-b border-outline-variant">
            <span className="font-body text-body-sm text-on-surface-variant">
              Hardware Concurrency
            </span>
            <span className="font-mono text-mono-sm text-on-surface tabular-nums">
              {deviceInfo.logicalCores} Threads
            </span>
          </div>
          <div className="flex items-center justify-between py-1 border-b border-outline-variant">
            <span className="font-body text-body-sm text-on-surface-variant">
              Architecture
            </span>
            <span className="font-mono text-mono-sm text-on-surface">
              {deviceInfo.architecture}
            </span>
          </div>
          <div className="flex items-center justify-between py-1">
            <span className="font-body text-body-sm text-on-surface-variant">
              SoC Model
            </span>
            <span className="font-mono text-mono-sm text-on-surface-variant">
              {deviceInfo.socName ?? 'Requires Android APK'}
            </span>
          </div>
        </div>
      </details>

      {/* Memory & Storage Accordion */}
      <details
        open={Boolean(openMap.memory)}
        className="bg-surface-container-lowest border border-outline-variant rounded-lg overflow-hidden"
      >
        <summary
          onClick={(e) => {
            e.preventDefault();
            toggleSection('memory');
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
            <span className="font-headline text-headline-md text-on-surface shrink-0">
              Memory &amp; Storage
            </span>
            <span className="font-mono text-mono-sm text-on-surface-variant truncate">
              {deviceInfo.deviceMemoryGb ? `${deviceInfo.deviceMemoryGb} GB RAM` : 'Web Quota'}
            </span>
          </div>
        </summary>

        <div className="px-gutter-lg pb-gutter-lg pt-gutter-sm border-t border-outline-variant bg-surface-container-low flex flex-col gap-gutter-sm">
          <div className="flex items-center justify-between py-1 border-b border-outline-variant">
            <span className="font-body text-body-sm text-on-surface-variant">
              Device RAM (Browser Hint)
            </span>
            <span className="font-mono text-mono-sm text-on-surface tabular-nums">
              {deviceInfo.deviceMemoryGb ? `${deviceInfo.deviceMemoryGb} GB` : 'Unavailable'}
            </span>
          </div>
          <div className="flex items-center justify-between py-1 border-b border-outline-variant">
            <span className="font-body text-body-sm text-on-surface-variant">
              JS Heap Used / Limit
            </span>
            <span className="font-mono text-mono-sm text-on-surface tabular-nums">
              {telemetry.selfRamMb !== null
                ? `${telemetry.selfRamMb} / ${telemetry.jsHeapLimitMb ?? '—'} MB`
                : 'Unavailable'}
            </span>
          </div>
          <div className="flex items-center justify-between py-1">
            <span className="font-body text-body-sm text-on-surface-variant">
              Web Storage Quota
            </span>
            <span className="font-mono text-mono-sm text-on-surface tabular-nums">
              {telemetry.webStorageQuotaGb !== null
                ? `${telemetry.webStorageQuotaGb} GB`
                : 'Reading...'}
            </span>
          </div>
        </div>
      </details>

      {/* Display & Sensors Accordion */}
      <details
        open={Boolean(openMap.display)}
        className="bg-surface-container-lowest border border-outline-variant rounded-lg overflow-hidden"
      >
        <summary
          onClick={(e) => {
            e.preventDefault();
            toggleSection('display');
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
            <span className="font-headline text-headline-md text-on-surface shrink-0">
              Display &amp; Refresh
            </span>
            <span className="font-mono text-mono-sm text-primary truncate tabular-nums">
              {deviceInfo.refreshRateHz} Hz • {deviceInfo.dpr}x DPR
            </span>
          </div>
        </summary>

        <div className="px-gutter-lg pb-gutter-lg pt-gutter-sm border-t border-outline-variant bg-surface-container-low flex flex-col gap-gutter-sm">
          <div className="flex items-center justify-between py-1 border-b border-outline-variant">
            <span className="font-body text-body-sm text-on-surface-variant">
              Physical Pixels
            </span>
            <span className="font-mono text-mono-sm text-on-surface tabular-nums">
              {deviceInfo.screenResolution}
            </span>
          </div>
          <div className="flex items-center justify-between py-1 border-b border-outline-variant">
            <span className="font-body text-body-sm text-on-surface-variant">
              Density Scale (DPR)
            </span>
            <span className="font-mono text-mono-sm text-on-surface tabular-nums">
              {deviceInfo.dpr}x
            </span>
          </div>
          <div className="flex items-center justify-between py-1">
            <span className="font-body text-body-sm text-on-surface-variant">
              Live Measured Refresh
            </span>
            <span className="font-mono text-mono-sm text-success tabular-nums">
              {deviceInfo.refreshRateHz} Hz
            </span>
          </div>
        </div>
      </details>

      {/* OS & Kernel Accordion */}
      <details
        open={Boolean(openMap.os)}
        className="bg-surface-container-lowest border border-outline-variant rounded-lg overflow-hidden"
      >
        <summary
          onClick={(e) => {
            e.preventDefault();
            toggleSection('os');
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
              OS &amp; Runtime
            </span>
            <span className="font-mono text-mono-sm text-on-surface-variant truncate">
              {deviceInfo.userAgentVersion}
            </span>
          </div>
        </summary>

        <div className="px-gutter-lg pb-gutter-lg pt-gutter-sm border-t border-outline-variant bg-surface-container-low flex flex-col gap-gutter-sm">
          <div className="flex items-center justify-between py-1 border-b border-outline-variant">
            <span className="font-body text-body-sm text-on-surface-variant">
              Platform OS
            </span>
            <span className="font-mono text-mono-sm text-on-surface">
              {deviceInfo.osLabel}
            </span>
          </div>
          <div className="flex items-center justify-between py-1 border-b border-outline-variant">
            <span className="font-body text-body-sm text-on-surface-variant">
              WebEngine
            </span>
            <span className="font-mono text-mono-sm text-on-surface">
              {deviceInfo.userAgentVersion}
            </span>
          </div>
          <div className="flex items-center justify-between py-1 border-b border-outline-variant">
            <span className="font-body text-body-sm text-on-surface-variant">
              Kernel / Build ID
            </span>
            <span className="font-mono text-mono-sm text-on-surface-variant">
              {deviceInfo.kernelVersion ?? 'Requires Android APK'}
            </span>
          </div>
          <div className="flex items-center justify-between py-1">
            <span className="font-body text-body-sm text-on-surface-variant">
              SELinux
            </span>
            <span className="font-mono text-mono-sm text-on-surface-variant">
              {deviceInfo.selinuxStatus ?? 'Requires Android APK'}
            </span>
          </div>
        </div>
      </details>
    </main>
  );
};
