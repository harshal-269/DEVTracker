import type { ButtonHTMLAttributes } from 'react';
import { LoaderCircle } from 'lucide-react';
export interface ButtonProps extends ButtonHTMLAttributes<HTMLButtonElement> { variant?: 'primary' | 'secondary' | 'ghost' | 'destructive'; loading?: boolean; }
export function Button({variant='primary', loading=false, disabled, className='', children, type='button', ...props}: ButtonProps) {
 const styles = {primary:'bg-primary text-primary-foreground hover:opacity-90',secondary:'border border-border bg-card hover:bg-muted',ghost:'hover:bg-muted',destructive:'bg-destructive text-white dark:text-slate-900'};
 return <button {...props} type={type} disabled={disabled || loading} aria-busy={loading} className={`inline-flex min-h-10 items-center justify-center gap-2 rounded-md px-4 py-2 font-medium transition-colors disabled:opacity-50 ${styles[variant]} ${className}`}>{loading && <LoaderCircle className="size-4 animate-spin" aria-hidden="true"/>}{children}</button>;
}
