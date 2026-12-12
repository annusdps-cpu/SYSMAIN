import React from 'react';
import { useTelemetry } from '../context/TelemetryContext';

export const PermissionsScreen: React.FC = () => {
  const { permissions, togglePermission, grantedCount, goBack } = useTelemetry();

  const systemPerms = permissions.filter((p) => p.group === 'system');
  const elevatedPerms = permissions.filter((p) => p.group === 'elevated');

  return (
    <div className="min-h-screen w-full max-w-[390px] mx-auto bg-surface md:border-x md:border-outline-variant md:shadow-sm flex flex-col">
      {/* Contextual Permissions Header */}
      <header className="sticky top-0 z-30 bg-surface border-b border-outline-variant px-gutter-lg py-gutter-md flex items-center justify-between gap-gutter-sm">
        <div className="flex items-center gap-gutter-sm min-w-0">
          <button
            type="button"
            onClick={goBack}
            aria-label="Back"
            className="inline-flex items-center justify-center w-10 h-10 -ml-gutter-xs rounded-full text-on-surface-variant hover:bg-surface-container transition-colors duration-state-change ease-state-change shrink-0"
          >
            <span className="material-symbols-outlined text-[22px]" aria-hidden="true">
              arrow_back
            </span>
          </button>
          <h1 className="font-headline text-headline-lg text-on-surface tracking-tight">
            Permissions
          </h1>
        </div>

        <span className="inline-flex items-center px-gutter-sm py-0.5 rounded-full bg-primary-tint text-primary shrink-0">
          <span className="font-mono text-label-sm tabular-nums">
            {grantedCount} / {permissions.length}
          </span>
        </span>
      </header>

      {/* Main Permissions List */}
      <main className="flex-1 p-page-margin flex flex-col gap-gutter-lg pb-gutter-xl">
        {/* Standard & System Permissions */}
        <section aria-label="Standard and system permissions" className="flex flex-col gap-gutter-sm">
          <h2 className="font-body text-label-lg text-primary px-gutter-xs">
            System Permissions
          </h2>
          <div className="bg-surface-container-lowest border border-outline-variant rounded-lg divide-y divide-outline-variant">
            {systemPerms.map((perm) => (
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
        </section>

        {/* Elevated / Privileged Backends */}
        <section aria-label="Privileged access" className="flex flex-col gap-gutter-sm">
          <h2 className="font-body text-label-lg text-primary px-gutter-xs">
            Elevated Access (Optional)
          </h2>
          <div className="bg-surface-container-lowest border border-outline-variant rounded-lg divide-y divide-outline-variant">
            {elevatedPerms.map((perm) => (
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
        </section>
      </main>
    </div>
  );
};
