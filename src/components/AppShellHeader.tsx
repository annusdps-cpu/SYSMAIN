import React, { useRef } from 'react';
import { useTelemetry } from '../context/TelemetryContext';
import type { MainTab } from '../types/sysmain';

const TABS: { id: MainTab; label: string }[] = [
  { id: 'summary', label: 'Summary' },
  { id: 'processes', label: 'Processes' },
  { id: 'storage', label: 'Storage' },
  { id: 'battery', label: 'Battery' },
  { id: 'network', label: 'Network' },
  { id: 'device-info', label: 'Device Info' },
];

export const AppShellHeader: React.FC = () => {
  const {
    activeTab,
    setActiveTab,
    navigateTo,
    operationMode,
    toggleOperationMode,
    telemetry,
    formatSpeed,
    floatingOpen,
    setFloatingOpen,
    isDark,
    setThemePreference,
  } = useTelemetry();

  const tabRefs = useRef<(HTMLButtonElement | null)[]>([]);
  const totalNet = telemetry.netDownKbps + telemetry.netUpKbps;
  const isShizuku = operationMode === 'shizuku-full';

  const handleTabKeyDown = (e: React.KeyboardEvent<HTMLButtonElement>, idx: number) => {
    let nextIdx: number | null = null;
    if (e.key === 'ArrowRight') nextIdx = (idx + 1) % TABS.length;
    else if (e.key === 'ArrowLeft') nextIdx = (idx - 1 + TABS.length) % TABS.length;
    else if (e.key === 'Home') nextIdx = 0;
    else if (e.key === 'End') nextIdx = TABS.length - 1;

    if (nextIdx !== null) {
      e.preventDefault();
      setActiveTab(TABS[nextIdx].id);
      tabRefs.current[nextIdx]?.focus();
    }
  };

  return (
    <header className="sticky top-0 z-30 bg-surface border-b border-outline-variant">
      {/* Top Bar */}
      <div className="px-gutter-lg pt-gutter-md pb-gutter-sm flex items-start justify-between gap-gutter-sm">
        <div className="flex items-start gap-gutter-sm min-w-0">
          <div className="flex flex-col gap-gutter-xs min-w-0">
            <div className="flex items-center gap-gutter-sm">
              <button
                type="button"
                onClick={() => navigateTo('welcome')}
                title="Open Welcome & Onboarding"
                className="font-headline text-headline-lg text-on-surface tracking-tight text-left hover:text-primary transition-colors duration-state-change"
              >
                SYSMAIN
              </button>
              <button
                type="button"
                id="op-mode-badge"
                onClick={toggleOperationMode}
                title={`Running mode: ${isShizuku ? 'Shizuku' : 'Native'} (tap to switch)`}
                aria-label={`App operation mode: ${isShizuku ? 'Shizuku' : 'Native'}`}
                className={`inline-flex items-center gap-1 px-gutter-sm py-0.5 rounded-full transition-colors duration-state-change ${
                  isShizuku
                    ? 'bg-success-container text-on-success-container'
                    : 'bg-primary-tint text-primary'
                }`}
              >
                <span
                  className={`w-1.5 h-1.5 rounded-full ${
                    isShizuku ? 'bg-success' : 'bg-primary'
                  }`}
                />
                <span className="font-mono text-label-sm">
                  {isShizuku ? 'SHIZUKU' : 'NATIVE'}
                </span>
              </button>
            </div>

            {/* Live Self-Telemetry Strip */}
            <div className="flex flex-wrap items-center gap-x-gutter-sm gap-y-0.5 text-on-surface-variant">
              <span className="font-mono text-mono-sm tabular-nums">
                {telemetry.source === 'native-bridge' ? 'APK LIVE' : 'WEB LIVE'}
              </span>
              <span aria-hidden="true" className="text-outline">
                •
              </span>
              <span className="font-mono text-mono-sm tabular-nums">
                CPU {telemetry.selfCpu.toFixed(0)}%
              </span>
              <span aria-hidden="true" className="text-outline">
                •
              </span>
              <span className="font-mono text-mono-sm tabular-nums">
                HEAP {telemetry.selfRamMb !== null ? `${telemetry.selfRamMb} MB` : 'N/A'}
              </span>
              <span aria-hidden="true" className="text-outline">
                •
              </span>
              <span className="font-mono text-mono-sm tabular-nums text-primary">
                {formatSpeed(totalNet)}
              </span>
            </div>
          </div>
        </div>

        <div className="flex items-center shrink-0">
          <button
            type="button"
            onClick={() => setThemePreference(isDark ? 'light' : 'dark')}
            aria-label={isDark ? 'Switch to Light Mode' : 'Switch to Dark Mode'}
            title={isDark ? 'Light Mode' : 'Dark Mode'}
            className="inline-flex items-center justify-center w-9 h-9 rounded-full text-on-surface-variant hover:bg-surface-container hover:text-on-surface transition-colors duration-state-change ease-state-change shrink-0"
          >
            <span className="material-symbols-outlined text-[20px]" aria-hidden="true">
              {isDark ? 'light_mode' : 'dark_mode'}
            </span>
          </button>
          <button
            type="button"
            onClick={() => setFloatingOpen(!floatingOpen)}
            aria-label="Open Floating Window"
            aria-pressed={floatingOpen}
            title="Open Floating Window"
            className={`inline-flex items-center justify-center w-9 h-9 rounded-full transition-colors duration-state-change ease-state-change shrink-0 ${
              floatingOpen
                ? 'bg-primary-tint text-primary'
                : 'text-on-surface-variant hover:bg-surface-container hover:text-on-surface'
            }`}
          >
            <span className="material-symbols-outlined text-[21px]" aria-hidden="true">
              picture_in_picture_alt
            </span>
          </button>
          <button
            type="button"
            onClick={() => navigateTo('settings')}
            aria-label="Open Settings"
            title="Settings"
            className="inline-flex items-center justify-center w-9 h-9 -mr-gutter-xs rounded-full text-on-surface-variant hover:bg-surface-container hover:text-on-surface transition-colors duration-state-change ease-state-change shrink-0"
          >
            <span className="material-symbols-outlined text-[21px]" aria-hidden="true">
              settings
            </span>
          </button>
        </div>
      </div>

      {/* 6-Tab Material 3 Scrollable Strip */}
      <nav aria-label="Primary sections">
        <div
          role="tablist"
          aria-label="SYSMAIN modules"
          className="flex items-center overflow-x-auto no-scrollbar px-gutter-sm"
        >
          {TABS.map((tab, idx) => {
            const selected = activeTab === tab.id;
            return (
              <button
                key={tab.id}
                ref={(el) => {
                  tabRefs.current[idx] = el;
                }}
                role="tab"
                id={`tab-${tab.id}`}
                type="button"
                aria-selected={selected}
                tabIndex={selected ? 0 : -1}
                onClick={() => setActiveTab(tab.id)}
                onKeyDown={(e) => handleTabKeyDown(e, idx)}
                className={`shrink-0 px-gutter-md py-gutter-md border-b-2 transition-colors duration-state-change whitespace-nowrap ${
                  selected
                    ? 'text-primary border-primary'
                    : 'text-on-surface-variant hover:text-on-surface border-transparent'
                }`}
              >
                <span className="font-body text-label-lg">{tab.label}</span>
              </button>
            );
          })}
        </div>
      </nav>
    </header>
  );
};
