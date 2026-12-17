import { redirect } from '@tanstack/react-router'
import { homePathFor } from '@/lib/navigation'
import { useSessionStore } from '@/stores/session.store'
import type { Role } from '@/types/session'

// Se usan en `beforeLoad`: corren antes de pintar, así no hay parpadeo de contenido no autorizado.

export function requireAnonymous() {
  const { user } = useSessionStore.getState()
  if (!user) return

  throw redirect({ to: user.mustChangePassword ? '/cambiar-clave' : homePathFor(user.role) })
}

export function requireSession(href: string) {
  const { user } = useSessionStore.getState()
  if (!user) throw redirect({ to: '/login', search: { redirect: href } })

  return user
}

export function requirePasswordUpToDate(href: string) {
  if (requireSession(href).mustChangePassword) throw redirect({ to: '/cambiar-clave' })
}

export function requireRole(href: string, roles: Role[]) {
  const { role } = requireSession(href)
  if (!roles.includes(role)) throw redirect({ to: homePathFor(role) })
}
