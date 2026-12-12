import React, { useRef, useState } from 'react';
import { useTelemetry } from '../context/TelemetryContext';

export const FloatingWindowOverlay: React.FC = () => {
  const {
    floatingOpen,
    setFloatingOpen,
    floatingPrefs,
    updateFloatingPrefs,
    telemetry,
    formatTemp,
    formatSpeed,
    isDark,
    navigateTo,
  } = useTelemetry();

  const [pos, setPos] = useState<{ x: number; y: number }>({ x: 16, y: 120 });
  const dragState = useRef<{
    dragging: boolean;
    startX: number;
    startY: number;
    origX: number;
    origY: number;
  }>({ dragging: false, startX: 0, startY: 0, origX: 16, origY: 120 });

  if (!floatingOpen) return null;

  const totalNet = telemetry.netDownKbps + telemetry.netUpKbps;
  const alpha = Math.max(20, Math.min(100, floatingPrefs.opacity)) / 100;
  const isMinimal = floatingPrefs.compactPill;

  const containerBg = isDark
    ? `rgba(13, 15, 20, ${alpha})`
    : `rgba(255, 255, 255, ${alpha})`;
  const headerBg = isDark
    ? `rgba(13, 15, 20, ${Math.min(1, alpha * 0.6)})`
    : 'rgba(0, 64, 168, 0.05)';
  const rowBg = isDark
    ? `rgba(13, 15, 20, ${Math.min(1, alpha * 0.45)})`
    : 'rgba(0, 64, 168, 0.05)';

  const onPointerDown = (e: React.PointerEvent<HTMLElement>) => {
    if ((e.target as HTMLElement).closest('button')) return;
    try {
      e.currentTarget.setPointerCapture?.(e.pointerId);
    } catch {
      // Ignore on WebViews that reject synthetic pointer capture
    }
    dragState.current = {
      dragging: true,
      startX: e.clientX,
      startY: e.clientY,
      origX: pos.x,
      origY: pos.y,
    };
  };

  const onPointerMove = (e: React.PointerEvent<HTMLElement>) => {
    if (!dragState.current.dragging) return;
    const dx = e.clientX - dragState.current.startX;
    const dy = e.clientY - dragState.current.startY;
    const vw = document.documentElement.clientWidth || window.innerWidth;
    const vh = document.documentElement.clientHeight || window.innerHeight;
    const maxX = Math.max(16, vw - 260);
    const maxY = Math.max(16, vh - 160);
    setPos({
      x: Math.max(8, Math.min(maxX, dragState.current.origX + dx)),
      y: Math.max(8, Math.min(maxY, dragState.current.origY + dy)),
    });
  };

  const onPointerUp = () => {
    if (!dragState.current.dragging) return;
    dragState.current.dragging = false;
    if (floatingPrefs.snapToEdges) {
      setPos((prev) => {
        const vw = document.documentElement.clientWidth || window.innerWidth;
        const mid = vw / 2;
        const winW = isMinimal ? 260 : 230;
        const snappedX =
          prev.x + winW / 2 < mid ? 12 : Math.max(12, vw - winW - 12);
        return { ...prev, x: snappedX };
      });
    }
  };

  return (
    <aside
      id="floating-window"
      aria-label="SYSMAIN Floating Telemetry Window"
      style={{
        left: `${pos.x}px`,
        top: `${pos.y}px`,
        backgroundColor: containerBg,
        textShadow: isDark
          ? '0 1px 2px rgba(0, 0, 0, 0.95), 0 0 1px rgba(0, 0, 0, 0.9)'
          : undefined,
      }}
      className={`fixed z-50 border border-outline-variant rounded-lg shadow-xl overflow-hidden backdrop-blur-sm select-none ${
        isMinimal ? 'w-auto min-w-[210px] max-w-[310px]' : 'w-[230px]'
      }`}
    >
      {!isMinimal ? (
        <div className="flex flex-col">
          {/* Overlay Drag & Title Bar */}
          <header
            onPointerDown={onPointerDown}
            onPointerMove={onPointerMove}
            onPointerUp={onPointerUp}
            style={{ backgroundColor: headerBg }}
            className="border-b border-outline-variant px-gutter-sm py-1.5 flex items-center justify-between gap-gutter-xs cursor-grab active:cursor-grabbing touch-none"
          >
            <div className="flex items-center gap-gutter-xs min-w-0">
              <span
                className="material-symbols-outlined text-[14px] text-outline shrink-0"
                aria-hidden="true"
              >
                drag_indicator
              </span>
              <span className="w-1.5 h-1.5 rounded-full bg-success shrink-0" aria-hidden="true" />
              <span className="font-headline text-label-sm text-on-surface tracking-tight truncate">
                SYSMAIN
              </span>
            </div>

            <div className="flex items-center gap-0.5 shrink-0">
              <button
                type="button"
                onClick={() => updateFloatingPrefs({ compactPill: true })}
                aria-label="Shrink to minimal bar"
                title="Minimal Bar"
                className="w-6 h-6 rounded-full inline-flex items-center justify-center text-on-surface-variant hover:bg-surface-container transition-colors duration-state-change"
              >
                <span className="material-symbols-outlined text-[14px]" aria-hidden="true">
                  compress
                </span>
              </button>
              <button
                type="button"
                onClick={() => navigateTo('dashboard', 'summary')}
                aria-label="Open full SYSMAIN app"
                title="Open Full App"
                className="w-6 h-6 rounded-full inline-flex items-center justify-center text-on-surface-variant hover:bg-surface-container transition-colors duration-state-change"
              >
                <span className="material-symbols-outlined text-[14px]" aria-hidden="true">
                  open_in_new
                </span>
              </button>
              <button
                type="button"
                onClick={() => setFloatingOpen(false)}
                aria-label="Close floating window"
                title="Close"
                className="w-6 h-6 rounded-full inline-flex items-center justify-center text-on-surface-variant hover:bg-error-container hover:text-on-error-container transition-colors duration-state-change"
              >
                <span className="material-symbols-outlined text-[14px]" aria-hidden="true">
                  close
                </span>
              </button>
            </div>
          </header>

          {/* Live Telemetry Grid */}
          <div className="p-gutter-sm grid grid-cols-1 gap-1 tabular-nums">
            {floatingPrefs.showCpu && (
              <div
                style={{ backgroundColor: rowBg }}
                className="flex items-center justify-between px-gutter-sm py-1 rounded-sm"
              >
                <span className="font-body text-label-sm text-on-surface-variant">
                  CPU
                </span>
                <span className="font-mono text-mono-md text-primary">
                  {telemetry.cpuTotal}%
                </span>
              </div>
            )}
            {floatingPrefs.showRam && (
              <div
                style={{ backgroundColor: rowBg }}
                className="flex items-center justify-between px-gutter-sm py-1 rounded-sm"
              >
                <span className="font-body text-label-sm text-on-surface-variant">
                  {telemetry.ramUsedGb !== null ? 'RAM' : 'HEAP'}
                </span>
                <span className="font-mono text-mono-md text-on-surface">
                  {telemetry.ramUsedGb !== null
                    ? `${telemetry.ramUsedGb.toFixed(1)} GB`
                    : telemetry.selfRamMb !== null
                      ? `${telemetry.selfRamMb} MB`
                      : '—'}
                </span>
              </div>
            )}
            {floatingPrefs.showNet && (
              <div
                style={{ backgroundColor: rowBg }}
                className="flex items-center justify-between px-gutter-sm py-1 rounded-sm"
              >
                <span className="font-body text-label-sm text-on-surface-variant">
                  NET
                </span>
                <span className="font-mono text-mono-md text-secondary">
                  {formatSpeed(totalNet)}
                </span>
              </div>
            )}
            <div
              style={{ backgroundColor: rowBg }}
              className="flex items-center justify-between px-gutter-sm py-1 rounded-sm"
            >
              <span className="font-body text-label-sm text-on-surface-variant">
                TEMP
              </span>
              <span className="font-mono text-mono-md text-on-surface">
                {formatTemp(telemetry.batteryTempC ?? telemetry.cpuTempC, 0)}
              </span>
            </div>
            {floatingPrefs.showBattery && (
              <div
                style={{ backgroundColor: rowBg }}
                className="flex items-center justify-between px-gutter-sm py-1 rounded-sm"
              >
                <span className="font-body text-label-sm text-on-surface-variant">
                  {telemetry.batteryWatts !== null ? 'PWR' : 'BAT'}
                </span>
                <span className="font-mono text-mono-md text-warning">
                  {telemetry.batteryWatts !== null
                    ? `${telemetry.batteryWatts.toFixed(1)}W`
                    : telemetry.batteryPct !== null
                      ? `${telemetry.batteryPct}%`
                      : '—'}
                </span>
              </div>
            )}
          </div>
        </div>
      ) : (
        /* Minimum / Compact Strip Mode */
        <div
          onPointerDown={onPointerDown}
          onPointerMove={onPointerMove}
          onPointerUp={onPointerUp}
          className="px-gutter-sm py-1.5 flex items-center justify-between gap-gutter-xs cursor-grab active:cursor-grabbing touch-none"
        >
          <div className="flex flex-wrap items-center gap-x-1.5 gap-y-0.5 tabular-nums min-w-0">
            {floatingPrefs.showCpu && (
              <span className="font-mono text-mono-sm text-primary">
                {telemetry.cpuTotal}%
              </span>
            )}
            {floatingPrefs.showRam && (
              <>
                <span className="font-mono text-mono-sm text-outline-variant">|</span>
                <span className="font-mono text-mono-sm text-on-surface">
                  {telemetry.ramUsedGb !== null
                    ? `${Math.round(telemetry.ramUsedGb)}GB`
                    : telemetry.selfRamMb !== null
                      ? `${Math.round(telemetry.selfRamMb)}MB`
                      : '—'}
                </span>
              </>
            )}
            {floatingPrefs.showNet && (
              <>
                <span className="font-mono text-mono-sm text-outline-variant">|</span>
                <span className="font-mono text-mono-sm text-secondary">
                  {formatSpeed(totalNet, true)}
                </span>
              </>
            )}
            <span className="font-mono text-mono-sm text-outline-variant">|</span>
            <span className="font-mono text-mono-sm text-on-surface">
              {formatTemp(telemetry.batteryTempC ?? telemetry.cpuTempC, 0)}
            </span>
            {floatingPrefs.showBattery && (
              <>
                <span className="font-mono text-mono-sm text-outline-variant">|</span>
                <span className="font-mono text-mono-sm text-warning">
                  {telemetry.batteryWatts !== null
                    ? `${telemetry.batteryWatts.toFixed(1)}W`
                    : telemetry.batteryPct !== null
                      ? `${telemetry.batteryPct}%`
                      : '—'}
                </span>
              </>
            )}
          </div>
          <button
            type="button"
            onClick={() => updateFloatingPrefs({ compactPill: false })}
            aria-label="Expand floating window"
            title="Expand Window"
            className="w-5 h-5 rounded-full inline-flex items-center justify-center text-on-surface-variant hover:bg-surface-container transition-colors duration-state-change shrink-0"
          >
            <span className="material-symbols-outlined text-[13px]" aria-hidden="true">
              open_in_full
            </span>
          </button>
        </div>
      )}
    </aside>
  );
};
