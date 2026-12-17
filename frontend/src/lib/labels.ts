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

export const DOCUMENT_STATUS_HINTS: Record<DocumentStatus, string> = {
  PENDING: 'En cola. El procesamiento empieza solo, no hace falta hacer nada.',
  PROCESSING:
    'Se está extrayendo e indexando el texto para el asistente. Es automático y el estado se actualiza solo.',
  COMPLETED: 'Listo. El asistente ya puede usar este documento en sus respuestas.',
  FAILED:
    'No se pudo procesar. El motivo está en el detalle del documento; un administrador o gestor puede reprocesarlo.',
}
