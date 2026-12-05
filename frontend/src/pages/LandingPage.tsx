import { ArrowRight, Code2, GitBranch, Target, BarChart3, ListChecks, FolderKanban, CalendarDays, Menu, X, CheckCircle2 } from 'lucide-react';
import { useState } from 'react';
import { Link } from 'react-router-dom';
import { ThemeSwitcher } from '../components/ui/ThemeSwitcher';

const features = [
  {icon: GitBranch, title: 'GitHub activity', description: 'Understand your repository activity and contribution trends in one place.'},
  {icon: Code2, title: 'LeetCode progress', description: 'Follow your problem-solving journey and difficulty breakdown.'},
  {icon: ListChecks, title: 'DSA roadmap', description: 'Organize topics and track your learning milestones.'},
  {icon: FolderKanban, title: 'Project workspace', description: 'Keep your projects, tasks and next steps organized.'},
  {icon: Target, title: 'Personal goals', description: 'Set meaningful coding goals and monitor your progress.'},
  {icon: BarChart3, title: 'Developer insights', description: 'Explore activity trends and build a clearer picture of your learning.'},
];
const primary = 'inline-flex min-h-11 items-center justify-center gap-2 rounded-lg bg-primary px-5 py-3 font-semibold text-primary-foreground hover:opacity-90';
const secondary = 'inline-flex min-h-11 items-center justify-center gap-2 rounded-lg border border-border bg-card px-5 py-3 font-semibold hover:bg-muted';

