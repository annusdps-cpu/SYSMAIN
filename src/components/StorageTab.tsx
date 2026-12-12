import React, { useEffect, useState } from 'react';
import { useTelemetry } from '../context/TelemetryContext';

interface StorageAppInfo {
  name: string;
  packageName: string;
  appSize: string;
  userData: string;
  cache: string;
  clearedCache: string;
  total: string;
  clearedTotal: string;
  icon: string;
  iconBg: string;
  iconText: string;
}

const STORAGE_APPS: StorageAppInfo[] = [
  {
    name: 'Genshin Impact',
    packageName: 'com.HoYoverse.GenshinImpact',
    appSize: '1.4 GB',
    userData: '22.6 GB',
    cache: '0.8 GB',
    clearedCache: '0 MB',
    total: '24.8 GB',
    clearedTotal: '24.0 GB',
    icon: 'sports_esports',
    iconBg: 'bg-primary-tint',
    iconText: 'text-primary',
  },
  {
    name: 'Spotify',
    packageName: 'com.spotify.music',
    appSize: '210 MB',
    userData: '4.6 GB',
    cache: '1.6 GB',
    clearedCache: '0 MB',
    total: '6.4 GB',
    clearedTotal: '4.8 GB',
    icon: 'music_note',
    iconBg: 'bg-success-container',
    iconText: 'text-on-success-container',
  },
  {
    name: 'WhatsApp',
    packageName: 'com.whatsapp',
    appSize: '148 MB',
    userData: '4.4 GB',
    cache: '352 MB',
    clearedCache: '0 MB',
    total: '4.9 GB',
    clearedTotal: '4.5 GB',
    icon: 'chat',
    iconBg: 'bg-secondary-container',
    iconText: 'text-on-secondary-container',
  },
];

interface FileManagerDir {
  dir: string;
  size: string;
  items: string;
  files: { name: string; meta: string; size: string }[];
}

const FILE_MANAGER_DIRS: FileManagerDir[] = [
  {
    dir: 'Android/data',
    size: '38.2 GB',
    items: '412 folders',
    files: [
      { name: 'com.HoYoverse.GenshinImpact', meta: 'Folder • 184 items', size: '22.6 GB' },
      { name: 'com.spotify.music', meta: 'Folder • 64 items', size: '6.2 GB' },
      { name: 'com.whatsapp', meta: 'Folder • 91 items', size: '4.7 GB' },
    ],
  },
  {
    dir: 'DCIM/Camera',
    size: '18.4 GB',
    items: '1,240 files',
    files: [
      { name: 'VID_20261204_4K.mp4', meta: 'Video • Dec 4', size: '3.4 GB' },
      { name: 'PXL_20261211_HDR.dng', meta: 'RAW Photo • Dec 11', size: '28.4 MB' },
      { name: 'PXL_20261210_PORTRAIT.jpg', meta: 'JPEG • Dec 10', size: '6.2 MB' },
    ],
  },
  {
    dir: 'Download',
    size: '6.8 GB',
    items: '84 files',
    files: [
      { name: 'backup_pixel_2026.tar.gz', meta: 'Archive • Nov 29', size: '2.1 GB' },
      { name: 'android_17_gsi_arm64.img', meta: 'Disk Image • Nov 22', size: '1.8 GB' },
      { name: 'sysmain_kernel_trace.perfetto', meta: 'Trace • Dec 12', size: '142 MB' },
    ],
  },
  {
    dir: 'Documents',
    size: '1.2 GB',
    items: '29 files',
    files: [
      { name: 'benchmark_report_q4.pdf', meta: 'PDF • Dec 8', size: '18.5 MB' },
      { name: 'tensor_g3_notes.md', meta: 'Markdown • Dec 3', size: '240 KB' },
    ],
  },
  {
    dir: 'Music',
    size: '3.1 GB',
    items: '198 files',
    files: [
      { name: 'FLAC_Library', meta: 'Folder • 112 tracks', size: '2.4 GB' },
      { name: 'Podcasts_Offline', meta: 'Folder • 86 files', size: '710 MB' },
    ],
  },
];

