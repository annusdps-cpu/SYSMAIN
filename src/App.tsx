/**
 * @license
 * SPDX-License-Identifier: Apache-2.0
 */

import React from 'react';
import { TelemetryProvider, useTelemetry } from './context/TelemetryContext';
import { AppShellHeader } from './components/AppShellHeader';
import { WelcomeScreen } from './components/WelcomeScreen';
import { SummaryTab } from './components/SummaryTab';
import { ProcessesTab } from './components/ProcessesTab';
import { StorageTab } from './components/StorageTab';
import { BatteryTab } from './components/BatteryTab';
import { NetworkTab } from './components/NetworkTab';
import { DeviceInfoTab } from './components/DeviceInfoTab';
import { SettingsScreen } from './components/SettingsScreen';
import { PermissionsScreen } from './components/PermissionsScreen';
import { FloatingWindowOverlay } from './components/FloatingWindowOverlay';

const SysmainRouter: React.FC = () => {
  const { route, activeTab } = useTelemetry();

  return (
    <div className="min-h-screen w-full bg-surface md:bg-surface-container-low text-on-surface font-body antialiased">
      {route === 'welcome' && <WelcomeScreen />}

      {route === 'settings' && <SettingsScreen />}

      {route === 'permissions' && <PermissionsScreen />}

      {route === 'dashboard' && (
        <div className="min-h-screen w-full max-w-[390px] mx-auto bg-surface md:border-x md:border-outline-variant md:shadow-sm flex flex-col">
          <AppShellHeader />
          {activeTab === 'summary' && <SummaryTab />}
          {activeTab === 'processes' && <ProcessesTab />}
          {activeTab === 'storage' && <StorageTab />}
          {activeTab === 'battery' && <BatteryTab />}
          {activeTab === 'network' && <NetworkTab />}
          {activeTab === 'device-info' && <DeviceInfoTab />}
        </div>
      )}

      <FloatingWindowOverlay />
    </div>
  );
};

export default function App() {
  return (
    <TelemetryProvider>
      <SysmainRouter />
    </TelemetryProvider>
  );
}
