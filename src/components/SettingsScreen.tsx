import React, { useState } from 'react';
import { useTelemetry } from '../context/TelemetryContext';
import type { OperationMode, ThemePreference } from '../types/sysmain';

export const SettingsScreen: React.FC = () => {
  const {
    navigateTo,
    themePreference,
    setThemePreference,
    tempUnit,
    setTempUnit,
    netUnit,
    setNetUnit,
    keepScreenOn,
    setKeepScreenOn,
    operationMode,
    setOperationMode,
    floatingPrefs,
    updateFloatingPrefs,
    grantedCount,
    permissions,
    resetPreferences,
    telemetry,
  } = useTelemetry();

  const [resetDone, setResetDone] = useState(false);

  const activeMetricCount = [
    floatingPrefs.showCpu,
    floatingPrefs.showRam,
    floatingPrefs.showNet,
    floatingPrefs.showBattery,
  ].filter(Boolean).length;

  const handleReset = () => {
    resetPreferences();
    setResetDone(true);
    window.setTimeout(() => setResetDone(false), 1500);
  };

  return (
    <div className="min-h-screen w-full max-w-[390px] mx-auto bg-surface md:border-x md:border-outline-variant md:shadow-sm flex flex-col">
      {/* Contextual Settings Header */}
      <header className="sticky top-0 z-30 bg-surface border-b border-outline-variant px-gutter-lg py-gutter-md flex items-center justify-between gap-gutter-sm">
        <div className="flex items-center gap-gutter-sm min-w-0">
          <button
            type="button"
            onClick={() => navigateTo('dashboard')}
            aria-label="Back to SYSMAIN"
            className="inline-flex items-center justify-center w-10 h-10 -ml-gutter-xs rounded-full text-on-surface-variant hover:bg-surface-container transition-colors duration-state-change ease-state-change shrink-0"
          >
            <span className="material-symbols-outlined text-[22px]" aria-hidden="true">
              arrow_back
            </span>
          </button>
          <h1 className="font-headline text-headline-lg text-on-surface tracking-tight">
            Settings
          </h1>
        </div>

        <span className="inline-flex items-center px-gutter-sm py-0.5 rounded-full bg-primary-tint text-primary shrink-0">
          <span className="font-mono text-label-sm">v2.4.0 • API 37</span>
        </span>
      </header>

      {/* Main Settings Content */}
      <main className="flex-1 p-page-margin flex flex-col gap-gutter-lg pb-gutter-xl">
        {/* App Identity & Service Status Card */}
        <article className="bg-surface-container-lowest border border-outline-variant rounded-lg p-gutter-lg flex items-center justify-between gap-gutter-md">
          <div className="flex items-center gap-gutter-md min-w-0">
            <div className="w-11 h-11 rounded-md bg-primary text-on-primary flex items-center justify-center shrink-0">
              <span className="material-symbols-outlined text-[24px]" aria-hidden="true">
                monitoring
              </span>
            </div>
            <div className="flex flex-col min-w-0">
              <span className="font-body text-title-md text-on-surface truncate">
                SYSMAIN Telemetry
              </span>
              <span className="font-mono text-mono-sm text-on-surface-variant truncate">
                {telemetry.source === 'native-bridge'
                  ? 'APK Native Bridge • Live'
                  : 'Web API Telemetry • Live'}
              </span>
            </div>
          </div>
          <span className="px-gutter-sm py-0.5 rounded-full bg-success-container text-on-success-container shrink-0">
            <span className="font-body text-label-sm">Healthy</span>
          </span>
        </article>

        {/* Section 1: Theme */}
        <section aria-label="Theme" className="flex flex-col gap-gutter-sm">
          <h2 className="font-body text-label-lg text-primary px-gutter-xs">Theme</h2>
          <div className="bg-surface-container-lowest border border-outline-variant rounded-lg p-gutter-lg flex items-center justify-between gap-gutter-md">
            <div className="flex flex-col gap-0.5 min-w-0">
              <label htmlFor="theme-select" className="font-body text-title-md text-on-surface">
                Appearance
              </label>
              <span className="font-body text-body-sm text-on-surface-variant">
                Follow system or lock mode
              </span>
            </div>
            <select
              id="theme-select"
              aria-label="Theme appearance"
              value={themePreference}
              onChange={(e) => setThemePreference(e.target.value as ThemePreference)}
              className="pl-gutter-md pr-8 py-1.5 rounded-md bg-surface-container-low border border-outline-variant font-body text-body-md text-on-surface focus:outline-none focus:ring-2 focus:ring-primary focus:border-primary shrink-0"
            >
              <option value="auto">Auto</option>
              <option value="dark">Dark</option>
              <option value="light">Light</option>
            </select>
          </div>
        </section>

        {/* Section 2: Units & Display */}
        <section aria-label="Units and display" className="flex flex-col gap-gutter-sm">
          <h2 className="font-body text-label-lg text-primary px-gutter-xs">
            Units &amp; Display
          </h2>
          <div className="bg-surface-container-lowest border border-outline-variant rounded-lg divide-y divide-outline-variant">
            {/* Temperature Unit */}
            <div className="p-gutter-lg flex items-center justify-between gap-gutter-sm">
              <div className="flex flex-col gap-0.5 min-w-0">
                <span className="font-body text-title-md text-on-surface">
                  Temperature Unit
                </span>
                <span className="font-body text-body-sm text-on-surface-variant">
                  SoC &amp; battery thermal readouts
                </span>
              </div>
              <div className="flex items-center gap-gutter-xs shrink-0" role="group" aria-label="Temperature unit">
                <button
                  type="button"
                  aria-pressed={tempUnit === 'C'}
                  onClick={() => setTempUnit('C')}
                  className={`px-gutter-md py-1 rounded-full transition-colors duration-state-change ${
                    tempUnit === 'C'
                      ? 'bg-primary text-on-primary'
                      : 'bg-surface-container-low border border-outline-variant text-on-surface-variant hover:bg-surface-container'
                  }`}
                >
                  <span className="font-mono text-label-sm">°C</span>
                </button>
                <button
                  type="button"
                  aria-pressed={tempUnit === 'F'}
                  onClick={() => setTempUnit('F')}
                  className={`px-gutter-md py-1 rounded-full transition-colors duration-state-change ${
                    tempUnit === 'F'
                      ? 'bg-primary text-on-primary'
                      : 'bg-surface-container-low border border-outline-variant text-on-surface-variant hover:bg-surface-container'
                  }`}
                >
                  <span className="font-mono text-label-sm">°F</span>
                </button>
              </div>
            </div>

            {/* Network Speed Unit */}
            <div className="p-gutter-lg flex items-center justify-between gap-gutter-sm">
              <div className="flex flex-col gap-0.5 min-w-0">
                <span className="font-body text-title-md text-on-surface">
                  Throughput Unit
                </span>
                <span className="font-body text-body-sm text-on-surface-variant">
                  Bytes vs. bits per second
                </span>
              </div>
              <div className="flex items-center gap-gutter-xs shrink-0" role="group" aria-label="Throughput unit">
                <button
                  type="button"
                  aria-pressed={netUnit === 'KB/s'}
                  onClick={() => setNetUnit('KB/s')}
                  className={`px-gutter-sm py-1 rounded-full transition-colors duration-state-change ${
                    netUnit === 'KB/s'
                      ? 'bg-primary text-on-primary'
                      : 'bg-surface-container-low border border-outline-variant text-on-surface-variant hover:bg-surface-container'
                  }`}
                >
                  <span className="font-mono text-label-sm">KB/s</span>
                </button>
                <button
                  type="button"
                  aria-pressed={netUnit === 'Mbps'}
                  onClick={() => setNetUnit('Mbps')}
                  className={`px-gutter-sm py-1 rounded-full transition-colors duration-state-change ${
                    netUnit === 'Mbps'
                      ? 'bg-primary text-on-primary'
                      : 'bg-surface-container-low border border-outline-variant text-on-surface-variant hover:bg-surface-container'
                  }`}
                >
                  <span className="font-mono text-label-sm">Mbps</span>
                </button>
              </div>
            </div>

            {/* Keep Screen On */}
            <div className="p-gutter-lg flex items-center justify-between gap-gutter-md">
              <div className="flex flex-col gap-0.5 min-w-0">
                <span className="font-body text-title-md text-on-surface">
                  Keep Screen On
                </span>
                <span className="font-body text-body-sm text-on-surface-variant">
                  Prevent sleep while monitoring
                </span>
              </div>
              <button
                type="button"
                role="switch"
                aria-checked={keepScreenOn}
                aria-label="Toggle Keep Screen On"
                onClick={() => setKeepScreenOn(!keepScreenOn)}
                className={`relative inline-flex h-7 w-12 shrink-0 cursor-pointer items-center rounded-full transition-colors duration-state-change p-0.5 ${
                  keepScreenOn
                    ? 'bg-primary'
                    : 'bg-surface-container-highest border border-outline'
                }`}
              >
                <span
                  className={`pointer-events-none inline-block h-6 w-6 rounded-full transition-transform duration-state-change ${
                    keepScreenOn
                      ? 'translate-x-5 bg-on-primary'
                      : 'translate-x-0 bg-outline'
                  }`}
                />
              </button>
            </div>
          </div>
        </section>

        {/* Section 3: Floating Window */}
        <section aria-label="Floating window configuration" className="flex flex-col gap-gutter-sm">
          <h2 className="font-body text-label-lg text-primary px-gutter-xs">
            Floating Window
          </h2>
          <div className="bg-surface-container-lowest border border-outline-variant rounded-lg divide-y divide-outline-variant">
            {/* Displayed Metrics */}
            <details className="group">
              <summary className="p-gutter-lg flex items-center justify-between gap-gutter-sm cursor-pointer list-none select-none">
                <div className="flex flex-col gap-0.5 min-w-0">
                  <span className="font-body text-title-md text-on-surface">
                    Displayed Metrics
                  </span>
                  <span className="font-body text-body-sm text-on-surface-variant">
                    Data shown in overlay box
                  </span>
                </div>
                <div className="flex items-center gap-gutter-xs shrink-0">
                  <span className="px-gutter-sm py-0.5 rounded-full bg-primary-tint text-primary">
                    <span className="font-mono text-label-sm tabular-nums">
                      {activeMetricCount} active
                    </span>
                  </span>
                  <span
                    className="material-symbols-outlined accordion-chevron text-[20px] text-on-surface-variant transition-transform duration-state-change"
                    aria-hidden="true"
                  >
                    expand_more
                  </span>
                </div>
              </summary>
              <div className="px-gutter-lg pb-gutter-lg pt-0 flex flex-col gap-gutter-xs">
                <label className="flex items-center justify-between gap-gutter-md px-gutter-md py-gutter-sm rounded-md bg-surface-container-low border border-outline-variant cursor-pointer">
                  <span className="font-body text-body-md text-on-surface">CPU Usage</span>
                  <input
                    type="checkbox"
                    checked={floatingPrefs.showCpu}
                    onChange={(e) => updateFloatingPrefs({ showCpu: e.target.checked })}
                    className="h-4 w-4 rounded-sm border-outline text-primary focus:ring-primary"
                  />
                </label>
                <label className="flex items-center justify-between gap-gutter-md px-gutter-md py-gutter-sm rounded-md bg-surface-container-low border border-outline-variant cursor-pointer">
                  <span className="font-body text-body-md text-on-surface">RAM Usage</span>
                  <input
                    type="checkbox"
                    checked={floatingPrefs.showRam}
                    onChange={(e) => updateFloatingPrefs({ showRam: e.target.checked })}
                    className="h-4 w-4 rounded-sm border-outline text-primary focus:ring-primary"
                  />
                </label>
                <label className="flex items-center justify-between gap-gutter-md px-gutter-md py-gutter-sm rounded-md bg-surface-container-low border border-outline-variant cursor-pointer">
                  <span className="font-body text-body-md text-on-surface">Network Speed</span>
                  <input
                    type="checkbox"
                    checked={floatingPrefs.showNet}
                    onChange={(e) => updateFloatingPrefs({ showNet: e.target.checked })}
                    className="h-4 w-4 rounded-sm border-outline text-primary focus:ring-primary"
                  />
                </label>
                <label className="flex items-center justify-between gap-gutter-md px-gutter-md py-gutter-sm rounded-md bg-surface-container-low border border-outline-variant cursor-pointer">
                  <span className="font-body text-body-md text-on-surface">
                    Battery Charge / Drain
                  </span>
                  <input
                    type="checkbox"
                    checked={floatingPrefs.showBattery}
                    onChange={(e) => updateFloatingPrefs({ showBattery: e.target.checked })}
                    className="h-4 w-4 rounded-sm border-outline text-primary focus:ring-primary"
                  />
                </label>
              </div>
            </details>

            {/* Window Opacity Slider */}
            <div className="p-gutter-lg flex flex-col gap-gutter-sm">
              <div className="flex items-center justify-between gap-gutter-sm">
                <div className="flex flex-col gap-0.5 min-w-0">
                  <label htmlFor="opacity-slider" className="font-body text-title-md text-on-surface">
                    Window Opacity
                  </label>
                  <span className="font-body text-body-sm text-on-surface-variant">
                    Overlay background transparency
                  </span>
                </div>
                <span className="px-gutter-sm py-0.5 rounded-full bg-primary-tint text-primary shrink-0">
                  <span className="font-mono text-mono-md tabular-nums">
                    {floatingPrefs.opacity}%
                  </span>
                </span>
              </div>
              <div className="flex items-center gap-gutter-sm">
                <span className="font-mono text-mono-sm text-on-surface-variant tabular-nums shrink-0">
                  20%
                </span>
                <input
                  id="opacity-slider"
                  type="range"
                  min={20}
                  max={100}
                  step={5}
                  value={floatingPrefs.opacity}
                  onChange={(e) => updateFloatingPrefs({ opacity: Number(e.target.value) })}
                  aria-label="Window opacity percentage"
                  className="w-full h-1.5 rounded-full bg-surface-container-highest accent-primary cursor-pointer"
                />
                <span className="font-mono text-mono-sm text-on-surface-variant tabular-nums shrink-0">
                  100%
                </span>
              </div>
            </div>

            {/* Compact Pill Mode */}
            <div className="p-gutter-lg flex items-center justify-between gap-gutter-md">
              <div className="flex flex-col gap-0.5 min-w-0">
                <span className="font-body text-title-md text-on-surface">
                  Compact Pill Mode
                </span>
                <span className="font-body text-body-sm text-on-surface-variant">
                  Single-line floating telemetry bar
                </span>
              </div>
              <button
                type="button"
                role="switch"
                aria-checked={floatingPrefs.compactPill}
                aria-label="Toggle Compact Pill Mode"
                onClick={() => updateFloatingPrefs({ compactPill: !floatingPrefs.compactPill })}
                className={`relative inline-flex h-7 w-12 shrink-0 cursor-pointer items-center rounded-full transition-colors duration-state-change p-0.5 ${
                  floatingPrefs.compactPill
                    ? 'bg-primary'
                    : 'bg-surface-container-highest border border-outline'
                }`}
              >
                <span
                  className={`pointer-events-none inline-block h-6 w-6 rounded-full transition-transform duration-state-change ${
                    floatingPrefs.compactPill
                      ? 'translate-x-5 bg-on-primary'
                      : 'translate-x-0 bg-outline'
                  }`}
                />
              </button>
            </div>

            {/* Snap to Edges */}
            <div className="p-gutter-lg flex items-center justify-between gap-gutter-md">
              <div className="flex flex-col gap-0.5 min-w-0">
                <span className="font-body text-title-md text-on-surface">
                  Snap to Screen Edges
                </span>
                <span className="font-body text-body-sm text-on-surface-variant">
                  Auto-dock when released after drag
                </span>
              </div>
              <button
                type="button"
                role="switch"
                aria-checked={floatingPrefs.snapToEdges}
                aria-label="Toggle Snap to Screen Edges"
                onClick={() => updateFloatingPrefs({ snapToEdges: !floatingPrefs.snapToEdges })}
                className={`relative inline-flex h-7 w-12 shrink-0 cursor-pointer items-center rounded-full transition-colors duration-state-change p-0.5 ${
                  floatingPrefs.snapToEdges
                    ? 'bg-primary'
                    : 'bg-surface-container-highest border border-outline'
                }`}
              >
                <span
                  className={`pointer-events-none inline-block h-6 w-6 rounded-full transition-transform duration-state-change ${
                    floatingPrefs.snapToEdges
                      ? 'translate-x-5 bg-on-primary'
                      : 'translate-x-0 bg-outline'
                  }`}
                />
              </button>
            </div>
          </div>
        </section>

        {/* Section 4: Permissions (Opens Permissions Menu) */}
        <section aria-label="System permissions" className="flex flex-col gap-gutter-sm">
          <h2 className="font-body text-label-lg text-primary px-gutter-xs">Permissions</h2>
          <button
            type="button"
            onClick={() => navigateTo('permissions')}
            className="w-full text-left bg-surface-container-lowest border border-outline-variant rounded-lg p-gutter-lg flex items-center justify-between gap-gutter-md hover:bg-surface-container-low transition-colors duration-state-change"
          >
            <div className="flex items-center gap-gutter-md min-w-0">
              <div className="w-10 h-10 rounded-md bg-primary-tint text-primary flex items-center justify-center shrink-0">
                <span className="material-symbols-outlined text-[20px]" aria-hidden="true">
                  admin_panel_settings
                </span>
              </div>
              <div className="flex flex-col gap-0.5 min-w-0">
                <span className="font-body text-title-md text-on-surface">
                  App Permissions
                </span>
                <span className="font-body text-body-sm text-on-surface-variant">
                  Overlay, Usage, Shizuku &amp; Root
                </span>
              </div>
            </div>
            <div className="flex items-center gap-gutter-xs shrink-0">
              <span className="px-gutter-sm py-0.5 rounded-full bg-success-container text-on-success-container">
                <span className="font-mono text-label-sm tabular-nums">
                  {grantedCount} / {permissions.length}
                </span>
              </span>
              <span className="material-symbols-outlined text-on-surface-variant text-[20px]" aria-hidden="true">
                chevron_right
              </span>
            </div>
          </button>
        </section>

        {/* Section 5: App Operation Mode */}
        <section aria-label="App operation mode" className="flex flex-col gap-gutter-sm">
          <h2 className="font-body text-label-lg text-primary px-gutter-xs">
            App Operation Mode
          </h2>
          <div className="bg-surface-container-lowest border border-outline-variant rounded-lg p-gutter-lg flex items-center justify-between gap-gutter-md">
            <div className="flex flex-col gap-0.5 min-w-0">
              <label htmlFor="operation-mode-select" className="font-body text-title-md text-on-surface">
                Operation Mode
              </label>
              <span className="font-body text-body-sm text-on-surface-variant">
                Telemetry &amp; process control backend
              </span>
            </div>
            <select
              id="operation-mode-select"
              aria-label="App operation mode"
              value={operationMode}
              onChange={(e) => setOperationMode(e.target.value as OperationMode)}
              className="pl-gutter-md pr-8 py-1.5 rounded-md bg-surface-container-low border border-outline-variant font-body text-body-sm text-on-surface focus:outline-none focus:ring-2 focus:ring-primary focus:border-primary shrink-0"
            >
              <option value="native">Native</option>
              <option value="shizuku-full">Shizuku full</option>
            </select>
          </div>
        </section>

        {/* Destructive / Reset Action Isolated at Bottom */}
        <div className="pt-gutter-sm flex flex-col gap-gutter-sm">
          <button
            type="button"
            onClick={handleReset}
            className="w-full inline-flex items-center justify-center gap-gutter-sm px-gutter-lg py-gutter-md rounded-full bg-error-container text-on-error-container hover:bg-error hover:text-on-error transition-colors duration-state-change ease-state-change"
          >
            <span className="material-symbols-outlined text-[20px]" aria-hidden="true">
              restart_alt
            </span>
            <span className="font-body text-label-lg">
              {resetDone ? 'Preferences Reset' : 'Reset Preferences & Clear Logs'}
            </span>
          </button>
        </div>
      </main>
    </div>
  );
};