export const StorageTab: React.FC = () => {
  const {
    cacheCleared,
    clearAppCache,
    largeFiles,
    toggleLargeFileCheck,
    deleteCheckedLargeFiles,
  } = useTelemetry();

  const [selectedApp, setSelectedApp] = useState<StorageAppInfo | null>(null);
  const [fileManagerOpen, setFileManagerOpen] = useState(false);
  const [selectedDir, setSelectedDir] = useState<FileManagerDir | null>(null);

  useEffect(() => {
    if (!selectedApp && !fileManagerOpen) return;
    const onKeyDown = (e: KeyboardEvent) => {
      if (e.key === 'Escape') {
        setSelectedApp(null);
        setFileManagerOpen(false);
        setSelectedDir(null);
      }
    };
    window.addEventListener('keydown', onKeyDown);
    return () => window.removeEventListener('keydown', onKeyDown);
  }, [selectedApp, fileManagerOpen]);

  const deletedFilesGb = Number(
    (7.3 - largeFiles.reduce((acc, f) => acc + f.sizeGb, 0)).toFixed(1)
  );
  const appsGb = 86.4;
  const systemGb = 24.8;
  const mediaGb = Number((22.1 - deletedFilesGb).toFixed(1));
  const cacheGb = cacheCleared ? 0 : 8.7;
  const usedGb = Number((appsGb + systemGb + mediaGb + cacheGb).toFixed(1));
  const freeGb = Number((256 - usedGb).toFixed(1));
  const usedPct = Math.round((usedGb / 256) * 100);
  const checkedFilesCount = largeFiles.filter((f) => f.checked).length;
  const largeFilesTotalGb = largeFiles.reduce((acc, f) => acc + f.sizeGb, 0).toFixed(1);

  return (
    <main className="flex-1 p-page-margin flex flex-col gap-gutter-md pb-gutter-xl">
      {/* Internal Storage Overview Card */}
      <article className="bg-surface-container-lowest border border-outline-variant rounded-lg p-gutter-lg flex flex-col gap-gutter-md">
        <header className="flex items-start justify-between gap-gutter-sm">
          <div className="flex flex-col gap-0.5">
            <h2 className="font-headline text-headline-md text-on-surface">
              Internal Storage
            </h2>
            <p className="font-body text-body-sm text-on-surface-variant">
              UFS 3.1 • NVMe-grade Flash
            </p>
          </div>
          <span className="font-mono text-mono-md text-primary tabular-nums">
            {usedPct}% Used
          </span>
        </header>

        {/* Multi-segment Stacked Bar */}
        <div className="flex flex-col gap-gutter-xs">
          <div className="w-full h-3 rounded-full bg-surface-container-high overflow-hidden flex">
            <div
              className="h-full bg-primary transition-all duration-300"
              style={{ width: `${(appsGb / 256) * 100}%` }}
              title="Apps & Data"
            />
            <div
              className="h-full bg-secondary transition-all duration-300"
              style={{ width: `${(systemGb / 256) * 100}%` }}
              title="System"
            />
            <div
              className="h-full bg-tertiary transition-all duration-300"
              style={{ width: `${(mediaGb / 256) * 100}%` }}
              title="Media"
            />
            <div
              className="h-full bg-warning transition-all duration-300"
              style={{ width: `${(cacheGb / 256) * 100}%` }}
              title="Cache"
            />
          </div>
          <div className="flex items-center justify-between text-on-surface-variant">
            <span className="font-mono text-mono-sm tabular-nums">
              {usedGb.toFixed(1)} GB used
            </span>
            <span className="font-mono text-mono-sm text-success tabular-nums">
              {freeGb.toFixed(1)} GB free of 256 GB
            </span>
          </div>
        </div>

        {/* Category Breakdown Rows */}
        <div className="flex flex-col gap-gutter-sm pt-gutter-xs border-t border-outline-variant">
          <div className="flex items-center justify-between gap-gutter-sm">
            <div className="flex items-center gap-gutter-sm min-w-0">
              <span className="w-2.5 h-2.5 rounded-full bg-primary shrink-0" />
              <span className="font-body text-body-md text-on-surface truncate">
                Apps &amp; User Data
              </span>
            </div>
            <span className="font-mono text-mono-sm text-on-surface tabular-nums shrink-0">
              86.4 GB
            </span>
          </div>

          <div className="flex items-center justify-between gap-gutter-sm">
            <div className="flex items-center gap-gutter-sm min-w-0">
              <span className="w-2.5 h-2.5 rounded-full bg-secondary shrink-0" />
              <span className="font-body text-body-md text-on-surface truncate">
                System &amp; OS (Android 17)
              </span>
            </div>
            <span className="font-mono text-mono-sm text-on-surface tabular-nums shrink-0">
              24.8 GB
            </span>
          </div>

          <div className="flex items-center justify-between gap-gutter-sm">
            <div className="flex items-center gap-gutter-sm min-w-0">
              <span className="w-2.5 h-2.5 rounded-full bg-tertiary shrink-0" />
              <span className="font-body text-body-md text-on-surface truncate">
                Photos, Video &amp; Audio
              </span>
            </div>
            <span className="font-mono text-mono-sm text-on-surface tabular-nums shrink-0">
              {(22.1 - deletedFilesGb).toFixed(1)} GB
            </span>
          </div>

          <div className="flex items-center justify-between gap-gutter-sm">
            <div className="flex items-center gap-gutter-sm min-w-0">
              <span className="w-2.5 h-2.5 rounded-full bg-warning shrink-0" />
              <span className="font-body text-body-md text-on-surface truncate">
                App Cache &amp; Temp Files
              </span>
            </div>
            <span className="font-mono text-mono-sm text-on-surface tabular-nums shrink-0">
              {cacheCleared ? '0.0 GB' : '8.7 GB'}
            </span>
          </div>
        </div>
      </article>

      {/* Cleanup & Cache Action Card */}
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
                Reclaimable Cache
              </h3>
              <p className="font-body text-body-sm text-on-surface-variant">
                {cacheCleared
                  ? 'Cache cleared • 8.7 GB reclaimed'
                  : '8.7 GB across 42 cached apps'}
              </p>
            </div>
          </div>
        </header>
        <footer className="flex justify-end">
          <button
            type="button"
            disabled={cacheCleared}
            onClick={clearAppCache}
            className={`inline-flex items-center justify-center gap-gutter-sm px-gutter-lg py-gutter-sm rounded-full transition-colors duration-state-change ease-state-change ${
              cacheCleared
                ? 'bg-surface-container text-on-surface-variant cursor-default'
                : 'bg-primary text-on-primary hover:bg-primary-container'
            }`}
          >
            <span className="material-symbols-outlined text-[18px]" aria-hidden="true">
              delete_sweep
            </span>
            <span className="font-body text-label-lg">
              {cacheCleared ? 'Cache Cleared' : 'Clear App Cache'}
            </span>
          </button>
        </footer>
      </article>

      {/* Compact Read / Write Speed & Storage Type Strip */}
      <section aria-label="Storage I/O and type" className="grid grid-cols-3 gap-gutter-xs">
        <div className="bg-surface-container-lowest border border-outline-variant rounded-md p-gutter-sm flex flex-col gap-0.5">
          <span className="font-body text-body-sm text-on-surface-variant">Seq Read</span>
          <span className="font-mono text-mono-sm text-primary tabular-nums">
            2,140 MB/s
          </span>
        </div>
        <div className="bg-surface-container-lowest border border-outline-variant rounded-md p-gutter-sm flex flex-col gap-0.5">
          <span className="font-body text-body-sm text-on-surface-variant">Seq Write</span>
          <span className="font-mono text-mono-sm text-secondary tabular-nums">
            1,480 MB/s
          </span>
        </div>
        <div className="bg-surface-container-lowest border border-outline-variant rounded-md p-gutter-sm flex flex-col gap-0.5">
          <span className="font-body text-body-sm text-on-surface-variant">Type</span>
          <span className="font-mono text-mono-sm text-on-surface">UFS 3.1</span>
        </div>
      </section>

      {/* Dropable Apps Section (Sorted Largest to Lowest) */}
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
              86.4 GB • Largest first
            </span>
          </div>
        </summary>

        <div className="px-gutter-lg pb-gutter-lg pt-gutter-sm border-t border-outline-variant bg-surface-container-low flex flex-col gap-gutter-sm">
          {STORAGE_APPS.map((app) => (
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
                    {cacheCleared ? app.clearedTotal : app.total}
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
          ))}
        </div>
      </details>

      {/* Dropable Large Files Section (with Checkboxes) */}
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
              {largeFilesTotalGb} GB • {largeFiles.length} items
            </span>
          </div>
        </summary>

        <div className="px-gutter-lg pb-gutter-lg pt-gutter-sm border-t border-outline-variant bg-surface-container-low flex flex-col gap-gutter-sm">
          {largeFiles.length === 0 ? (
            <p className="font-body text-body-sm text-on-surface-variant text-center py-gutter-sm">
              All selected large files removed.
            </p>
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

      {/* Bottom-most Show File Manager Button */}
      <div className="pt-gutter-xs flex justify-center">
        <button
          type="button"
          onClick={() => setFileManagerOpen(true)}
          className="w-full inline-flex items-center justify-center gap-gutter-sm px-gutter-lg py-gutter-md rounded-full bg-primary-tint text-primary hover:bg-primary hover:text-on-primary transition-colors duration-state-change ease-state-change"
        >
          <span className="material-symbols-outlined text-[20px]" aria-hidden="true">
            folder_open
          </span>
          <span className="font-body text-label-lg">Show File Manager</span>
        </button>
      </div>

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
                  {cacheCleared ? selectedApp.clearedCache : selectedApp.cache}
                </span>
              </div>
              <div className="flex justify-between py-1">
                <span className="font-body text-body-sm text-on-surface-variant">Total Used</span>
                <span className="font-mono text-mono-sm text-primary tabular-nums">
                  {cacheCleared ? selectedApp.clearedTotal : selectedApp.total}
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

      {/* File Manager Modal */}
      {fileManagerOpen && (
        <div
          className="fixed top-0 right-0 bottom-0 left-0 z-50 bg-[rgba(0,0,0,0.5)] flex items-end sm:items-center justify-center p-gutter-lg"
          onClick={() => {
            setFileManagerOpen(false);
            setSelectedDir(null);
          }}
        >
          <div
            role="dialog"
            aria-modal="true"
            aria-label="On-device File Manager"
            className="w-full max-w-[358px] bg-surface-container-lowest border border-outline-variant rounded-lg p-gutter-lg flex flex-col gap-gutter-md shadow-xl"
            onClick={(e) => e.stopPropagation()}
          >
            <div className="flex items-center justify-between gap-gutter-sm">
              <div className="flex items-center gap-gutter-sm min-w-0">
                {selectedDir ? (
                  <button
                    type="button"
                    onClick={() => setSelectedDir(null)}
                    aria-label="Back to root storage"
                    className="w-8 h-8 -ml-1 rounded-full inline-flex items-center justify-center text-on-surface-variant hover:bg-surface-container shrink-0"
                  >
                    <span className="material-symbols-outlined text-[18px]" aria-hidden="true">
                      arrow_back
                    </span>
                  </button>
                ) : (
                  <span className="material-symbols-outlined text-primary text-[22px] shrink-0" aria-hidden="true">
                    folder_open
                  </span>
                )}
                <h3 className="font-headline text-headline-md text-on-surface truncate">
                  {selectedDir ? `/${selectedDir.dir}` : '/storage/emulated/0'}
                </h3>
              </div>
              <button
                type="button"
                onClick={() => {
                  setFileManagerOpen(false);
                  setSelectedDir(null);
                }}
                aria-label="Close file manager"
                className="w-8 h-8 rounded-full inline-flex items-center justify-center text-on-surface-variant hover:bg-surface-container shrink-0"
              >
                <span className="material-symbols-outlined text-[18px]" aria-hidden="true">
                  close
                </span>
              </button>
            </div>

            {selectedDir ? (
              <div className="bg-surface-container-low border border-outline-variant rounded-md divide-y divide-outline-variant">
                {selectedDir.files.map((item) => (
                  <div
                    key={item.name}
                    className="px-gutter-md py-gutter-sm flex items-center justify-between gap-gutter-sm"
                  >
                    <div className="flex items-center gap-gutter-sm min-w-0">
                      <span className="material-symbols-outlined text-on-surface-variant text-[18px] shrink-0" aria-hidden="true">
                        description
                      </span>
                      <div className="flex flex-col min-w-0">
                        <span className="font-mono text-mono-sm text-on-surface truncate">
                          {item.name}
                        </span>
                        <span className="font-body text-body-sm text-on-surface-variant">
                          {item.meta}
                        </span>
                      </div>
                    </div>
                    <span className="font-mono text-mono-sm text-primary tabular-nums shrink-0">
                      {item.size}
                    </span>
                  </div>
                ))}
              </div>
            ) : (
              <div className="bg-surface-container-low border border-outline-variant rounded-md divide-y divide-outline-variant">
                {FILE_MANAGER_DIRS.map((entry) => (
                  <button
                    key={entry.dir}
                    type="button"
                    onClick={() => setSelectedDir(entry)}
                    className="w-full text-left px-gutter-md py-gutter-sm flex items-center justify-between gap-gutter-sm hover:bg-surface-container transition-colors duration-state-change"
                  >
                    <div className="flex items-center gap-gutter-sm min-w-0">
                      <span className="material-symbols-outlined text-primary text-[18px] shrink-0" aria-hidden="true">
                        folder
                      </span>
                      <div className="flex flex-col min-w-0">
                        <span className="font-mono text-mono-sm text-on-surface truncate">
                          {entry.dir}
                        </span>
                        <span className="font-body text-body-sm text-on-surface-variant">
                          {entry.items}
                        </span>
                      </div>
                    </div>
                    <div className="flex items-center gap-gutter-xs shrink-0">
                      <span className="font-mono text-mono-sm text-primary tabular-nums">
                        {entry.size}
                      </span>
                      <span className="material-symbols-outlined text-on-surface-variant text-[16px]" aria-hidden="true">
                        chevron_right
                      </span>
                    </div>
                  </button>
                ))}
              </div>
            )}

            <div className="flex justify-end">
              <button
                type="button"
                onClick={() => {
                  setFileManagerOpen(false);
                  setSelectedDir(null);
                }}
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
