import { useState, useEffect } from 'react';
import { invoke } from '@tauri-apps/api/core';
import { listen } from '@tauri-apps/api/event';
import { Button } from '@/components/ui/Button';
import { Input } from '@/components/ui/Input';
import { useToast } from '@/components/ui/Toast';
import {
  Cpu,
  FolderOpen,
  Shield,
  Palette,
  Save,
  Loader2,
  Download,
  CheckCircle,
  ArrowRight
} from 'lucide-react';

function ToggleSetting({ label, description, value, onChange }: {
  label: string;
  description: string;
  value: boolean;
  onChange: (v: boolean) => void;
}) {
  return (
    <label className="flex items-start gap-4 cursor-pointer group">
      <div className="relative">
        <input
          type="checkbox"
          checked={value}
          onChange={e => onChange(e.target.checked)}
          className="sr-only peer"
        />
        <div className="w-11 h-6 rounded-full border-2 transition-all duration-200
          peer-checked:bg-neon-primary peer-checked:border-neon-primary
          peer-focus-visible:ring-2 peer-focus-visible:ring-neon-primary/50
          bg-neon-bg border-neon-border/50">
          <div className="w-5 h-5 rounded-full bg-white transition-transform duration-200
            peer-checked:translate-x-5
            shadow-lg" />
        </div>
      </div>
      <div className="flex-1 mt-1">
        <p className="font-medium text-neon-text">{label}</p>
        <p className="text-xs text-neon-muted mt-0.5">{description}</p>
      </div>
    </label>
  );
}

interface SettingsData {
  javaPath: string;
  minecraftDir: string;
  memory: number;
  autoUpdate: boolean;
  closeOnLaunch: boolean;
  theme: 'dark' | 'light' | 'system';
  language: 'uk' | 'en';
  showConsole: boolean;
}

