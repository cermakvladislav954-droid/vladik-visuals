import { useEffect, useState } from 'react';
import { invoke } from '@tauri-apps/api/core';
import { checkUpdate, installUpdate } from '@tauri-apps/plugin-updater';
import { open } from '@tauri-apps/plugin-shell';
import { Tabs, TabList, TabTrigger, TabContent } from '@/components/ui/Tabs';
import { Button } from '@/components/ui/Button';
import { Input } from '@/components/ui/Input';
import { AltManager } from '@/components/AltManager';
import { Settings } from '@/components/Settings';
import { LaunchButton } from '@/components/LaunchButton';
import { VersionInfo } from '@/components/VersionInfo';
import { Toast, useToast } from '@/components/ui/Toast';
import {
  Sparkles,
  User,
  Settings as SettingsIcon,
  Github,
  ExternalLink,
  CheckCircle,
  AlertCircle,
  Loader2
} from 'lucide-react';

interface UpdateInfo {
  available: boolean;
  version?: string;
  notes?: string;
  date?: string;
}

function App() {
  const [currentVersion, setCurrentVersion] = useState('1.0.0');
  const [updateInfo, setUpdateInfo] = useState<UpdateInfo>({ available: false });
  const [checkingUpdate, setCheckingUpdate] = useState(false);
  const [installingUpdate, setInstallingUpdate] = useState(false);
  const { toast } = useToast();

  useEffect(() => {
    loadVersion();
    checkForUpdates();
  }, []);

  const loadVersion = async () => {
    try {
      const version = await invoke<string>('get_app_version');
      setCurrentVersion(version);
    } catch (e) {
      console.error('Failed to get version:', e);
    }
  };

  const checkForUpdates = async () => {
    setCheckingUpdate(true);
    try {
      const update = await checkUpdate();
      if (update?.available) {
        setUpdateInfo({
          available: true,
          version: update.version,
          notes: update.body,
          date: update.date,
        });
        toast({
          title: 'Оновлення доступне!',
          description: `Версія ${update.version} готова до завантаження`,
          variant: 'success',
        });
      } else {
        setUpdateInfo({ available: false });
      }
    } catch (e) {
      console.error('Update check failed:', e);
    } finally {
      setCheckingUpdate(false);
    }
  };

  const handleInstallUpdate = async () => {
    setInstallingUpdate(true);
    try {
      const installed = await installUpdate();
      if (installed) {
        toast({
          title: 'Оновлення встановлено',
          description: 'Лаунчер перезапуститься через кілька секунд',
          variant: 'success',
        });
        setTimeout(() => invoke('restart_app'), 2000);
      }
    } catch (e) {
      toast({
        title: 'Помилка оновлення',
        description: String(e),
        variant: 'error',
      });
    } finally {
      setInstallingUpdate(false);
    }
  };

  const openGitHub = () => open('https://github.com/cermakvladislav954-droid/vladik-visuals');
  const openDiscord = () => open('https://discord.gg/yourinvite');

  return (
    <div className="min-h-screen flex flex-col">
      {/* Header */}
      <header className="neon-card border-b border-neon-border/30 px-6 py-4">
        <div className="max-w-6xl mx-auto flex items-center justify-between">
          <div className="flex items-center gap-4">
            <div className="relative p-2 neon-glow">
              <Sparkles className="w-8 h-8 text-neon-primary animate-pulse-slow" />
            </div>
            <div>
              <h1 className="text-xl font-bold text-gradient">Vladik Visuals</h1>
              <p className="text-xs text-neon-muted font-mono">Custom Fabric Launcher</p>
            </div>
            <VersionInfo version={currentVersion} />
          </div>

          <div className="flex items-center gap-3">
            <Button
              variant="ghost"
              size="sm"
              onClick={openGitHub}
              className="gap-2"
            >
              <Github className="w-4 h-4" />
              GitHub
            </Button>
            <Button
              variant="ghost"
              size="sm"
              onClick={openDiscord}
              className="gap-2"
            >
              <ExternalLink className="w-4 h-4" />
              Discord
            </Button>

            {/* Update button */}
            {updateInfo.available && (
              <Button
                variant="primary"
                size="sm"
                onClick={handleInstallUpdate}
                loading={installingUpdate}
                className="gap-2"
              >
                <Loader2 className="w-4 h-4 animate-spin" />
                Оновити до {updateInfo.version}
              </Button>
            )}

            <Button
              variant="ghost"
              size="sm"
              onClick={checkForUpdates}
              loading={checkingUpdate}
              className="gap-2"
            >
              <Loader2 className="w-4 h-4 animate-spin" />
              Перевірити
            </Button>
          </div>
        </div>
      </header>

      {/* Main Content */}
      <main className="flex-1 max-w-6xl mx-auto w-full px-6 py-8">
        <Tabs defaultValue="accounts" className="w-full">
          <TabList className="neon-card p-1 gap-1 mb-6">
            <TabTrigger value="accounts" className="tab-btn">
              <User className="w-4 h-4 mr-2" />
              Акаунти
            </TabTrigger>
            <TabTrigger value="launch" className="tab-btn">
              <Sparkles className="w-4 h-4 mr-2" />
              Запуск
            </TabTrigger>
            <TabTrigger value="settings" className="tab-btn">
              <SettingsIcon className="w-4 h-4 mr-2" />
              Налаштування
            </TabTrigger>
          </TabList>

          <TabContent value="accounts">
            <AltManager onNickChange={() => checkForUpdates()} />
          </TabContent>

          <TabContent value="launch">
            <LaunchButton />
          </TabContent>

          <TabContent value="settings">
            <Settings />
          </TabContent>
        </Tabs>
      </main>

      {/* Footer */}
      <footer className="neon-card border-t border-neon-border/30 px-6 py-4">
        <div className="max-w-6xl mx-auto flex items-center justify-between text-sm text-neon-muted">
          <p>Vladik Visuals Launcher v{currentVersion} — Built with Tauri + React</p>
          <p className="font-mono">Неоновий стиль • Автооновлення • Приватність</p>
        </div>
      </footer>

      <Toast />
    </div>
  );
}

export default App;