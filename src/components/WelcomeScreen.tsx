import React from 'react';
import { useTelemetry } from '../context/TelemetryContext';

export const WelcomeScreen: React.FC = () => {
  const {
    permissions,
    togglePermission,
    grantedCount,
    completeOnboarding,
    isDark,
    setThemePreference,
  } = useTelemetry();

  return (
    <div className="min-h-screen w-full max-w-[390px] mx-auto bg-surface md:border-x md:border-outline-variant md:shadow-sm flex flex-col justify-between p-page-margin">
      {/* Top App Intro */}
      <header className="pt-gutter-lg flex flex-col gap-gutter-md">
        <div className="flex items-center justify-between gap-gutter-sm">
          <div className="flex items-center gap-gutter-sm">
            <div className="w-11 h-11 rounded-md bg-primary text-on-primary flex items-center justify-center shrink-0">
              <span className="material-symbols-outlined text-[24px]" aria-hidden="true">
                monitoring
              </span>
            </div>
            <div className="flex flex-col">
              <div className="flex items-center gap-gutter-sm">
                <h1 className="font-headline text-headline-lg text-on-surface tracking-tight">
                  SYSMAIN
                </h1>
                <span className="inline-flex items-center px-gutter-sm py-0.5 rounded-full bg-primary-tint text-primary">
                  <span className="font-mono text-label-sm">API 37</span>
                </span>
              </div>
              <span className="font-mono text-mono-sm text-on-surface-variant">
                Android System Telemetry
              </span>
            </div>
          </div>

          <button
            type="button"
            onClick={() => setThemePreference(isDark ? 'light' : 'dark')}
            aria-label={isDark ? 'Switch to Light Mode' : 'Switch to Dark Mode'}
            title={isDark ? 'Light Mode' : 'Dark Mode'}
            className="inline-flex items-center justify-center w-10 h-10 rounded-full text-on-surface-variant hover:bg-surface-container hover:text-on-surface transition-colors duration-state-change shrink-0"
          >
            <span className="material-symbols-outlined text-[20px]" aria-hidden="true">
              {isDark ? 'light_mode' : 'dark_mode'}
            </span>
          </button>
        </div>

        <div className="flex flex-col gap-gutter-xs pt-gutter-xs">
          <h2 className="font-headline text-display-lg-mobile text-on-surface text-balance">
            Full visibility into your device hardware.
          </h2>
          <p className="font-body text-body-md text-on-surface-variant text-pretty">
            Monitor live CPU clusters, active processes, storage partitions, battery draw, and network throughput—processed locally on your phone.
          </p>
        </div>
      </header>

      {/* Permissions Setup Section */}
      <main className="flex-1 flex flex-col justify-center py-gutter-lg gap-gutter-md">
        <div className="flex items-baseline justify-between gap-gutter-sm px-gutter-xs">
          <h3 className="font-body text-label-lg text-primary">App Permissions</h3>
          <span className="font-mono text-mono-sm text-on-surface-variant tabular-nums">
            {grantedCount} of {permissions.length} granted
          </span>
        </div>

        <div className="bg-surface-container-lowest border border-outline-variant rounded-lg divide-y divide-outline-variant">
          {permissions.map((perm) => (
            <div
              key={perm.id}
              className="p-gutter-md flex items-center justify-between gap-gutter-sm"
            >
              <div className="flex items-start gap-gutter-sm min-w-0">
                <div
                  className={`w-9 h-9 rounded-md ${perm.iconBgClass} ${perm.iconTextClass} flex items-center justify-center shrink-0`}
                >
                  <span className="material-symbols-outlined text-[20px]" aria-hidden="true">
                    {perm.icon}
                  </span>
                </div>
                <div className="flex flex-col gap-0.5 min-w-0">
                  <span className="font-body text-title-md text-on-surface">
                    {perm.title}
                  </span>
                  <span className="font-body text-body-sm text-on-surface-variant text-pretty">
                    {perm.description}
                  </span>
                </div>
              </div>
              <button
                type="button"
                aria-pressed={perm.granted}
                onClick={() => togglePermission(perm.id)}
                className={`shrink-0 px-gutter-md py-1.5 rounded-full transition-colors duration-state-change ${
                  perm.granted
                    ? 'bg-success-container text-on-success-container'
                    : 'bg-primary-tint text-primary hover:bg-primary hover:text-on-primary'
                }`}
              >
                <span className="font-body text-label-sm">
                  {perm.granted ? 'Granted' : 'Allow'}
                </span>
              </button>
            </div>
          ))}
        </div>

        {/* Privacy Note */}
        <div className="bg-surface-container-low border border-outline-variant rounded-md px-gutter-md py-gutter-sm flex items-center gap-gutter-sm">
          <span
            className="material-symbols-outlined text-on-surface-variant text-[18px] shrink-0"
            aria-hidden="true"
          >
            shield_lock
          </span>
          <span className="font-body text-body-sm text-on-surface-variant">
            Zero cloud telemetry. All diagnostics stay on-device.
          </span>
        </div>
      </main>

      {/* Bottom Let's Go CTA */}
      <footer className="pb-gutter-md pt-gutter-sm flex flex-col gap-gutter-sm">
        <button
          id="lets-go-btn"
          type="button"
          onClick={completeOnboarding}
          className="w-full inline-flex items-center justify-center gap-gutter-sm px-gutter-lg py-gutter-md rounded-full bg-primary text-on-primary hover:bg-primary-container transition-colors duration-state-change ease-state-change"
        >
          <span className="font-body text-label-lg">Let&apos;s Go</span>
          <span className="material-symbols-outlined text-[20px]" aria-hidden="true">
            arrow_forward
          </span>
        </button>
      </footer>
    </div>
  );
};
