import { useEffect, useState } from 'react';
import { invoke } from '@tauri-apps/api/core';
import { check, Update } from '@tauri-apps/plugin-updater';
import { open } from '@tauri-apps/plugin-shell';
import { appWindow } from '@tauri-apps/api/window';
import { listen } from '@tauri-apps/api/event';
import { Tabs, TabList, TabTrigger, TabContent } from '@/components/ui/Tabs';
import { Button } from '@/components/ui/Button';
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
  Loader2,
  Minimize,
  X,
  ArrowRight
} from 'lucide-react';

interface UpdateInfo {
  available: boolean;
  version?: string;
  notes?: string;
  date?: string;
}

interface JavaInfo {
  path: string;
  version: string;
  is_bundled: boolean;
}

function App() {
  const [currentVersion, setCurrentVersion] = useState('1.0.0');
  const [updateInfo, setUpdateInfo] = useState<UpdateInfo>({ available: false });
  const [checkingUpdate, setCheckingUpdate] = useState(false);
  const [installingUpdate, setInstallingUpdate] = useState(false);
  const [pendingUpdate, setPendingUpdate] = useState<Update | null>(null);
  const [javaInfo, setJavaInfo] = useState<JavaInfo | null>(null);
  const [installingJava, setInstallingJava] = useState(false);
  const [javaProgress, setJavaProgress] = useState(0);
  const { toast } = useToast();

  useEffect(() => {
    loadVersion();
    checkForUpdates();
    loadJavaInfo();

    // Listen for Java install progress
    const unlisten = listen('java-install-progress', (event) => {
      setJavaProgress(event.payload as number);
    });

    return () => {
      unlisten.then(fn => fn());
    };
  }, []);

  const loadVersion = async () => {
    try {
      const version = await invoke<string>('get_app_version');
      setCurrentVersion(version);
    } catch (e) {
      console.error('Failed to get version:', e);
    }
  };

  const loadJavaInfo = async () => {
    try {
      const info = await invoke<JavaInfo | null>('get_java_info');
      setJavaInfo(info);
    } catch (e) {
      console.error('Failed to get Java info:', e);
    }
  };

  const handleInstallJava = async () => {
    setInstallingJava(true);
    setJavaProgress(0);
    try {
      const info = await invoke<JavaInfo>('install_java_command');
      setJavaInfo(info);
      toast({
        title: 'Java встановлено',
        description: `Temurin JRE 21 готова до використання`,
        variant: 'success',
      });
    } catch (e) {
      toast({
        title: 'Помилка встановлення Java',
        description: String(e),
        variant: 'error',
      });
    } finally {
      setInstallingJava(false);
      setJavaProgress(0);
    }
  };

  const handleMinimize = () => appWindow.minimize();
  const handleClose = () => appWindow.close();

  const checkForUpdates = async () => {
    setCheckingUpdate(true);
    try {
      const update = await check();
      if (update) {
        setPendingUpdate(update);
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
        setPendingUpdate(null);
      }
    } catch (e) {
      console.error('Update check failed:', e);
    } finally {
      setCheckingUpdate(false);
    }
  };

  const handleInstallUpdate = async () => {
    if (!pendingUpdate) return;
    setInstallingUpdate(true);
    try {
      await pendingUpdate.downloadAndInstall();
      toast({
        title: 'Оновлення встановлено',
        description: 'Лаунчер перезапуститься через кілька секунд',
        variant: 'success',
      });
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
      <header className="neon-card border-b border-neon-border/30 px-6 py-4 -m-6 mb-6 rounded-none" style={{ WebkitAppRegion: 'drag' }}>
        <div className="max-w-6xl mx-auto flex items-center justify-between">
          <div className="flex items-center gap-4" style={{ WebkitAppRegion: 'no-drag' }}>
            <div className="relative p-2 neon-glow">
              <Sparkles className="w-8 h-8 text-neon-primary animate-pulse-slow" />
            </div>
            <div>
              <h1 className="text-xl font-bold text-gradient">Vladik Visuals</h1>
              <p className="text-xs text-neon-muted font-mono">Custom Fabric Launcher</p>
            </div>
            <VersionInfo version={currentVersion} />

            {/* Java status indicator */}
            {javaInfo && (
              <span className="ml-4 px-3 py-1 rounded-full text-xs font-mono bg-neon-primary/10 text-neon-primary border border-neon-primary/20 flex items-center gap-1">
                <span className="w-2 h-2 rounded-full bg-neon-primary animate-pulse" />
                Java {javaInfo.is_bundled ? '(bundled)' : '(system)'}
              </span>
            )}
          </div>

          <div className="flex items-center gap-3" style={{ WebkitAppRegion: 'no-drag' }}>
            <Button variant="ghost" size="sm" onClick={openGitHub} className="gap-2">
              <Github className="w-4 h-4" /> GitHub
            </Button>
            <Button variant="ghost" size="sm" onClick={openDiscord} className="gap-2">
              <ExternalLink className="w-4 h-4" /> Discord
            </Button>

            {updateInfo.available && (
              <Button variant="primary" size="sm" onClick={handleInstallUpdate} loading={installingUpdate} className="gap-2">
                <Loader2 className="w-4 h-4 animate-spin" /> Оновити до {updateInfo.version}
              </Button>
            )}

            <Button variant="ghost" size="sm" onClick={checkForUpdates} loading={checkingUpdate} className="gap-2">
              <Loader2 className="w-4 h-4 animate-spin" /> Перевірити
            </Button>

            {/* Window controls */}
            <div className="flex items-center gap-1 ml-4">
              <button
                onClick={handleMinimize}
                className="w-8 h-8 rounded-lg bg-neon-card border border-neon-border/50 hover:border-neon-primary/50 hover:bg-neon-primary/10 flex items-center justify-center transition-all duration-200"
                style={{ WebkitAppRegion: 'no-drag' }}
                aria-label="Згорнути"
              >
                <Minimize className="w-4 h-4 text-neon-text" />
              </button>
              <button
                onClick={handleClose}
                className="w-8 h-8 rounded-lg bg-neon-card border border-neon-border/50 hover:border-neon-secondary/50 hover:bg-neon-secondary/10 flex items-center justify-center transition-all duration-200"
                style={{ WebkitAppRegion: 'no-drag' }}
                aria-label="Закрити"
              >
                <X className="w-4 h-4 text-neon-text" />
              </button>
            </div>
          </div>
        </div>
      </header>

      {/* Main Content */}
      <main className="flex-1 max-w-6xl mx-auto w-full px-6 py-8">
        <Tabs defaultValue="accounts" className="w-full">
          <TabList className="neon-card p-1 gap-1 mb-6">
            <TabTrigger value="accounts" className="tab-btn">
              <User className="w-4 h-4 mr-2" /> Акаунти
            </TabTrigger>
            <TabTrigger value="launch" className="tab-btn">
              <Sparkles className="w-4 h-4 mr-2" /> Запуск
            </TabTrigger>
            <TabTrigger value="settings" className="tab-btn">
              <SettingsIcon className="w-4 h-4 mr-2" /> Налаштування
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