import { useState, useEffect } from 'react';
import { invoke } from '@tauri-apps/api/core';
import { Button } from '@/components/ui/Button';
import { useToast } from '@/components/ui/Toast';
import { Play, Loader2, CheckCircle, AlertTriangle, Cpu, MemoryStick, HardDrive, Download, RefreshCw } from 'lucide-react';

interface MinecraftInfo {
  javaPath: string | null;
  javaVersion: string | null;
  minecraftDir: string;
  modInstalled: boolean;
  modVersion: string | null;
  availableMemory: number;
  recommendedMemory: number;
}

export function LaunchButton() {
  const [info, setInfo] = useState<MinecraftInfo | null>(null);
  const [launching, setLaunching] = useState(false);
  const [progress, setProgress] = useState<string>('');
  const [downloadingMod, setDownloadingMod] = useState(false);
  const { toast } = useToast();

  const checkEnvironment = async () => {
    try {
      const data = await invoke<MinecraftInfo>('check_minecraft_environment');
      setInfo(data);
    } catch (e) {
      console.error('Environment check failed:', e);
    }
  };

  const downloadMod = async () => {
    setDownloadingMod(true);
    setProgress('Завантаження мода...');
    try {
      await invoke<string>('download_mod');
      toast({ title: 'Мод завантажено', description: 'Vladik Visuals готовий до гри', variant: 'success' });
      checkEnvironment(); // Refresh status
    } catch (e) {
      toast({ title: 'Помилка завантаження', description: String(e), variant: 'error' });
    } finally {
      setDownloadingMod(false);
      setProgress('');
    }
  };

  useEffect(() => { checkEnvironment(); }, []);

  const handleLaunch = async () => {
    if (!info) return;

    if (!info.javaPath) {
      return toast({
        title: 'Java не знайдена',
        description: 'Встановіть Java 17+ або вкажіть шлях в налаштуваннях',
        variant: 'error'
      });
    }

    if (!info.modInstalled) {
      return toast({
        title: 'Мод не встановлено',
        description: 'Vladik Visuals не знайдено в mods папці',
        variant: 'error'
      });
    }

    setLaunching(true);
    setProgress('Підготовка...');

    try {
      setProgress('Запуск Minecraft...');
      await invoke('launch_minecraft', {
        memory: info.recommendedMemory
      });
      toast({ title: 'Запущено!', description: 'Minecraft стартує з модом Vladik Visuals', variant: 'success' });
    } catch (e) {
      toast({ title: 'Помилка запуску', description: String(e), variant: 'error' });
    } finally {
      setLaunching(false);
      setProgress('');
    }
  };

  const openModsFolder = async () => {
    try {
      await invoke('open_mods_folder');
    } catch (e) {
      toast({ title: 'Помилка', description: 'Не вдалося відкрити папку', variant: 'error' });
    }
  };

  if (!info) {
    return (
      <div className="neon-card p-12 text-center animate-pulse-slow">
        <Loader2 className="w-8 h-8 text-neon-primary mx-auto animate-spin" />
        <p className="mt-4 text-neon-muted">Перевірка середовища...</p>
      </div>
    );
  }

  const canLaunch = info.javaPath && info.modInstalled;
  const memoryGB = info.availableMemory > 0 ? (info.availableMemory / 1024 / 1024 / 1024).toFixed(1) : '?';
  const recMemoryGB = info.recommendedMemory > 0 ? (info.recommendedMemory / 1024 / 1024 / 1024).toFixed(1) : '?';

  return (
    <div className="space-y-6">
      {/* Status cards */}
      <div className="grid grid-cols-1 md:grid-cols-3 gap-4">
        <StatusCard
          icon={Cpu}
          title="Java"
          value={info.javaVersion ? `v${info.javaVersion}` : 'Не знайдено'}
          status={info.javaPath ? 'ok' : 'error'}
          description={info.javaPath ? 'Готова до запуску' : 'Встановіть Java 17+'}
        />
        <StatusCard
          icon={HardDrive}
          title="Мод Vladik Visuals"
          value={info.modVersion ? `v${info.modVersion}` : 'Не встановлено'}
          status={info.modInstalled ? 'ok' : 'error'}
          description={info.modInstalled ? 'Знайдено в mods/' : 'Покладіть .jar в mods папку'}
        />
        <StatusCard
          icon={MemoryStick}
          title="Пам'ять"
          value={`${recMemoryGB}GB / ${memoryGB}GB`}
          status={info.availableMemory >= info.recommendedMemory ? 'ok' : 'warning'}
          description={info.availableMemory >= info.recommendedMemory ? 'Достатньо' : 'Рекомендується більше RAM'}
        />
      </div>

      {/* Launch button */}
      <div className="neon-card p-8 animate-scanline">
        <div className="max-w-2xl mx-auto text-center">
          <div className="relative mb-6">
            <div className="w-24 h-24 mx-auto rounded-2xl neon-glow flex items-center justify-center bg-gradient-to-br from-neon-primary/20 to-neon-purple/20 border border-neon-primary/30">
              <Play className="w-10 h-10 text-neon-primary ml-1" />
            </div>
            {progress && (
              <div className="absolute bottom-0 left-1/2 -translate-x-1/2 w-full max-w-xs">
                <div className="h-2 bg-neon-bg rounded-full overflow-hidden">
                  <div className="h-full bg-neon-primary rounded-full animate-pulse-slow" style={{ width: '100%' }} />
                </div>
                <p className="text-xs text-neon-muted mt-1 font-mono">{progress}</p>
              </div>
            )}
          </div>

          <Button
            size="lg"
            onClick={handleLaunch}
            disabled={!canLaunch || launching}
            loading={launching}
            className="w-full max-w-md mx-auto gap-3 text-lg px-10 py-4"
          >
            <Play className="w-6 h-6" />
            {launching ? 'Запуск...' : 'Запустити Minecraft'}
          </Button>

          {!canLaunch && (
            <p className="mt-4 text-sm text-neon-muted">
              {info.javaPath ? '' : '⚠ Встановіть Java 17+ '}
              {info.modInstalled ? '' : '⚠ Встановіть мод Vladik Visuals '}
            </p>
          )}

          <div className="mt-6 flex justify-center gap-3">
            <Button variant="ghost" size="sm" onClick={openModsFolder}>
              Відкрити mods/
            </Button>
            {!info.modInstalled && (
              <Button variant="primary" size="sm" onClick={downloadMod} loading={downloadingMod} className="gap-2">
                <Download className="w-4 h-4" />
                Завантажити мод
              </Button>
            )}
            <Button variant="ghost" size="sm" onClick={checkEnvironment}>
              <RefreshCw className="w-4 h-4" />
              Перевірити знову
            </Button>
          </div>
        </div>
      </div>

      {/* Quick actions */}
      <div className="neon-card p-6">
        <h3 className="font-semibold text-neon-text mb-4 flex items-center gap-2">
          <AlertTriangle className="w-5 h-5 text-neon-accent" />
          Швидкі дії
        </h3>
        <div className="grid grid-cols-2 md:grid-cols-4 gap-3">
          <QuickAction
            icon={HardDrive}
            label="Відкрити .minecraft"
            onClick={() => invoke('open_minecraft_dir')}
          />
          <QuickAction
            icon={Cpu}
            label="Відкрити mods/"
            onClick={openModsFolder}
          />
          <QuickAction
            icon={AlertTriangle}
            label="Перевірити Java"
            onClick={checkEnvironment}
          />
          <QuickAction
            icon={Play}
            label="Запустити vanilla"
            onClick={() => invoke('launch_vanilla')}
          />
        </div>
      </div>
    </div>
  );
}

