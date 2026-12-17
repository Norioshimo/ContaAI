import { LoaderCircleIcon } from 'lucide-react'
import { Badge } from '@/components/ui/badge'
import { Tooltip, TooltipContent, TooltipTrigger } from '@/components/ui/tooltip'
import { DOCUMENT_STATUS_HINTS, DOCUMENT_STATUS_LABELS } from '@/lib/labels'
import type { DocumentStatus } from '@/types/document-status'

const VARIANTS = {
  PENDING: 'secondary',
  PROCESSING: 'outline',
  COMPLETED: 'default',
  FAILED: 'destructive',
} as const

export function DocumentStatusBadge({ status }: { status: DocumentStatus }) {
  return (
    <Tooltip>
      <TooltipTrigger asChild>
        <Badge variant={VARIANTS[status]} tabIndex={0}>
          {status === 'PROCESSING' && <LoaderCircleIcon className="animate-spin" />}
          {DOCUMENT_STATUS_LABELS[status]}
        </Badge>
      </TooltipTrigger>
      <TooltipContent>{DOCUMENT_STATUS_HINTS[status]}</TooltipContent>
    </Tooltip>
  )
}
