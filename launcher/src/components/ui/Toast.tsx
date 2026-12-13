import { createContext, useContext, useState, ReactNode, useCallback } from 'react';
import { X, CheckCircle, AlertCircle, Info } from 'lucide-react';

interface Toast {
  id: string;
  title: string;
  description?: string;
  variant: 'success' | 'error' | 'info';
  duration?: number;
}

interface ToastContextType {
  toast: (props: Omit<Toast, 'id'>) => void;
  dismiss: (id: string) => void;
}

const ToastContext = createContext<ToastContextType | null>(null);

export function ToastProvider({ children }: { children: ReactNode }) {
  const [toasts, setToasts] = useState<Toast[]>([]);

  const toast = useCallback((props: Omit<Toast, 'id'>) => {
    const id = Math.random().toString(36).slice(2);
    const newToast = { ...props, id };
    setToasts(prev => [...prev, newToast]);

    if (props.duration !== 0) {
      setTimeout(() => {
        setToasts(prev => prev.filter(t => t.id !== id));
      }, props.duration || 4000);
    }
  }, []);

  const dismiss = useCallback((id: string) => {
    setToasts(prev => prev.filter(t => t.id !== id));
  }, []);

  return (
    <ToastContext.Provider value={{ toast, dismiss }}>
      {children}
      <ToastContainer toasts={toasts} onDismiss={dismiss} />
    </ToastContext.Provider>
  );
}

export function useToast() {
  const context = useContext(ToastContext);
  if (!context) throw new Error('useToast must be used within ToastProvider');
  return context;
}

function ToastContainer({ toasts, onDismiss }: { toasts: Toast[]; onDismiss: (id: string) => void }) {
  const icons = {
    success: <CheckCircle className="w-5 h-5 text-neon-primary" />,
    error: <AlertCircle className="w-5 h-5 text-neon-secondary" />,
    info: <Info className="w-5 h-5 text-neon-accent" />,
  };

  return (
    <div className="fixed bottom-6 right-6 z-50 flex flex-col gap-3 pointer-events-none">
      {toasts.map(t => (
        <div
          key={t.id}
          className="pointer-events-auto neon-card border-l-4 animate-slide-in
            ${t.variant === 'success' ? 'border-neon-primary' : ''}
            ${t.variant === 'error' ? 'border-neon-secondary' : ''}
            ${t.variant === 'info' ? 'border-neon-accent' : ''}"
          style={{ minWidth: '300px', maxWidth: '420px' }}
        >
          <div className="p-4 flex items-start gap-3">
            <div className="flex-shrink-0 mt-0.5">{icons[t.variant]}</div>
            <div className="flex-1 min-w-0">
              <p className="font-medium text-neon-text">{t.title}</p>
              {t.description && (
                <p className="mt-1 text-sm text-neon-muted">{t.description}</p>
              )}
            </div>
            <button
              onClick={() => onDismiss(t.id)}
              className="flex-shrink-0 p-1 text-neon-muted hover:text-neon-text transition-colors"
              aria-label="Закрити"
            >
              <X className="w-4 h-4" />
            </button>
          </div>
        </div>
      ))}
    </div>
  );
}

// Auto-provide at root level
export function Toast() {
  return null; // ToastContainer is rendered in ToastProvider
}