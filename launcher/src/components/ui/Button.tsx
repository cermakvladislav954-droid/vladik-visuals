import { forwardRef, ButtonHTMLAttributes } from 'react';
import { Loader2 } from 'lucide-react';

interface ButtonProps extends ButtonHTMLAttributes<HTMLButtonElement> {
  variant?: 'primary' | 'secondary' | 'ghost' | 'danger';
  size?: 'sm' | 'md' | 'lg';
  loading?: boolean;
}

export const Button = forwardRef<HTMLButtonElement, ButtonProps>(
  ({ children, variant = 'primary', size = 'md', loading, disabled, className = '', ...props }, ref) => {
    const baseStyles = 'inline-flex items-center justify-center font-mono font-medium transition-all duration-200 rounded-xl focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-neon-primary/50 disabled:opacity-50 disabled:cursor-not-allowed';

    const variants = {
      primary: 'bg-neon-primary/10 border border-neon-primary/30 text-neon-primary hover:bg-neon-primary/20 hover:border-neon-primary/60 hover:shadow-[0_0_20px_#00ffc840]',
      secondary: 'bg-neon-purple/10 border border-neon-purple/30 text-neon-purple hover:bg-neon-purple/20 hover:border-neon-purple/60 hover:shadow-[0_0_20px_#bc8cff40]',
      ghost: 'bg-transparent border border-neon-border/30 text-neon-text hover:bg-neon-primary/10 hover:border-neon-primary/30 hover:text-neon-primary',
      danger: 'bg-neon-secondary/10 border border-neon-secondary/30 text-neon-secondary hover:bg-neon-secondary/20 hover:border-neon-secondary/60 hover:shadow-[0_0_20px_#ff006e40]',
    };

    const sizes = {
      sm: 'px-4 py-2 text-xs gap-1.5',
      md: 'px-6 py-3 text-sm gap-2',
      lg: 'px-8 py-4 text-base gap-2.5',
    };

    return (
      <button
        ref={ref}
        className={`${baseStyles} ${variants[variant]} ${sizes[size]} ${className}`}
        disabled={disabled || loading}
        {...props}
      >
        {loading && <Loader2 className="w-4 h-4 animate-spin" />}
        {!loading && children}
      </button>
    );
  }
);

Button.displayName = 'Button';