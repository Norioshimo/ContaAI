import type { Role } from '@/types/session'

export const ROLE_LABELS: Record<Role, string> = {
  SUPER_ADMIN: 'Super administrador',
  ADMIN: 'Administrador',
  MANAGER: 'Gestor',
  USER: 'Usuario',
}

export const USER_STATUS_LABELS = { ACTIVE: 'Activo', DISABLED: 'Deshabilitado' } as const
