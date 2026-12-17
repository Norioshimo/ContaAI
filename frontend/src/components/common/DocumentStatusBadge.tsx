import { LoaderCircleIcon } from 'lucide-react'
import { Badge } from '@/components/ui/badge'
import { DOCUMENT_STATUS_LABELS } from '@/lib/labels'
import type { DocumentStatus } from '@/types/document-status'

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
      {DOCUMENT_STATUS_LABELS[status]}
    </Badge>
  )
}
