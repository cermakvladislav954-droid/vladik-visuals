import { useState, useEffect } from 'react';
import { invoke } from '@tauri-apps/api/core';
import { Button } from '@/components/ui/Button';
import { Input } from '@/components/ui/Input';
import { useToast } from '@/components/ui/Toast';
import { Plus, Trash2, Check, User, Edit2, Copy, X } from 'lucide-react';

interface Alt {
  name: string;
  active: boolean;
}

export function AltManager({ onNickChange }: { onNickChange?: () => void }) {
  const [alts, setAlts] = useState<Alt[]>([]);
  const [activeAlt, setActiveAlt] = useState<string>('');
  const [newNick, setNewNick] = useState('');
  const [editingId, setEditingId] = useState<string | null>(null);
  const [editValue, setEditValue] = useState('');
  const [loading, setLoading] = useState(false);
  const { toast } = useToast();

  const loadAlts = async () => {
    try {
      const data = await invoke<{ alts: string[]; active: string }>('get_alts');
      setAlts(data.alts.map(name => ({ name, active: name === data.active })));
      setActiveAlt(data.active);
    } catch (e) {
      toast({ title: 'Помилка', description: 'Не вдалося завантажити акаунти', variant: 'error' });
    }
  };

  useEffect(() => { loadAlts(); }, []);

  const validateNick = (nick: string): string | null => {
    const cleaned = nick.trim().replace(/[^A-Za-z0-9_]/g, '').substring(0, 16);
    if (cleaned.length < 3) return 'Мінімум 3 символи (A-Z, 0-9, _)';
    if (!/^[A-Za-z0-9_]{3,16}$/.test(cleaned)) return 'Тільки англійські літери, цифри та _';
    return null;
  };

  const handleAdd = async () => {
    const error = validateNick(newNick);
    if (error) return toast({ title: 'Невірний нік', description: error, variant: 'error' });

    const cleaned = newNick.trim().replace(/[^A-Za-z0-9_]/g, '').substring(0, 16);
    if (alts.some(a => a.name.toLowerCase() === cleaned.toLowerCase())) {
      return toast({ title: 'Уже існує', description: 'Цей нік вже в списку', variant: 'error' });
    }

    setLoading(true);
    try {
      await invoke('add_alt', { name: cleaned });
      setNewNick('');
      loadAlts();
      onNickChange?.();
      toast({ title: 'Додано', description: `Нік ${cleaned} додано до списку`, variant: 'success' });
    } catch (e) {
      toast({ title: 'Помилка', description: String(e), variant: 'error' });
    } finally {
      setLoading(false);
    }
  };

  const handleActivate = async (name: string) => {
    setLoading(true);
    try {
      await invoke('activate_alt', { name });
      loadAlts();
      onNickChange?.();
      toast({ title: 'Активовано', description: `Тепер граєш за ${name}`, variant: 'success' });
    } catch (e) {
      toast({ title: 'Помилка', description: String(e), variant: 'error' });
    } finally {
      setLoading(false);
    }
  };

  const handleRemove = async (name: string) => {
    if (name === activeAlt) return toast({ title: 'Не можна видалити', description: 'Спочатку оберіть інший активний нік', variant: 'error' });
    setLoading(true);
    try {
      await invoke('remove_alt', { name });
      loadAlts();
      toast({ title: 'Видалено', description: `Нік ${name} видалений`, variant: 'success' });
    } catch (e) {
      toast({ title: 'Помилка', description: String(e), variant: 'error' });
    } finally {
      setLoading(false);
    }
  };

  const handleEditStart = (name: string) => {
    setEditingId(name);
    setEditValue(name);
  };

  const handleEditSave = async (oldName: string) => {
    const error = validateNick(editValue);
    if (error) return toast({ title: 'Невірний нік', description: error, variant: 'error' });

    const cleaned = editValue.trim().replace(/[^A-Za-z0-9_]/g, '').substring(0, 16);
    if (alts.some(a => a.name.toLowerCase() === cleaned.toLowerCase() && a.name !== oldName)) {
      return toast({ title: 'Уже існує', description: 'Цей нік вже в списку', variant: 'error' });
    }

    setLoading(true);
    try {
      await invoke('rename_alt', { oldName, newName: cleaned });
      setEditingId(null);
      loadAlts();
      toast({ title: 'Перейменовано', description: `${oldName} → ${cleaned}`, variant: 'success' });
    } catch (e) {
      toast({ title: 'Помилка', description: String(e), variant: 'error' });
    } finally {
      setLoading(false);
    }
  };

  const copyNick = (name: string) => {
    navigator.clipboard.writeText(name);
    toast({ title: 'Скопійовано', description: `${name} у буфер обміну`, variant: 'info' });
  };

  return (
    <div className="space-y-6">
      {/* Add new alt */}
      <div className="neon-card p-6 animate-scanline">
        <h2 className="text-lg font-semibold text-neon-text mb-4 flex items-center gap-2">
          <User className="w-5 h-5 text-neon-primary" />
          Додати новий нік
        </h2>
        <div className="flex flex-col sm:flex-row gap-3 max-w-md">
          <Input
            value={newNick}
            onChange={e => setNewNick(e.target.value)}
            onKeyDown={e => e.key === 'Enter' && handleAdd()}
            placeholder="Введіть нік (3-16 символів, A-Z, 0-9, _)"
            icon={<User className="w-4 h-4" />}
            maxLength={16}
          />
          <Button onClick={handleAdd} loading={loading} className="whitespace-nowrap">
            <Plus className="w-4 h-4" />
            Додати
          </Button>
        </div>
        <p className="mt-3 text-xs text-neon-muted font-mono">
          Нік синхронізується з модом Vladik Visuals (alts.json)
        </p>
      </div>

      {/* Alts list */}
      <div>
        <div className="flex items-center justify-between mb-4">
          <h2 className="text-lg font-semibold text-neon-text flex items-center gap-2">
            <User className="w-5 h-5 text-neon-purple" />
            Збережені ніки ({alts.length})
          </h2>
          {alts.length === 0 && (
            <span className="text-xs text-neon-muted">Список порожній — додай перший нік вище</span>
          )}
        </div>

        <div className="space-y-3 max-h-96 overflow-y-auto pr-1">
          {alts.length === 0 ? (
            <div className="neon-card p-8 text-center animate-float">
              <User className="w-12 h-12 text-neon-border mx-auto mb-4" />
              <p className="text-neon-muted">Ще немає збережених ніків</p>
              <p className="text-xs text-neon-muted mt-1">Додай нік вище, щоб почати</p>
            </div>
          ) : (
            alts.map(alt => (
              <div key={alt.name} className="alt-item">
                <div className="flex items-center gap-4 flex-1 min-w-0">
                  <div className={`w-10 h-10 rounded-xl flex items-center justify-center font-mono font-bold text-sm ${
                    alt.active
                      ? 'bg-neon-primary/20 text-neon-primary border border-neon-primary/30'
                      : 'bg-neon-border/30 text-neon-muted'
                  }`}>
                    {alt.name.charAt(0).toUpperCase()}
                  </div>
                  <div className="min-w-0">
                    <div className="flex items-center gap-2">
                      <span className="font-mono text-base truncate">{alt.name}</span>
                      {alt.active && (
                        <span className="version-badge">Активний</span>
                      )}
                    </div>
                    <p className="text-xs text-neon-muted font-mono mt-0.5">
                      {alt.active
                        ? 'Цей нік буде використано при запуску'
                        : 'Натисни, щоб зробити активним'}
                    </p>
                  </div>
                </div>
                <div className="flex items-center gap-2">
                  {!alt.active && (
                    <Button
                      variant="primary"
                      size="sm"
                      onClick={() => handleActivate(alt.name)}
                      loading={loading}
                    >
                      <Check className="w-3 h-3" />
                      Вибрати
                    </Button>
                  )}
                  <Button
                    variant="ghost"
                    size="sm"
                    onClick={() => handleEditStart(alt.name)}
                    className="p-2"
                  >
                    <Edit2 className="w-4 h-4" />
                  </Button>
                  <Button
                    variant="ghost"
                    size="sm"
                    onClick={() => copyNick(alt.name)}
                    className="p-2"
                  >
                    <Copy className="w-4 h-4" />
                  </Button>
                  <Button
                    variant="danger"
                    size="sm"
                    onClick={() => handleRemove(alt.name)}
                    className="p-2"
                  >
                    <Trash2 className="w-4 h-4" />
                  </Button>
                </div>
              </div>
            ))
          )}
        </div>
      </div>

      {/* Inline edit form */}
      {editingId && (
        <div className="neon-card p-4 border-neon-primary/30 animate-slide-in">
          <div className="flex gap-3 max-w-md">
            <Input
              value={editValue}
              onChange={e => setEditValue(e.target.value)}
              onKeyDown={e => e.key === 'Enter' && handleEditSave(editingId!)}
              placeholder="Новий нік"
              icon={<User className="w-4 h-4" />}
              maxLength={16}
              autoFocus
            />
            <Button onClick={() => handleEditSave(editingId!)} size="sm">
              <Check className="w-4 h-4" />
            </Button>
            <Button variant="ghost" size="sm" onClick={() => setEditingId(null)}>
              <X className="w-4 h-4" />
            </Button>
          </div>
        </div>
      )}
    </div>
  );
}