function StatusCard({ icon: Icon, title, value, status, description }: {
  icon: React.ComponentType<{ className?: string }>;
  title: string;
  value: string;
  status: 'ok' | 'warning' | 'error';
  description: string;
}) {
  const colors = {
    ok: 'border-neon-primary/30 bg-neon-primary/10 text-neon-primary',
    warning: 'border-neon-accent/30 bg-neon-accent/10 text-neon-accent',
    error: 'border-neon-secondary/30 bg-neon-secondary/10 text-neon-secondary',
  };
  const icons = {
    ok: CheckCircle,
    warning: AlertTriangle,
    error: AlertTriangle,
  };
  const StatusIcon = icons[status];

  return (
    <div className={`neon-card p-5 ${colors[status]} border`}>
      <div className="flex items-start gap-3">
        <div className="w-10 h-10 rounded-xl flex items-center justify-center bg-current/20">
          <Icon className="w-5 h-5" />
        </div>
        <div className="flex-1 min-w-0">
          <p className="text-xs font-mono uppercase tracking-wider opacity-70">{title}</p>
          <p className="font-mono text-lg font-semibold mt-1">{value}</p>
          <p className="text-xs mt-1 opacity-80">{description}</p>
        </div>
        <StatusIcon className="w-5 h-5 mt-1 flex-shrink-0" />
      </div>
    </div>
  );
}

function QuickAction({ icon: Icon, label, onClick }: {
  icon: React.ComponentType<{ className?: string }>;
  label: string;
  onClick: () => void;
}) {
  return (
    <button
      onClick={onClick}
      className="neon-card p-4 text-center hover:border-neon-primary/30 transition-all duration-200 group"
    >
      <Icon className="w-6 h-6 text-neon-muted group-hover:text-neon-primary transition-colors mx-auto mb-2" />
      <p className="text-sm font-mono text-neon-text">{label}</p>
    </button>
  );
}