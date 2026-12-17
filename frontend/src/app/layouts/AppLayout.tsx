import { Outlet } from '@tanstack/react-router'
import { Suspense } from 'react'
import { Skeleton } from '@/components/ui/skeleton'
import { env } from '@/lib/env'
import { Sidebar } from '@/app/layouts/Sidebar'
import { UserMenu } from '@/app/layouts/UserMenu'

export function AppLayout() {
  return (
    <div className="flex min-h-screen flex-col md:flex-row">
      <aside className="flex flex-col gap-3 border-b bg-sidebar p-3 text-sidebar-foreground md:sticky md:top-0 md:h-screen md:w-60 md:shrink-0 md:border-r md:border-b-0">
        <p className="px-3 text-lg font-semibold">{env.appName}</p>
        <Sidebar />
        <div className="grid md:mt-auto">
          <UserMenu />
        </div>
      </aside>
      <main className="flex min-w-0 flex-1 flex-col gap-4 p-4 md:p-6">
        <Suspense fallback={<Skeleton className="h-64 w-full" />}>
          <Outlet />
        </Suspense>
      </main>
    </div>
  )
}