export function Settings() {
  const [settings, setSettings] = useState<SettingsData>({
    javaPath: '',
    minecraftDir: '',
    memory: 4096,
    autoUpdate: true,
    closeOnLaunch: false,
    theme: 'dark',
    language: 'uk',
    showConsole: false,
  });
  const [saving, setSaving] = useState(false);
  const [testingJava, setTestingJava] = useState(false);
  const [javaInfo, setJavaInfo] = useState<{ path: string; version: string; is_bundled: boolean } | null>(null);
  const [installingJava, setInstallingJava] = useState(false);
  const [javaProgress, setJavaProgress] = useState(0);
  const { toast } = useToast();

  useEffect(() => {
    loadSettings();
    loadJavaInfo();

    // Listen for Java install progress
    let unlisten: () => void;
    listen('java-install-progress', (event) => {
      setJavaProgress(event.payload as number);
    }).then(fn => { unlisten = fn; });

    return () => {
      if (unlisten) unlisten();
    };
  }, []);

  const loadSettings = async () => {
    try {
      const data = await invoke<SettingsData>('get_settings');
      setSettings(data);
    } catch (e) {
      console.error('Failed to load settings:', e);
    }
  };

  const loadJavaInfo = async () => {
    try {
      const info = await invoke<{ path: string; version: string; is_bundled: boolean } | null>('get_java_info');
      setJavaInfo(info);
    } catch (e) {
      console.error('Failed to get Java info:', e);
    }
  };

  const handleInstallJava = async () => {
    setInstallingJava(true);
    setJavaProgress(0);
    try {
      const info = await invoke<{ path: string; version: string; is_bundled: boolean }>('install_java_command');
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

  const handleSave = async () => {
    setSaving(true);
    try {
      await invoke('save_settings', { settings });
      toast({ title: 'Збережено', description: 'Налаштування застосовано', variant: 'success' });
    } catch (e) {
      toast({ title: 'Помилка', description: String(e), variant: 'error' });
    } finally {
      setSaving(false);
    }
  };

  const handleJavaSelect = async () => {
    try {
      const path = await invoke<string>('select_java_path');
      if (path) {
        setSettings(prev => ({ ...prev, javaPath: path }));
        testJavaPath(path);
      }
    } catch (e) {
      toast({ title: 'Помилка', description: 'Не вдалося вибрати Java', variant: 'error' });
    }
  };

  const handleDirSelect = async () => {
    try {
      const path = await invoke<string>('select_minecraft_dir');
      if (path) setSettings(prev => ({ ...prev, minecraftDir: path }));
    } catch (e) {
      toast({ title: 'Помилка', description: 'Не вдалося вибрати папку', variant: 'error' });
    }
  };

  const testJavaPath = async (path: string) => {
    setTestingJava(true);
    try {
      const version = await invoke<string>('test_java_version', { path });
      toast({ title: 'Java знайдена', description: `Версія: ${version}`, variant: 'success' });
    } catch (e) {
      toast({ title: 'Невалідна Java', description: String(e), variant: 'error' });
    } finally {
      setTestingJava(false);
    }
  };

  const resetToDefaults = async () => {
    try {
      await invoke('reset_settings');
      loadSettings();
      toast({ title: 'Скинуто', description: 'Налаштування повернуто за замовчуванням', variant: 'success' });
    } catch (e) {
      toast({ title: 'Помилка', description: String(e), variant: 'error' });
    }
  };

  const sections = [
    {
      id: 'java',
      title: 'Java Runtime',
      icon: Cpu,
      description: 'Java 21 для запуску Minecraft 1.21.11 (мод вимагає Java 21)',
      render: () => (
        <div className="space-y-4">
          {/* Current Java status */}
          <div className="neon-card p-4 border-neon-primary/30">
            <div className="flex items-center justify-between">
              <div className="flex items-center gap-3">
                <div className="w-10 h-10 rounded-xl bg-neon-primary/10 border border-neon-primary/20 flex items-center justify-center">
                  <Cpu className="w-5 h-5 text-neon-primary" />
                </div>
                <div>
                  <p className="font-semibold text-neon-text">Статус Java</p>
                  <p className="text-sm text-neon-muted">
                    {settings.javaPath
                      ? `Вказана вручну: ${settings.javaPath}`
                      : 'Авто-визначення (системна або вбудована)'}
                  </p>
                </div>
              </div>
              <div className="flex items-center gap-2">
                {javaInfo && (
                  <>
                    <span className="px-3 py-1 rounded-full text-xs font-mono bg-neon-primary/10 text-neon-primary border border-neon-primary/20 flex items-center gap-1">
                      <span className="w-2 h-2 rounded-full bg-neon-primary" />
                      {javaInfo.version}
                      {javaInfo.is_bundled && <span className="ml-1">(bundled)</span>}
                    </span>
                    {javaInfo.is_bundled && (
                      <span className="text-xs text-neon-muted">Вбудована Temurin JRE 21</span>
                    )}
                  </>
                )}
                {!javaInfo && settings.javaPath === '' && (
                  <span className="px-3 py-1 rounded-full text-xs font-mono bg-neon-secondary/10 text-neon-secondary border border-neon-secondary/20">
                    Java не знайдена
                  </span>
                )}
              </div>
            </div>
          </div>

          {/* Manual Java path */}
          <Input
            label="Шлях до java.exe (опціонально)"
            value={settings.javaPath}
            onChange={e => setSettings(prev => ({ ...prev, javaPath: e.target.value }))}
            placeholder="Авто-визначення або вкажіть вручну"
            icon={<Cpu className="w-4 h-4" />}
          />
          <div className="flex gap-3">
            <Button variant="secondary" onClick={handleJavaSelect} loading={testingJava}>
              <FolderOpen className="w-4 h-4" />
              Обрати java.exe
            </Button>
            <Button variant="ghost" onClick={() => settings.javaPath && testJavaPath(settings.javaPath)} loading={testingJava}>
              <Loader2 className="w-4 h-4" />
              Перевірити
            </Button>
          </div>

          {/* Auto-install Java 21 */}
          <div className="neon-card p-4 border-neon-accent/30">
            <div className="flex items-start gap-4">
              <div className="w-10 h-10 rounded-xl bg-neon-accent/10 border border-neon-accent/20 flex items-center justify-center flex-shrink-0">
                <Download className="w-5 h-5 text-neon-accent" />
              </div>
              <div className="flex-1">
                <p className="font-semibold text-neon-text">Автоматичне встановлення Java 21</p>
                <p className="text-sm text-neon-muted mt-1">
                  Якщо у системі немає Java 21+, лаунчер може завантажити та встановити Temurin JRE 21 від Adoptium.
                  Це рекомендований варіант для гри з модом Vladik Visuals.
                </p>
                <div className="flex gap-3 mt-4">
                  <Button
                    variant="primary"
                    onClick={handleInstallJava}
                    loading={installingJava}
                    disabled={javaInfo?.is_bundled}
                    className="gap-2"
                  >
                    <Download className="w-4 h-4" />
                    {installingJava
                      ? `Завантаження... ${javaProgress}%`
                      : javaInfo?.is_bundled
                        ? 'Вже встановлено'
                        : 'Завантажити та встановити Java 21'}
                  </Button>
                  {installingJava && javaProgress > 0 && (
                    <div className="flex-1 max-w-xs">
                      <div className="h-2 bg-neon-bg rounded-full overflow-hidden mt-2">
                        <div
                          className="h-full bg-neon-accent rounded-full transition-all duration-300"
                          style={{ width: `${javaProgress}%` }}
                        />
                      </div>
                      <p className="text-xs text-neon-muted mt-1 text-right font-mono">{javaProgress}%</p>
                    </div>
                  )}
                </div>
              </div>
            </div>
          </div>

          <p className="text-xs text-neon-muted">
            Потрібна Java 21 або новіша. Лаунчер спробує знайти її автоматично.
          </p>
        </div>
      ),
    },
    {
      id: 'minecraft',
      title: 'Minecraft',
      icon: FolderOpen,
      description: "Папка гри та виділення пам'яті",
      render: () => (
        <div className="space-y-4">
          <Input
            label="Папка .minecraft"
            value={settings.minecraftDir}
            onChange={e => setSettings(prev => ({ ...prev, minecraftDir: e.target.value }))}
            placeholder="Авто (%APPDATA%/.minecraft)"
            icon={<FolderOpen className="w-4 h-4" />}
          />
          <Button variant="secondary" onClick={handleDirSelect}>
            <FolderOpen className="w-4 h-4" />
            Обрати папку
          </Button>

          <div>
            <label className="block text-xs font-mono uppercase tracking-wider text-neon-muted mb-2">
              Виділити пам'яті (MB)
            </label>
            <div className="flex items-center gap-4">
              <input
                type="range"
                min="2048"
                max="16384"
                step="512"
                value={settings.memory}
                onChange={e => setSettings(prev => ({ ...prev, memory: parseInt(e.target.value) }))}
                className="flex-1 h-2 bg-neon-bg rounded-lg appearance-none accent-neon-primary"
              />
              <span className="font-mono text-neon-primary w-20 text-right">{settings.memory} MB</span>
            </div>
            <p className="text-xs text-neon-muted mt-1">
              Рекомендовано: 4096-8192 MB. Забагато може спричинити лаги.
            </p>
          </div>
        </div>
      ),
    },
    {
      id: 'behavior',
      title: 'Поведінка',
      icon: Shield,
      description: 'Як лаунчер поводиться при запуску та оновленні',
      render: () => (
        <div className="space-y-4">
          <ToggleSetting
            label="Автоматично перевіряти оновлення"
            description="Перевіряти наявність нової версії при запуску лаунчера"
            value={settings.autoUpdate}
            onChange={v => setSettings(prev => ({ ...prev, autoUpdate: v }))}
          />
          <ToggleSetting
            label="Закривати лаунчер після запуску"
            description="Ховати вікно лаунчера коли Minecraft стартує"
            value={settings.closeOnLaunch}
            onChange={v => setSettings(prev => ({ ...prev, closeOnLaunch: v }))}
          />
          <ToggleSetting
            label="Показувати консоль при запуску"
            description="Відкривати термінал з логами Minecraft (для дебагу)"
            value={settings.showConsole}
            onChange={v => setSettings(prev => ({ ...prev, showConsole: v }))}
          />
        </div>
      ),
    },
    {
      id: 'appearance',
      title: 'Вигляд',
      icon: Palette,
      description: 'Тема та мова інтерфейсу',
      render: () => (
        <div className="space-y-4">
          <div>
            <label className="block text-xs font-mono uppercase tracking-wider text-neon-muted mb-2">
              Тема
            </label>
            <select
              value={settings.theme}
              onChange={e => setSettings(prev => ({ ...prev, theme: e.target.value as any }))}
              className="input-neon w-full max-w-xs"
            >
              <option value="dark">Темна (неонова)</option>
              <option value="light">Світла</option>
              <option value="system">Системна</option>
            </select>
          </div>
          <div>
            <label className="block text-xs font-mono uppercase tracking-wider text-neon-muted mb-2">
              Мова
            </label>
            <select
              value={settings.language}
              onChange={e => setSettings(prev => ({ ...prev, language: e.target.value as any }))}
              className="input-neon w-full max-w-xs"
            >
              <option value="uk">Українська</option>
              <option value="en">English</option>
            </select>
          </div>
        </div>
      ),
    },
  ];

  return (
    <div className="space-y-6 max-w-3xl">
      <div className="flex items-center justify-between">
        <h2 className="text-xl font-bold text-gradient flex items-center gap-2">
          <Shield className="w-6 h-6" />
          Налаштування лаунчера
        </h2>
        <div className="flex gap-2">
          <Button variant="ghost" size="sm" onClick={resetToDefaults}>
            Скинути
          </Button>
          <Button onClick={handleSave} loading={saving}>
            <Save className="w-4 h-4" />
            Зберегти
          </Button>
        </div>
      </div>

      <div className="space-y-6">
        {sections.map(section => (
          <section key={section.id} className="neon-card p-6">
            <div className="flex items-start gap-4 mb-6">
              <div className="w-12 h-12 rounded-xl bg-neon-primary/10 border border-neon-primary/20 flex items-center justify-center flex-shrink-0">
                <section.icon className="w-6 h-6 text-neon-primary" />
              </div>
              <div>
                <h3 className="text-lg font-semibold text-neon-text">{section.title}</h3>
                <p className="text-sm text-neon-muted mt-1">{section.description}</p>
              </div>
            </div>
            {section.render()}
          </section>
        ))}
      </div>

      {/* Danger zone */}
      <section className="neon-card p-6 border-neon-secondary/30">
        <div className="flex items-start gap-4 mb-4">
          <div className="w-12 h-12 rounded-xl bg-neon-secondary/10 border border-neon-secondary/20 flex items-center justify-center flex-shrink-0">
            <Shield className="w-6 h-6 text-neon-secondary" />
          </div>
          <div>
            <h3 className="text-lg font-semibold text-neon-text">Небезпечна зона</h3>
            <p className="text-sm text-neon-muted mt-1">Дії, які неможливо скасувати</p>
          </div>
        </div>
        <div className="flex flex-wrap gap-3">
          <Button variant="danger" onClick={() => invoke('clear_alts')}>
            Очистити всі ніки
          </Button>
          <Button variant="danger" onClick={() => invoke('clear_cache')}>
            Очистити кеш лаунчера
          </Button>
          <Button variant="danger" onClick={resetToDefaults}>
            Повний сброс налаштувань
          </Button>
        </div>
      </section>
    </div>
  );
}