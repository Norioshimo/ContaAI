import type { DocumentStatus } from '@/features/documents/types/document.types'

export const STATUS_LABELS: Record<DocumentStatus, string> = {
  PENDING: 'Pendiente',
  PROCESSING: 'Procesando',
  COMPLETED: 'Procesado',
  FAILED: 'Error',
}

const decimal = new Intl.NumberFormat('es', { maximumFractionDigits: 1 })
const dateTime = new Intl.DateTimeFormat('es', { dateStyle: 'medium', timeStyle: 'short' })

export function formatFileSize(bytes: number) {
  if (bytes < 1024) return `${bytes} B`
  if (bytes < 1024 * 1024) return `${decimal.format(bytes / 1024)} KB`
  return `${decimal.format(bytes / (1024 * 1024))} MB`
}

export const formatDateTime = (iso: string) => dateTime.format(new Date(iso))
