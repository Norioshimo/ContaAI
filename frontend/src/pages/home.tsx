import { env } from '@/lib/env'

export default function HomePage() {
  return (
    <main className="flex min-h-screen flex-col items-center justify-center gap-2">
      <h1 className="text-4xl font-bold">{env.appName}</h1>
      <p className="text-muted-foreground">API: {env.apiUrl}</p>
    </main>
  )
}
