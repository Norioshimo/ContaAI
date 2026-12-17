import type { DocumentStatus } from '@/types/document-status'
import type { Role } from '@/types/session'

export const ROLE_LABELS: Record<Role, string> = {
  SUPER_ADMIN: 'Super administrador',
  ADMIN: 'Administrador',
  MANAGER: 'Gestor',
  USER: 'Usuario',
}

export const USER_STATUS_LABELS = { ACTIVE: 'Activo', DISABLED: 'Deshabilitado' } as const

export const DOCUMENT_STATUS_LABELS: Record<DocumentStatus, string> = {
  PENDING: 'Pendiente',
  PROCESSING: 'Procesando',
  COMPLETED: 'Procesado',
  FAILED: 'Error',
}
