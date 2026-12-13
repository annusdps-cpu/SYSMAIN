import React, { useEffect, useState } from 'react';
import { useTelemetry } from '../context/TelemetryContext';
import type { StorageAppItem } from '../types/sysmain';

export const StorageTab: React.FC = () => {
  const {
    telemetry,
    cacheCleared,
    clearAppCache,
    largeFiles,
    toggleLargeFileCheck,
    deleteCheckedLargeFiles,
    storageApps,
    permissions,
    togglePermission,
  } = useTelemetry();

  const isApk = telemetry.source === 'native-bridge';
  const allFilesGranted = permissions.find((p) => p.id === 'all-files')?.granted ?? false;
  const usageAccessGranted = permissions.find((p) => p.id === 'usage-access')?.granted ?? false;

  const [selectedApp, setSelectedApp] = useState<StorageAppItem | null>(null);

  useEffect(() => {
    if (!selectedApp) return;
    const onKeyDown = (e: KeyboardEvent) => {
      if (e.key === 'Escape') setSelectedApp(null);
    };
    window.addEventListener('keydown', onKeyDown);
    return () => window.removeEventListener('keydown', onKeyDown);
  }, [selectedApp]);

  const isNative = telemetry.source === 'native-bridge' && telemetry.nativeStorageTotalGb !== null;
  const totalGb = telemetry.nativeStorageTotalGb ?? telemetry.webStorageQuotaGb ?? 0;
  const usedGb =
    telemetry.nativeStorageUsedGb ??
    (telemetry.webStorageUsedMb !== null ? Number((telemetry.webStorageUsedMb / 1024).toFixed(3)) : 0);
  const freeGb = totalGb > 0 ? Math.max(0, Number((totalGb - usedGb).toFixed(2))) : 0;
  const usedPct =
    telemetry.nativeStorageTotalGb && telemetry.nativeStorageUsedGb !== null
      ? Math.round((telemetry.nativeStorageUsedGb / telemetry.nativeStorageTotalGb) * 100)
      : telemetry.webStoragePct ?? 0;

  const appsGb = telemetry.nativeStorageAppsGb ?? 0;
  const systemGb = telemetry.nativeStorageSystemGb ?? 0;
  const mediaGb = telemetry.nativeStorageMediaGb ?? 0;
  const cacheGb = telemetry.nativeStorageCacheGb ?? 0;
  const checkedFilesCount = largeFiles.filter((f) => f.checked).length;

  return (
    <main className="flex-1 p-page-margin flex flex-col gap-gutter-md pb-gutter-xl">
      {/* Live Storage Overview Card */}
      <article className="bg-surface-container-lowest border border-outline-variant rounded-lg p-gutter-lg flex flex-col gap-gutter-md">
        <header className="flex items-start justify-between gap-gutter-sm">
          <div className="flex flex-col gap-0.5">
            <h2 className="font-headline text-headline-md text-on-surface">
              {isNative ? 'Internal Storage' : 'Web Storage Estimate'}
            </h2>
            <p className="font-body text-body-sm text-on-surface-variant">
              {isNative
                ? 'Live Android StatFs Partition'
                : 'Live navigator.storage.estimate()'}
            </p>
          </div>
          <span className="font-mono text-mono-md text-primary tabular-nums">
            {usedPct}% Used
          </span>
        </header>

        {/* Progress Bar */}
        <div className="flex flex-col gap-gutter-xs">
          <div className="w-full h-3 rounded-full bg-surface-container-high overflow-hidden flex">
            {isNative && totalGb > 0 ? (
              <>
                <div
                  className="h-full bg-primary transition-all duration-300"
                  style={{ width: `${(appsGb / totalGb) * 100}%` }}
                  title="Apps & Data"
                />
                <div
                  className="h-full bg-secondary transition-all duration-300"
                  style={{ width: `${(systemGb / totalGb) * 100}%` }}
                  title="System"
                />
                <div
                  className="h-full bg-tertiary transition-all duration-300"
                  style={{ width: `${(mediaGb / totalGb) * 100}%` }}
                  title="Media"
                />
                <div
                  className="h-full bg-warning transition-all duration-300"
                  style={{ width: `${(cacheGb / totalGb) * 100}%` }}
                  title="Cache"
                />
              </>
            ) : (
              <div
                className="h-full bg-primary transition-all duration-300"
                style={{ width: `${Math.max(usedPct, telemetry.webStorageUsedMb ? 2 : 0)}%` }}
              />
            )}
          </div>
          <div className="flex items-center justify-between text-on-surface-variant">
            <span className="font-mono text-mono-sm tabular-nums">
              {isNative
                ? `${usedGb.toFixed(1)} GB used`
                : telemetry.webStorageUsedMb !== null
                  ? `${telemetry.webStorageUsedMb} MB used`
                  : 'Reading...'}
            </span>
            <span className="font-mono text-mono-sm text-success tabular-nums">
              {totalGb > 0 ? `${freeGb} GB free of ${totalGb} GB` : 'Reading quota...'}
            </span>
          </div>
        </div>

        {/* Breakdown Rows */}
        {isNative ? (
          <div className="flex flex-col gap-gutter-sm pt-gutter-xs border-t border-outline-variant">
            <div className="flex items-center justify-between gap-gutter-sm">
              <div className="flex items-center gap-gutter-sm min-w-0">
                <span className="w-2.5 h-2.5 rounded-full bg-primary shrink-0" />
                <span className="font-body text-body-md text-on-surface truncate">
                  Apps &amp; User Data
                </span>
              </div>
              <span className="font-mono text-mono-sm text-on-surface tabular-nums shrink-0">
                {appsGb.toFixed(1)} GB
              </span>
            </div>
            <div className="flex items-center justify-between gap-gutter-sm">
              <div className="flex items-center gap-gutter-sm min-w-0">
                <span className="w-2.5 h-2.5 rounded-full bg-secondary shrink-0" />
                <span className="font-body text-body-md text-on-surface truncate">
                  System Partition
                </span>
              </div>
              <span className="font-mono text-mono-sm text-on-surface tabular-nums shrink-0">
                {systemGb.toFixed(1)} GB
              </span>
            </div>
            <div className="flex items-center justify-between gap-gutter-sm">
              <div className="flex items-center gap-gutter-sm min-w-0">
                <span className="w-2.5 h-2.5 rounded-full bg-tertiary shrink-0" />
                <span className="font-body text-body-md text-on-surface truncate">
                  Media &amp; Files
                </span>
              </div>
              <span className="font-mono text-mono-sm text-on-surface tabular-nums shrink-0">
                {mediaGb.toFixed(1)} GB
              </span>
            </div>
            <div className="flex items-center justify-between gap-gutter-sm">
              <div className="flex items-center gap-gutter-sm min-w-0">
                <span className="w-2.5 h-2.5 rounded-full bg-warning shrink-0" />
                <span className="font-body text-body-md text-on-surface truncate">
                  App Cache
                </span>
              </div>
              <span className="font-mono text-mono-sm text-on-surface tabular-nums shrink-0">
                {cacheGb.toFixed(1)} GB
              </span>
            </div>
          </div>
        ) : (
          <div className="bg-surface-container-low border border-outline-variant rounded-md p-gutter-sm flex flex-col gap-gutter-xs">
            <p className="font-body text-body-sm text-on-surface-variant text-pretty">
              {isApk
                ? 'Reading internal storage breakdown...'
                : <>Browsers only expose origin storage quota &amp; usage. Full <span className="font-mono">/storage/emulated/0</span> partitions and per-app disk usage require the Android APK.</>}
            </p>
          </div>
        )}
      </article>

      {/* Real Cache Cleanup Card */}
      <article className="bg-surface-container-lowest border border-outline-variant rounded-lg p-gutter-lg flex flex-col gap-gutter-md">
        <header className="flex items-center justify-between gap-gutter-sm">
          <div className="flex items-center gap-gutter-sm">
            <div className="w-9 h-9 rounded-md bg-warning-container text-on-warning-container flex items-center justify-center shrink-0">
              <span className="material-symbols-outlined text-[20px]" aria-hidden="true">
                cleaning_services
              </span>
            </div>
            <div>
              <h3 className="font-body text-title-md text-on-surface">
                {isNative ? 'Reclaimable App Cache' : 'Web Cache Storage'}
              </h3>
              <p className="font-body text-body-sm text-on-surface-variant">
                {cacheCleared
                  ? 'Cache storage cleared'
                  : isNative
                    ? `${cacheGb.toFixed(1)} GB reclaimable`
                    : `${telemetry.webStorageUsedMb ?? 0} MB origin usage`}
              </p>
            </div>
          </div>
        </header>
        <footer className="flex justify-end">
          <button
            type="button"
            onClick={clearAppCache}
            className="inline-flex items-center justify-center gap-gutter-sm px-gutter-lg py-gutter-sm rounded-full bg-primary text-on-primary hover:bg-primary-container transition-colors duration-state-change ease-state-change"
          >
            <span className="material-symbols-outlined text-[18px]" aria-hidden="true">
              delete_sweep
            </span>
            <span className="font-body text-label-lg">
              {cacheCleared ? 'Cleared — Tap to Re-scan' : 'Clear Cache Storage'}
            </span>
          </button>
        </footer>
      </article>

      {/* Native-Only Apps Accordion */}
      <details className="bg-surface-container-lowest border border-outline-variant rounded-lg overflow-hidden">
        <summary className="list-none cursor-pointer p-gutter-lg flex items-center gap-gutter-md select-none hover:bg-surface-container-low transition-colors duration-state-change">
          <span
            className="material-symbols-outlined accordion-chevron text-on-surface-variant text-[22px] transition-transform duration-surface-enter shrink-0"
            aria-hidden="true"
          >
            expand_more
          </span>
          <div className="flex-1 min-w-0 flex items-baseline justify-between gap-gutter-sm">
            <span className="font-headline text-headline-md text-on-surface">Apps</span>
            <span className="font-mono text-mono-sm text-on-surface-variant tabular-nums">
              {storageApps.length > 0
                ? `${storageApps.length} apps`
                : isApk && !usageAccessGranted
                  ? 'Grant Usage Access'
                  : 'APK Required'}
            </span>
          </div>
        </summary>

        <div className="px-gutter-lg pb-gutter-lg pt-gutter-sm border-t border-outline-variant bg-surface-container-low flex flex-col gap-gutter-sm">
          {isApk && !usageAccessGranted && (
            <div className="bg-surface-container-lowest border border-outline-variant rounded-md p-gutter-sm flex items-center justify-between gap-gutter-sm">
              <span className="font-body text-body-sm text-on-surface-variant">
                Allow Usage Access for real per-app data &amp; cache sizes.
              </span>
              <button
                type="button"
                onClick={() => togglePermission('usage-access')}
                className="shrink-0 px-gutter-md py-1.5 rounded-full bg-primary text-on-primary font-body text-label-sm"
              >
                Allow
              </button>
            </div>
          )}
          {storageApps.length === 0 ? (
            <p className="font-body text-body-sm text-on-surface-variant py-gutter-xs">
              {isApk
                ? 'Allow Usage Access to read per-app storage sizes.'
                : 'Per-app storage sizes require the Android APK with Usage Access permission.'}
            </p>
          ) : (
            storageApps.map((app) => (
              <div
                key={app.packageName}
                className="bg-surface-container-lowest border border-outline-variant rounded-md px-gutter-md py-gutter-sm flex items-center justify-between gap-gutter-sm"
              >
                <div className="flex items-center gap-gutter-sm min-w-0">
                  <div
                    className={`w-8 h-8 rounded-sm ${app.iconBg} ${app.iconText} flex items-center justify-center shrink-0`}
                  >
                    <span className="material-symbols-outlined text-[18px]" aria-hidden="true">
                      {app.icon}
                    </span>
                  </div>
                  <div className="flex flex-col min-w-0">
                    <span className="font-body text-title-md text-on-surface truncate">
                      {app.name}
                    </span>
                    <span className="font-mono text-mono-sm text-primary tabular-nums">
                      {app.total}
                    </span>
                  </div>
                </div>
                <button
                  type="button"
                  onClick={() => setSelectedApp(app)}
                  aria-label={`${app.name} app info`}
                  className="inline-flex items-center justify-center w-9 h-9 rounded-full text-on-surface-variant hover:bg-surface-container hover:text-on-surface transition-colors duration-state-change shrink-0"
                >
                  <span className="material-symbols-outlined text-[20px]" aria-hidden="true">
                    info
                  </span>
                </button>
              </div>
            ))
          )}
        </div>
      </details>

      {/* Native-Only Large Files Accordion */}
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
              Large Files
            </span>
            <span className="font-mono text-mono-sm text-on-surface-variant tabular-nums">
              {largeFiles.length > 0
                ? `${largeFiles.length} items`
                : isApk
                  ? allFilesGranted
                    ? '0 large files'
                    : 'Grant Access'
                  : 'APK Required'}
            </span>
          </div>
        </summary>

        <div className="px-gutter-lg pb-gutter-lg pt-gutter-sm border-t border-outline-variant bg-surface-container-low flex flex-col gap-gutter-sm">
          {largeFiles.length === 0 ? (
            isApk ? (
              allFilesGranted ? (
                <p className="font-body text-body-sm text-on-surface-variant py-gutter-xs">
                  No files over 20 MB found under <span className="font-mono">/storage/emulated/0</span>.
                </p>
              ) : (
                <div className="bg-surface-container-lowest border border-outline-variant rounded-md p-gutter-md flex items-center justify-between gap-gutter-sm">
                  <p className="font-body text-body-sm text-on-surface-variant text-pretty">
                    Allow All Files Access in Android Settings to scan <span className="font-mono">/storage/emulated/0</span> for large files.
                  </p>
                  <button
                    type="button"
                    onClick={() => togglePermission('all-files')}
                    className="shrink-0 px-gutter-md py-1.5 rounded-full bg-primary text-on-primary font-body text-label-sm"
                  >
                    Allow
                  </button>
                </div>
              )
            ) : (
              <p className="font-body text-body-sm text-on-surface-variant py-gutter-xs">
                Scanning <span className="font-mono">/storage/emulated/0</span> requires the installed Android APK.
              </p>
            )
          ) : (
            largeFiles.map((file) => (
              <label
                key={file.id}
                className="cursor-pointer bg-surface-container-lowest border border-outline-variant rounded-md px-gutter-md py-gutter-sm flex items-center gap-gutter-md hover:bg-surface-container-low transition-colors duration-state-change"
              >
                <input
                  type="checkbox"
                  checked={file.checked}
                  onChange={() => toggleLargeFileCheck(file.id)}
                  className="w-4 h-4 rounded-sm border-outline text-primary focus:ring-primary shrink-0"
                />
                <div className="flex-1 min-w-0 flex flex-col">
                  <span className="font-body text-body-md text-on-surface truncate">
                    {file.name}
                  </span>
                  <span className="font-mono text-mono-sm text-on-surface-variant truncate">
                    {file.path}
                  </span>
                </div>
                <span className="font-mono text-mono-sm text-primary tabular-nums shrink-0">
                  {file.sizeLabel}
                </span>
              </label>
            ))
          )}

          {checkedFilesCount > 0 && (
            <div className="flex justify-end pt-gutter-xs">
              <button
                type="button"
                onClick={deleteCheckedLargeFiles}
                className="inline-flex items-center gap-gutter-xs px-gutter-md py-1.5 rounded-full bg-error-container text-on-error-container hover:bg-error hover:text-on-error transition-colors duration-state-change"
              >
                <span className="material-symbols-outlined text-[16px]" aria-hidden="true">
                  delete
                </span>
                <span className="font-body text-label-sm">
                  Delete Selected ({checkedFilesCount})
                </span>
              </button>
            </div>
          )}
        </div>
      </details>

      {/* App Storage Info Modal */}
      {selectedApp && (
        <div
          className="fixed top-0 right-0 bottom-0 left-0 z-50 bg-[rgba(0,0,0,0.5)] flex items-end sm:items-center justify-center p-gutter-lg"
          onClick={() => setSelectedApp(null)}
        >
          <div
            role="dialog"
            aria-modal="true"
            aria-label={`${selectedApp.name} storage details`}
            className="w-full max-w-[358px] bg-surface-container-lowest border border-outline-variant rounded-lg p-gutter-lg flex flex-col gap-gutter-md shadow-xl"
            onClick={(e) => e.stopPropagation()}
          >
            <div className="flex items-center justify-between">
              <div className="flex items-center gap-gutter-sm min-w-0">
                <div
                  className={`w-10 h-10 rounded-md ${selectedApp.iconBg} ${selectedApp.iconText} flex items-center justify-center shrink-0`}
                >
                  <span className="material-symbols-outlined text-[20px]" aria-hidden="true">
                    {selectedApp.icon}
                  </span>
                </div>
                <div className="flex flex-col min-w-0">
                  <h3 className="font-headline text-headline-md text-on-surface truncate">
                    {selectedApp.name}
                  </h3>
                  <span className="font-mono text-mono-sm text-on-surface-variant truncate">
                    {selectedApp.packageName}
                  </span>
                </div>
              </div>
              <button
                type="button"
                onClick={() => setSelectedApp(null)}
                aria-label="Close modal"
                className="w-8 h-8 rounded-full inline-flex items-center justify-center text-on-surface-variant hover:bg-surface-container"
              >
                <span className="material-symbols-outlined text-[18px]" aria-hidden="true">
                  close
                </span>
              </button>
            </div>

            <div className="bg-surface-container-low border border-outline-variant rounded-md p-gutter-md flex flex-col gap-gutter-xs">
              <div className="flex justify-between py-1 border-b border-outline-variant">
                <span className="font-body text-body-sm text-on-surface-variant">App Size</span>
                <span className="font-mono text-mono-sm text-on-surface tabular-nums">
                  {selectedApp.appSize}
                </span>
              </div>
              <div className="flex justify-between py-1 border-b border-outline-variant">
                <span className="font-body text-body-sm text-on-surface-variant">User Data</span>
                <span className="font-mono text-mono-sm text-on-surface tabular-nums">
                  {selectedApp.userData}
                </span>
              </div>
              <div className="flex justify-between py-1 border-b border-outline-variant">
                <span className="font-body text-body-sm text-on-surface-variant">Cache</span>
                <span className="font-mono text-mono-sm text-on-surface tabular-nums">
                  {selectedApp.cache}
                </span>
              </div>
              <div className="flex justify-between py-1">
                <span className="font-body text-body-sm text-on-surface-variant">Total Used</span>
                <span className="font-mono text-mono-sm text-primary tabular-nums">
                  {selectedApp.total}
                </span>
              </div>
            </div>

            <div className="flex justify-end">
              <button
                type="button"
                onClick={() => setSelectedApp(null)}
                className="px-gutter-lg py-1.5 rounded-full bg-primary text-on-primary font-body text-label-sm"
              >
                Close
              </button>
            </div>
          </div>
        </div>
      )}
    </main>
  );
};
