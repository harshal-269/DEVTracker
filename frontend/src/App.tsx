
import {
  Code2,
  GitBranch,
  Database,
  Server,
  CheckCircle2,
} from 'lucide-react'

export default function App() {
  return (
    <main className="relative flex min-h-screen items-center justify-center overflow-hidden bg-[#09090b] px-6 text-white">

      <div className="pointer-events-none absolute h-96 w-96 rounded-full bg-violet-600/15 blur-[120px]" />

      <div className="relative w-full max-w-xl text-center">

        <Code2 className="mx-auto mb-6 h-16 w-16 text-violet-500" />

        <div className="mb-5 inline-flex rounded-full border border-zinc-800 bg-zinc-900 px-4 py-2 text-xs text-zinc-400">
          Development build · v0.1.0
        </div>

        <h1 className="text-5xl font-bold tracking-tight sm:text-7xl">
          Dev<span className="text-violet-500">Track</span>
        </h1>

        <p className="mt-4 text-lg text-zinc-400">
          Your Coding Journey, Unified.
        </p>

        <div className="mt-10 grid grid-cols-2 gap-3 sm:grid-cols-4">

          <div className="rounded-xl border border-zinc-800 bg-zinc-900 p-4">
            <Code2 className="mx-auto mb-3 text-sky-400" />
            <p className="text-sm">React</p>
          </div>

          <div className="rounded-xl border border-zinc-800 bg-zinc-900 p-4">
            <Server className="mx-auto mb-3 text-green-400" />
            <p className="text-sm">Spring Boot</p>
          </div>

          <div className="rounded-xl border border-zinc-800 bg-zinc-900 p-4">
            <Database className="mx-auto mb-3 text-indigo-400" />
            <p className="text-sm">TiDB</p>
          </div>

          <div className="rounded-xl border border-zinc-800 bg-zinc-900 p-4">
            <GitBranch className="mx-auto mb-3 text-white" />
            <p className="text-sm">GitHub</p>
          </div>

        </div>

        <div className="mt-10 inline-flex items-center gap-2 text-sm text-green-400">
          <CheckCircle2 className="h-4 w-4" />
          Frontend initialized successfully
        </div>

        <p className="mt-3 text-xs text-zinc-600">
          Phase 01 — Project Foundation
        </p>

      </div>
    </main>
  )
}
