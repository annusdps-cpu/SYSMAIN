import React, { useState } from 'react';

const DEVICE_SECTIONS = ['soc', 'memory', 'display', 'os'] as const;
type DeviceSection = (typeof DEVICE_SECTIONS)[number];

export const DeviceInfoTab: React.FC = () => {
  const [openMap, setOpenMap] = useState<Partial<Record<DeviceSection, boolean>>>({});

  const toggleSection = (key: DeviceSection) => {
    setOpenMap((prev) => ({ ...prev, [key]: !prev[key] }));
  };
  const allOpen = DEVICE_SECTIONS.every((k) => Boolean(openMap[k]));
  const anyOpen = DEVICE_SECTIONS.some((k) => Boolean(openMap[k]));

  return (
    <main className="flex-1 p-page-margin flex flex-col gap-gutter-md pb-gutter-xl">
      {/* Device Identity Card */}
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
                Pixel 8 Pro
              </h2>
              <p className="font-mono text-mono-sm text-on-surface-variant truncate">
                Google • husky • arm64-v8a
              </p>
            </div>
          </div>
          <span className="px-gutter-sm py-0.5 rounded-full bg-success-container text-on-success-container shrink-0">
            <span className="font-body text-label-sm">Android 17</span>
          </span>
        </header>

        <div className="grid grid-cols-2 gap-gutter-sm pt-gutter-xs border-t border-outline-variant">
          <div className="bg-surface-container-low border border-outline-variant rounded-md p-gutter-sm flex flex-col gap-0.5">
            <span className="font-body text-body-sm text-on-surface-variant">
              System Uptime
            </span>
            <span className="font-mono text-mono-md text-on-surface tabular-nums">
              4d 11h 24m
            </span>
          </div>
          <div className="bg-surface-container-low border border-outline-variant rounded-md p-gutter-sm flex flex-col gap-0.5">
            <span className="font-body text-body-sm text-on-surface-variant">
              Security Patch
            </span>
            <span className="font-mono text-mono-md text-on-surface tabular-nums">
              Dec 5, 2026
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
              Tensor G3 (4nm)
            </span>
          </div>
        </summary>

        <div className="px-gutter-lg pb-gutter-lg pt-gutter-sm border-t border-outline-variant bg-surface-container-low flex flex-col gap-gutter-sm">
          <div className="flex items-center justify-between py-1 border-b border-outline-variant">
            <span className="font-body text-body-sm text-on-surface-variant">
              Processor
            </span>
            <span className="font-mono text-mono-sm text-on-surface">
              Google Tensor G3
            </span>
          </div>
          <div className="flex items-center justify-between py-1 border-b border-outline-variant">
            <span className="font-body text-body-sm text-on-surface-variant">
              CPU Topology
            </span>
            <span className="font-mono text-mono-sm text-on-surface">
              1x X3 • 4x A715 • 4x A510
            </span>
          </div>
          <div className="flex items-center justify-between py-1 border-b border-outline-variant">
            <span className="font-body text-body-sm text-on-surface-variant">GPU</span>
            <span className="font-mono text-mono-sm text-on-surface">
              Mali-G715 MC7
            </span>
          </div>
          <div className="flex items-center justify-between py-1">
            <span className="font-body text-body-sm text-on-surface-variant">
              Instruction Set
            </span>
            <span className="font-mono text-mono-sm text-on-surface">
              ARMv9-A (64-bit)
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
              12 / 256 GB
            </span>
          </div>
        </summary>

        <div className="px-gutter-lg pb-gutter-lg pt-gutter-sm border-t border-outline-variant bg-surface-container-low flex flex-col gap-gutter-sm">
          <div className="flex items-center justify-between py-1 border-b border-outline-variant">
            <span className="font-body text-body-sm text-on-surface-variant">
              System RAM
            </span>
            <span className="font-mono text-mono-sm text-on-surface">
              12 GB LPDDR5X
            </span>
          </div>
          <div className="flex items-center justify-between py-1 border-b border-outline-variant">
            <span className="font-body text-body-sm text-on-surface-variant">
              ZRAM Swap
            </span>
            <span className="font-mono text-mono-sm text-on-surface tabular-nums">
              4.0 GB (LZ4)
            </span>
          </div>
          <div className="flex items-center justify-between py-1 border-b border-outline-variant">
            <span className="font-body text-body-sm text-on-surface-variant">
              Internal Flash
            </span>
            <span className="font-mono text-mono-sm text-on-surface">
              256 GB UFS 3.1
            </span>
          </div>
          <div className="flex items-center justify-between py-1">
            <span className="font-body text-body-sm text-on-surface-variant">
              Encryption
            </span>
            <span className="font-mono text-mono-sm text-success">
              File-Based (AES-256)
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
              Display &amp; Sensors
            </span>
            <span className="font-mono text-mono-sm text-on-surface-variant truncate">
              120 Hz • 24
            </span>
          </div>
        </summary>

        <div className="px-gutter-lg pb-gutter-lg pt-gutter-sm border-t border-outline-variant bg-surface-container-low flex flex-col gap-gutter-sm">
          <div className="flex items-center justify-between py-1 border-b border-outline-variant">
            <span className="font-body text-body-sm text-on-surface-variant">Panel</span>
            <span className="font-mono text-mono-sm text-on-surface">
              6.7&quot; LTPO OLED
            </span>
          </div>
          <div className="flex items-center justify-between py-1 border-b border-outline-variant">
            <span className="font-body text-body-sm text-on-surface-variant">
              Resolution
            </span>
            <span className="font-mono text-mono-sm text-on-surface tabular-nums">
              1344 × 2992 (489 dpi)
            </span>
          </div>
          <div className="flex items-center justify-between py-1 border-b border-outline-variant">
            <span className="font-body text-body-sm text-on-surface-variant">
              Refresh Rate
            </span>
            <span className="font-mono text-mono-sm text-on-surface tabular-nums">
              1–120 Hz Adaptive
            </span>
          </div>
          <div className="flex items-center justify-between py-1">
            <span className="font-body text-body-sm text-on-surface-variant">
              Active Sensors
            </span>
            <span className="font-mono text-mono-sm text-on-surface tabular-nums">
              24 (Gyro, Barometer...)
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
              OS &amp; Kernel
            </span>
            <span className="font-mono text-mono-sm text-on-surface-variant">
              API 37 • Enforcing
            </span>
          </div>
        </summary>

        <div className="px-gutter-lg pb-gutter-lg pt-gutter-sm border-t border-outline-variant bg-surface-container-low flex flex-col gap-gutter-sm">
          <div className="flex items-center justify-between py-1 border-b border-outline-variant">
            <span className="font-body text-body-sm text-on-surface-variant">
              Build ID
            </span>
            <span className="font-mono text-mono-sm text-on-surface">
              BP2A.261105.012
            </span>
          </div>
          <div className="flex items-center justify-between py-1 border-b border-outline-variant">
            <span className="font-body text-body-sm text-on-surface-variant">Kernel</span>
            <span className="font-mono text-mono-sm text-on-surface">
              6.6.42-android17-4k
            </span>
          </div>
          <div className="flex items-center justify-between py-1 border-b border-outline-variant">
            <span className="font-body text-body-sm text-on-surface-variant">
              SELinux
            </span>
            <span className="font-mono text-mono-sm text-success">Enforcing</span>
          </div>
          <div className="flex items-center justify-between py-1">
            <span className="font-body text-body-sm text-on-surface-variant">
              Bootloader
            </span>
            <span className="font-mono text-mono-sm text-on-surface">Locked</span>
          </div>
        </div>
      </details>
    </main>
  );
};
