import {
  Select,
  SelectContent,
  SelectItem,
  SelectTrigger,
  SelectValue,
} from '@/components/ui/select'
import type { useAnswerModel } from '@/features/chat/hooks/use-answer-model'
import type { AnswerModelId } from '@/features/chat/types/chat.types'

const LABELS: Record<AnswerModelId, string> = { FAST: 'Rápido', ADVANCED: 'Avanzado' }

export function ModelSelect({ options, selected, select }: ReturnType<typeof useAnswerModel>) {
  if (!selected) return null

  return (
    <Select value={selected} onValueChange={(value) => select(value as AnswerModelId)}>
      <SelectTrigger size="sm" aria-label="Modelo del asistente">
        <SelectValue />
      </SelectTrigger>
      <SelectContent>
        {options.map((option) => (
          <SelectItem key={option.id} value={option.id} title={option.name}>
            {LABELS[option.id]}
          </SelectItem>
        ))}
      </SelectContent>
    </Select>
  )
}
