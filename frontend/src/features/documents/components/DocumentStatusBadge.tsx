import { LoaderCircleIcon } from 'lucide-react'
import { Badge } from '@/components/ui/badge'
import { STATUS_LABELS } from '@/features/documents/components/format'
import type { DocumentStatus } from '@/features/documents/types/document.types'

const VARIANTS = {
  PENDING: 'secondary',
  PROCESSING: 'outline',
  COMPLETED: 'default',
  FAILED: 'destructive',
} as const

export function DocumentStatusBadge({ status }: { status: DocumentStatus }) {
  return (
    <Badge variant={VARIANTS[status]}>
      {status === 'PROCESSING' && <LoaderCircleIcon className="animate-spin" />}
      {STATUS_LABELS[status]}
    </Badge>
  )
}
