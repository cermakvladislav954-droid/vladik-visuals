import { useState, useEffect } from 'react';
import { invoke } from '@tauri-apps/api/core';
import { Loader2 } from 'lucide-react';

export function VersionInfo({ version }: { version: string }) {
  const [latestVersion, setLatestVersion] = useState<string | null>(null);
  const [checking, setChecking] = useState(false);

  const checkLatest = async () => {
    setChecking(true);
    try {
      const version = await invoke<string>('get_latest_version');
      setLatestVersion(version);
    } catch (e) {
      console.error('Failed to check latest version:', e);
    } finally {
      setChecking(false);
    }
  };

  useEffect(() => {
    checkLatest();
  }, []);

  const isNewer = latestVersion && compareVersions(latestVersion, version) > 0;

  return (
    <div className="flex items-center gap-3">
      <span className="version-badge">
        v{version}
        {isNewer && <span className="ml-1.5 text-xs animate-pulse">🆕</span>}
      </span>
      {isNewer && (
        <span className="text-xs text-neon-accent font-mono">
          → {latestVersion}
        </span>
      )}
      <button
        onClick={checkLatest}
        disabled={checking}
        className="p-1.5 rounded-lg text-neon-muted hover:text-neon-primary hover:bg-neon-primary/10 transition-colors"
        title="Перевірити оновлення"
      >
        <Loader2 className={`w-4 h-4 ${checking ? 'animate-spin' : ''}`} />
      </button>
    </div>
  );
}

function compareVersions(a: string, b: string): number {
  const pa = a.split('.').map(Number);
  const pb = b.split('.').map(Number);
  for (let i = 0; i < Math.max(pa.length, pb.length); i++) {
    const na = pa[i] || 0;
    const nb = pb[i] || 0;
    if (na > nb) return 1;
    if (na < nb) return -1;
  }
  return 0;
}