function Brand() {
  return <Link to="/" className="inline-flex items-center gap-2 font-semibold text-lg"><span className="grid size-9 place-items-center rounded-lg bg-primary text-primary-foreground"><Code2 size={21}/></span>DEVTracker</Link>;
}
function DashboardPreview() {
  return <div className="surface-panel overflow-hidden shadow-panel" aria-label="Illustrative dashboard with sample data">
    <div className="flex items-center justify-between border-b px-5 py-3"><span className="font-semibold">Overview</span><span className="rounded-md bg-muted px-2 py-1 text-xs text-muted-foreground">Sample data</span></div>
    <div className="p-4 sm:p-6"><div className="flex items-center gap-2 text-xs text-muted-foreground"><CalendarDays size={15}/> This week · illustrative</div><h2 className="mt-2 text-xl">Your coding activity</h2>
    <div className="mt-5 grid grid-cols-3 gap-2 sm:gap-3">{[['Commits','24'],['Problems','18'],['Goals','3 / 5']].map(([label,value])=><div key={label} className="rounded-lg border bg-background p-3"><p className="text-xs text-muted-foreground">{label}</p><p className="mt-1 text-xl font-semibold sm:text-2xl">{value}</p></div>)}</div>
    <div className="mt-4 rounded-lg border p-4"><p className="font-medium">Weekly activity</p><div className="mt-4 flex h-32 items-end gap-3" aria-hidden="true">{[35,65,45,85,60,95,72].map((v,i)=><div key={i} className="flex h-full flex-1 flex-col justify-end gap-2 text-center"><div className="rounded-t-md bg-primary/75" style={{height:`${v}%`}}/><span className="text-xs text-muted-foreground">{'MTWTFSS'[i]}</span></div>)}</div></div>
    <div className="mt-4 flex items-center gap-3 rounded-lg border p-3"><CheckCircle2 className="text-success" size={20}/><div><p className="font-medium">Arrays & strings</p><p className="text-xs text-muted-foreground">Example roadmap milestone</p></div></div></div></div>;
}
export default function LandingPage() {
  const [open,setOpen] = useState(false);
  return <div className="min-h-screen bg-background text-foreground">
    <a href="#main" className="sr-only focus:not-sr-only">Skip to content</a>
    <header className="border-b bg-card"><div className="page-container flex min-h-16 items-center justify-between gap-4"><Brand/><nav aria-label="Main navigation" className="hidden items-center gap-6 md:flex"><a href="#features">Features</a><a href="#workflow">How it works</a></nav><div className="hidden items-center gap-3 md:flex"><ThemeSwitcher/><Link to="/login" className="font-medium">Sign in</Link><Link to="/register" className={primary}>Get started</Link></div><button type="button" className="rounded-md border p-2 md:hidden" aria-label={open?'Close menu':'Open menu'} aria-expanded={open} aria-controls="mobile-nav" onClick={()=>setOpen(!open)}>{open?<X/>:<Menu/>}</button></div>
    {open&&<nav id="mobile-nav" aria-label="Mobile navigation" className="page-container flex flex-col gap-4 border-t py-4 md:hidden"><a href="#features" onClick={()=>setOpen(false)}>Features</a><a href="#workflow" onClick={()=>setOpen(false)}>How it works</a><Link to="/login">Sign in</Link><Link to="/register" className={primary}>Get started</Link><div><ThemeSwitcher/></div></nav>}</header>
    <main id="main"><section className="page-container grid items-center gap-12 py-16 lg:grid-cols-2 lg:py-24"><div><span className="inline-flex items-center gap-2 rounded-full border border-border bg-card px-3 py-1 text-xs font-medium text-muted-foreground"><Code2 size={14}/> Your developer workspace</span><h1 className="mt-6 text-4xl font-semibold tracking-tight sm:text-5xl lg:text-6xl">Build better habits.<br/><span className="text-primary">Track your growth.</span></h1><p className="mt-5 max-w-xl text-lg text-muted-foreground">Bring coding activity, learning roadmaps, projects and goals together in one focused workspace.</p><div className="mt-8 flex flex-wrap gap-3"><Link to="/register" className={primary}>Get started <ArrowRight size={18}/></Link><a href="#features" className={secondary}>Explore features</a></div><p className="mt-4 text-sm text-muted-foreground">Currently in development · dashboard preview uses sample data.</p></div><DashboardPreview/></section>
    <section id="features" className="scroll-mt-6 border-y bg-card"><div className="page-container py-16"><p className="font-medium text-primary">The workspace</p><h2 className="mt-2 text-3xl">Everything in one place</h2><p className="mt-3 text-muted-foreground">Planned tools for your everyday developer journey.</p><div className="mt-8 grid gap-4 sm:grid-cols-2 lg:grid-cols-3">{features.map(({icon:Icon,title,description})=><article key={title} className="surface-panel p-6"><span className="inline-flex rounded-lg bg-accent p-3 text-accent-foreground"><Icon size={22}/></span><h3 className="mt-4 text-lg">{title}</h3><p className="mt-2 text-muted-foreground">{description}</p></article>)}</div></div></section>
    <section id="workflow" className="page-container scroll-mt-6 py-16"><h2 className="text-3xl">A simple way to get organized</h2><div className="mt-8 grid gap-6 md:grid-cols-3">{[['01','Create your profile','Set up your developer workspace.'],['02','Connect your activity','Link supported coding accounts when integrations become available.'],['03','Track your progress','Use your roadmap, projects and goals to guide your next steps.']].map(([n,title,desc])=><article key={n} className="border-t pt-5"><span className="font-mono text-primary">{n}</span><h3 className="mt-3 text-lg">{title}</h3><p className="mt-2 text-muted-foreground">{desc}</p></article>)}</div></section>
    <section className="page-container pb-16"><div className="surface-panel flex flex-col items-start justify-between gap-5 p-8 md:flex-row md:items-center"><div><h2 className="text-2xl">Make your next step count.</h2><p className="mt-2 text-muted-foreground">Start building your developer workspace.</p></div><Link to="/register" className={primary}>Get started <ArrowRight size={18}/></Link></div></section></main>
    <footer className="border-t bg-card"><div className="page-container flex flex-wrap items-center justify-between gap-5 py-6"><Brand/><span className="text-sm text-muted-foreground">Track. Learn. Grow.</span><Link to="/login" className="text-sm">Sign in</Link></div></footer></div>;
}
