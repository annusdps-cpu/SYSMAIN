import React, { useEffect, useMemo, useState } from 'react';
import { useTelemetry } from '../context/TelemetryContext';
import type { ProcessItem } from '../types/sysmain';

type SortMode = 'cpu' | 'ram' | 'pid';
type FilterMode = 'all' | 'user' | 'system';

export const ProcessesTab: React.FC = () => {
  const {
    processes,
    forceStopProcess,
    boostSelectedProcesses,
    telemetry,
  } = useTelemetry();

  const [search, setSearch] = useState('');
  const [filter, setFilter] = useState<FilterMode>('all');
  const [sortIndex, setSortIndex] = useState(0);
  const [selectedIds, setSelectedIds] = useState<string[]>([]);
  const [boostedBanner, setBoostedBanner] = useState(false);
  const [inspectingProc, setInspectingProc] = useState<ProcessItem | null>(null);

  useEffect(() => {
    if (!inspectingProc) return;
    const onKeyDown = (e: KeyboardEvent) => {
      if (e.key === 'Escape') setInspectingProc(null);
    };
    window.addEventListener('keydown', onKeyDown);
    return () => window.removeEventListener('keydown', onKeyDown);
  }, [inspectingProc]);

  const sortModes: { key: SortMode; label: string }[] = [
    { key: 'cpu', label: 'CPU ↓' },
    { key: 'ram', label: 'RAM ↓' },
    { key: 'pid', label: 'PID ↑' },
  ];
  const activeSort = sortModes[sortIndex];

  const filteredProcesses = useMemo(() => {
    const q = search.trim().toLowerCase();
    return processes
      .filter((p) => {
        const matchesCat = filter === 'all' || p.category === filter;
        const matchesQ =
          !q ||
          p.name.toLowerCase().includes(q) ||
          p.packageName.toLowerCase().includes(q) ||
          String(p.pid).includes(q);
        return matchesCat && matchesQ;
      })
      .sort((a, b) => {
        if (activeSort.key === 'pid') return a.pid - b.pid;
        if (activeSort.key === 'ram') return b.ramMb - a.ramMb;
        return b.cpu - a.cpu;
      });
  }, [processes, filter, search, activeSort.key]);

  const toggleSelect = (id: string) => {
    setSelectedIds((prev) =>
      prev.includes(id) ? prev.filter((item) => item !== id) : [...prev, id]
    );
  };

  const handleBoost = () => {
    if (selectedIds.length === 0) return;
    boostSelectedProcesses(selectedIds);
    setSelectedIds([]);
    setBoostedBanner(true);
    window.setTimeout(() => setBoostedBanner(false), 1500);
  };

  const isNative = telemetry.source === 'native-bridge';

  return (
    <main
      className={`flex-1 p-page-margin flex flex-col gap-gutter-md ${
        selectedIds.length > 0 || boostedBanner ? 'pb-20' : 'pb-gutter-xl'
      }`}
    >
      {/* Overview Strip */}
      <section aria-label="Process totals" className="grid grid-cols-3 gap-gutter-xs">
        <div className="bg-surface-container-lowest border border-outline-variant rounded-md p-gutter-sm flex flex-col gap-0.5">
          <span className="font-body text-body-sm text-on-surface-variant">Visible</span>
          <span className="font-mono text-mono-md text-on-surface tabular-nums">
            {processes.length}
          </span>
        </div>
        <div className="bg-surface-container-lowest border border-outline-variant rounded-md p-gutter-sm flex flex-col gap-0.5">
          <span className="font-body text-body-sm text-on-surface-variant">Thread Load</span>
          <span className="font-mono text-mono-md text-primary tabular-nums">
            {telemetry.cpuTotal.toFixed(0)}%
          </span>
        </div>
        <div className="bg-surface-container-lowest border border-outline-variant rounded-md p-gutter-sm flex flex-col gap-0.5">
          <span className="font-body text-body-sm text-on-surface-variant">
            {telemetry.ramUsedGb !== null ? 'RAM Used' : 'Self Heap'}
          </span>
          <span className="font-mono text-mono-md text-on-surface tabular-nums">
            {telemetry.ramUsedGb !== null
              ? `${telemetry.ramUsedGb.toFixed(1)} GB`
              : telemetry.selfRamMb !== null
                ? `${telemetry.selfRamMb} MB`
                : 'N/A'}
          </span>
        </div>
      </section>

      {/* Search + Sort Controls */}
      <section aria-label="Search and filter processes" className="flex flex-col gap-gutter-sm">
        <div className="flex items-center gap-gutter-sm">
          <div className="relative flex-1">
            <span
              className="material-symbols-outlined text-on-surface-variant text-[20px] absolute left-gutter-md top-1/2 -translate-y-1/2 pointer-events-none"
              aria-hidden="true"
            >
              search
            </span>
            <input
              type="search"
              value={search}
              onChange={(e) => setSearch(e.target.value)}
              placeholder="Search app, package, or PID..."
              aria-label="Search processes"
              className="w-full pl-10 pr-gutter-md py-gutter-sm bg-surface-container-lowest border border-outline-variant rounded-full font-body text-body-md text-on-surface placeholder:text-on-surface-variant focus:outline-none focus:ring-2 focus:ring-primary focus:border-primary"
            />
          </div>
          <button
            type="button"
            onClick={() => setSortIndex((i) => (i + 1) % sortModes.length)}
            aria-label="Cycle sort order"
            className="inline-flex items-center gap-gutter-xs px-gutter-md py-gutter-sm rounded-full bg-surface-container-lowest border border-outline-variant text-on-surface hover:bg-surface-container transition-colors duration-state-change shrink-0"
          >
            <span className="material-symbols-outlined text-[18px] text-primary" aria-hidden="true">
              sort
            </span>
            <span className="font-mono text-label-sm">{activeSort.label}</span>
          </button>
        </div>

        {/* Category Filter Chips */}
        <div
          className="flex items-center gap-gutter-xs overflow-x-auto no-scrollbar"
          role="group"
          aria-label="Process category filters"
        >
          <button
            type="button"
            aria-pressed={filter === 'all'}
            onClick={() => setFilter('all')}
            className={`shrink-0 px-gutter-md py-gutter-xs rounded-full transition-colors duration-state-change ${
              filter === 'all'
                ? 'bg-primary text-on-primary'
                : 'bg-surface-container-lowest border border-outline-variant text-on-surface-variant hover:bg-surface-container'
            }`}
          >
            <span className="font-body text-label-sm">All ({processes.length})</span>
          </button>
          <button
            type="button"
            aria-pressed={filter === 'user'}
            onClick={() => setFilter('user')}
            className={`shrink-0 px-gutter-md py-gutter-xs rounded-full transition-colors duration-state-change ${
              filter === 'user'
                ? 'bg-primary text-on-primary'
                : 'bg-surface-container-lowest border border-outline-variant text-on-surface-variant hover:bg-surface-container'
            }`}
          >
            <span className="font-body text-label-sm">User Apps</span>
          </button>
          <button
            type="button"
            aria-pressed={filter === 'system'}
            onClick={() => setFilter('system')}
            className={`shrink-0 px-gutter-md py-gutter-xs rounded-full transition-colors duration-state-change ${
              filter === 'system'
                ? 'bg-primary text-on-primary'
                : 'bg-surface-container-lowest border border-outline-variant text-on-surface-variant hover:bg-surface-container'
            }`}
          >
            <span className="font-body text-label-sm">System</span>
          </button>
        </div>
      </section>

      {/* Process List */}
      <section aria-label="Running processes" className="flex flex-col gap-gutter-sm">
        {filteredProcesses.length === 0 ? (
          <div className="bg-surface-container-lowest border border-outline-variant rounded-lg p-gutter-xl flex flex-col items-center gap-gutter-sm text-center">
            <span className="material-symbols-outlined text-[28px] text-on-surface-variant" aria-hidden="true">
              search_off
            </span>
            <p className="font-body text-body-md text-on-surface">
              No matching processes in current filter.
            </p>
            <button
              type="button"
              onClick={() => {
                setSearch('');
                setFilter('all');
              }}
              className="px-gutter-md py-1.5 rounded-full bg-primary-tint text-primary font-body text-label-sm hover:bg-primary hover:text-on-primary transition-colors duration-state-change"
            >
              Reset Filter
            </button>
          </div>
        ) : (
          filteredProcesses.map((proc) => {
            const statusClass =
              proc.statusTone === 'success'
                ? 'bg-success-container text-on-success-container'
                : proc.statusTone === 'primary'
                  ? 'bg-primary-tint text-primary'
                  : 'bg-surface-container-high text-on-surface';

            const displayCpu = proc.isSelf ? telemetry.selfCpu : proc.cpu;
            const displayRam = proc.isSelf ? (telemetry.selfRamMb ?? 0) : proc.ramMb;
            const canBoost = proc.category === 'user' && !proc.isSelf && proc.canForceStop;

            return (
              <details
                key={proc.id}
                className="bg-surface-container-lowest border border-outline-variant rounded-lg overflow-hidden"
              >
                <summary className="list-none cursor-pointer p-gutter-md flex items-center gap-gutter-sm select-none hover:bg-surface-container-low transition-colors duration-state-change">
                  {canBoost ? (
                    <input
                      type="checkbox"
                      checked={selectedIds.includes(proc.id)}
                      onClick={(e) => e.stopPropagation()}
                      onChange={() => toggleSelect(proc.id)}
                      aria-label={`Select ${proc.name}`}
                      className="w-4 h-4 rounded-sm border-outline text-primary focus:ring-primary shrink-0"
                    />
                  ) : (
                    <input
                      type="checkbox"
                      disabled
                      checked={false}
                      onClick={(e) => e.stopPropagation()}
                      aria-label={`${proc.name} is protected`}
                      title="Protected process cannot be boosted"
                      className="w-4 h-4 rounded-sm border-outline opacity-35 cursor-not-allowed shrink-0"
                    />
                  )}
                  <div
                    className={`w-9 h-9 rounded-md ${proc.iconBgClass} ${proc.iconTextClass} flex items-center justify-center shrink-0`}
                  >
                    <span className="material-symbols-outlined text-[20px]" aria-hidden="true">
                      {proc.icon}
                    </span>
                  </div>
                  <div className="flex-1 min-w-0 flex flex-col gap-0.5">
                    <div className="flex items-center justify-between gap-gutter-sm">
                      <span className="font-body text-title-md text-on-surface truncate">
                        {proc.name}
                      </span>
                      <span className="font-mono text-mono-md text-primary tabular-nums shrink-0">
                        {displayCpu.toFixed(1)}%
                      </span>
                    </div>
                    <div className="flex items-center justify-between gap-gutter-sm">
                      <span className="font-mono text-mono-sm text-on-surface-variant truncate">
                        {proc.packageName}
                      </span>
                      <span className="font-mono text-mono-sm text-on-surface-variant tabular-nums shrink-0">
                        {displayRam > 0 ? `${displayRam} MB` : 'N/A'}
                      </span>
                    </div>
                  </div>
                  <span
                    className="material-symbols-outlined accordion-chevron text-on-surface-variant text-[20px] transition-transform duration-surface-enter shrink-0"
                    aria-hidden="true"
                  >
                    expand_more
                  </span>
                </summary>

                <div className="px-gutter-md pb-gutter-md pt-gutter-sm border-t border-outline-variant bg-surface-container-low flex flex-col gap-gutter-sm">
                  <div className="flex items-center justify-between gap-gutter-sm">
                    <span className={`px-gutter-sm py-0.5 rounded-full ${statusClass}`}>
                      <span className="font-body text-label-sm">{proc.statusLabel}</span>
                    </span>
                    <span className="font-mono text-mono-sm text-on-surface-variant tabular-nums">
                      {proc.pid > 0 ? `PID ${proc.pid} • ` : ''}Uptime: {proc.uptime}
                    </span>
                  </div>

                  <div className="flex items-center justify-end gap-gutter-sm">
                    <button
                      type="button"
                      onClick={() => setInspectingProc(proc)}
                      className="inline-flex items-center gap-gutter-xs px-gutter-md py-1.5 rounded-full bg-surface-container-lowest border border-outline-variant text-on-surface hover:bg-surface-container transition-colors duration-state-change"
                    >
                      <span className="material-symbols-outlined text-[16px]" aria-hidden="true">
                        info
                      </span>
                      <span className="font-body text-label-sm">App Info</span>
                    </button>
                    {proc.canForceStop && (
                      <button
                        type="button"
                        onClick={() => forceStopProcess(proc.id)}
                        className="inline-flex items-center gap-gutter-xs px-gutter-md py-1.5 rounded-full bg-error-container text-on-error-container hover:bg-error hover:text-on-error transition-colors duration-state-change"
                      >
                        <span className="material-symbols-outlined text-[16px]" aria-hidden="true">
                          stop_circle
                        </span>
                        <span className="font-body text-label-sm">Force Stop</span>
                      </button>
                    )}
                  </div>
                </div>
              </details>
            );
          })
        )}

        {!isNative && (
          <div className="bg-surface-container-low border border-outline-variant rounded-lg p-gutter-md flex items-start gap-gutter-sm">
            <span className="material-symbols-outlined text-primary text-[20px] shrink-0" aria-hidden="true">
              shield
            </span>
            <p className="font-body text-body-sm text-on-surface-variant text-pretty">
              Android browsers isolate web apps from viewing or force-stopping other installed apps&apos; PIDs. Build the Android APK (Capacitor + Usage Access / Shizuku bridge) to stream live system processes.
            </p>
          </div>
        )}
      </section>

      {/* Floating Boost Action Button */}
      {(selectedIds.length > 0 || boostedBanner) && (
        <div className="sticky bottom-gutter-lg self-end z-20 pt-gutter-sm">
          <button
            type="button"
            onClick={handleBoost}
            className="inline-flex items-center justify-center gap-gutter-sm px-gutter-lg py-gutter-md rounded-full bg-primary text-on-primary shadow-md hover:bg-primary-container transition-colors duration-state-change ease-state-change"
          >
            <span className="material-symbols-outlined text-[20px]" aria-hidden="true">
              rocket_launch
            </span>
            <span className="font-body text-label-lg">
              {boostedBanner ? 'Boosted' : `Boost (${selectedIds.length})`}
            </span>
          </button>
        </div>
      )}

      {/* App Info Modal */}
      {inspectingProc && (
        <div
          className="fixed top-0 right-0 bottom-0 left-0 z-50 bg-[rgba(0,0,0,0.5)] flex items-end sm:items-center justify-center p-gutter-lg"
          onClick={() => setInspectingProc(null)}
        >
          <div
            role="dialog"
            aria-modal="true"
            aria-label={`${inspectingProc.name} details`}
            className="w-full max-w-[358px] bg-surface-container-lowest border border-outline-variant rounded-lg p-gutter-lg flex flex-col gap-gutter-md shadow-xl"
            onClick={(e) => e.stopPropagation()}
          >
            <div className="flex items-center justify-between gap-gutter-sm">
              <div className="flex items-center gap-gutter-sm min-w-0">
                <div
                  className={`w-10 h-10 rounded-md ${inspectingProc.iconBgClass} ${inspectingProc.iconTextClass} flex items-center justify-center shrink-0`}
                >
                  <span className="material-symbols-outlined text-[22px]" aria-hidden="true">
                    {inspectingProc.icon}
                  </span>
                </div>
                <div className="flex flex-col min-w-0">
                  <h3 className="font-headline text-headline-md text-on-surface truncate">
                    {inspectingProc.name}
                  </h3>
                  <span className="font-mono text-mono-sm text-on-surface-variant truncate">
                    {inspectingProc.packageName}
                  </span>
                </div>
              </div>
              <button
                type="button"
                onClick={() => setInspectingProc(null)}
                aria-label="Close app info"
                className="w-8 h-8 rounded-full inline-flex items-center justify-center text-on-surface-variant hover:bg-surface-container"
              >
                <span className="material-symbols-outlined text-[18px]" aria-hidden="true">
                  close
                </span>
              </button>
            </div>

            <div className="bg-surface-container-low border border-outline-variant rounded-md p-gutter-md flex flex-col gap-gutter-xs">
              <div className="flex justify-between py-1 border-b border-outline-variant">
                <span className="font-body text-body-sm text-on-surface-variant">PID / UID</span>
                <span className="font-mono text-mono-sm text-on-surface tabular-nums">
                  {inspectingProc.pid > 0 ? `${inspectingProc.pid} / ${inspectingProc.uid}` : 'Browser Sandbox'}
                </span>
              </div>
              <div className="flex justify-between py-1 border-b border-outline-variant">
                <span className="font-body text-body-sm text-on-surface-variant">Runtime</span>
                <span className="font-mono text-mono-sm text-on-surface truncate max-w-[180px]">
                  {inspectingProc.version}
                </span>
              </div>
              <div className="flex justify-between py-1 border-b border-outline-variant">
                <span className="font-body text-body-sm text-on-surface-variant">Memory</span>
                <span className="font-mono text-mono-sm text-on-surface tabular-nums">
                  {inspectingProc.isSelf
                    ? telemetry.selfRamMb !== null
                      ? `${telemetry.selfRamMb} MB`
                      : 'N/A'
                    : `${inspectingProc.ramMb} MB`}
                </span>
              </div>
              <div className="flex justify-between py-1">
                <span className="font-body text-body-sm text-on-surface-variant">Logical Threads</span>
                <span className="font-mono text-mono-sm text-on-surface tabular-nums">
                  {inspectingProc.threads}
                </span>
              </div>
            </div>

            <div className="flex items-center justify-end gap-gutter-sm">
              {inspectingProc.canForceStop && (
                <button
                  type="button"
                  onClick={() => {
                    forceStopProcess(inspectingProc.id);
                    setInspectingProc(null);
                  }}
                  className="inline-flex items-center gap-gutter-xs px-gutter-md py-1.5 rounded-full bg-error-container text-on-error-container hover:bg-error hover:text-on-error transition-colors duration-state-change"
                >
                  <span className="material-symbols-outlined text-[16px]" aria-hidden="true">
                    stop_circle
                  </span>
                  <span className="font-body text-label-sm">Force Stop</span>
                </button>
              )}
              <button
                type="button"
                onClick={() => setInspectingProc(null)}
                className="px-gutter-md py-1.5 rounded-full bg-primary text-on-primary font-body text-label-sm"
              >
                Done
              </button>
            </div>
          </div>
        </div>
      )}
    </main>
  );
};
