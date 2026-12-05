import { Sun, Moon, Monitor } from "lucide-react";
import { useTheme } from "../../hooks/useTheme";
const themes = [
  { value: "light", label: "Light mode", icon: Sun },
  { value: "dark", label: "Dark mode", icon: Moon },
  { value: "system", label: "System theme", icon: Monitor },
] as const;
export function ThemeSwitcher() {
  const { theme, setTheme } = useTheme();
  return <div role="group" aria-label="Appearance" className="inline-flex items-center gap-1 rounded-lg border border-border bg-card p-1">
    {themes.map(({value, label, icon: Icon}) => <button key={value} type="button" title={label} aria-label={label} aria-pressed={theme === value} onClick={() => setTheme(value)} className={`flex size-8 items-center justify-center rounded-md transition-colors ${theme === value ? "bg-accent text-accent-foreground" : "text-muted-foreground hover:bg-muted"}`}><Icon size={16} strokeWidth={1.8}/></button>)}
  </div>;
}
