import { RouterProvider } from '@tanstack/react-router'
import { FullScreenLoader } from '@/app/layouts/FullScreenLoader'
import { router } from '@/app/router'
import { useSessionStore } from '@/stores/session.store'

export function App() {
  const status = useSessionStore((state) => state.status)

  return status === 'unknown' ? <FullScreenLoader /> : <RouterProvider router={router} />
}
