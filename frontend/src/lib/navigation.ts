import type { Role } from '@/types/session'

export const homePathFor = (role: Role) => (role === 'SUPER_ADMIN' ? '/admin/empresas' : '/')

/** Solo rutas internas: evita que `?redirect=` lleve a otro sitio. */
export const safeRedirect = (value: unknown): string | undefined =>
  typeof value === 'string' && /^\/(?![/\\])/.test(value) ? value : undefined
