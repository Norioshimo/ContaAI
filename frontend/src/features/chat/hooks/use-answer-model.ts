import { useQuery } from '@tanstack/react-query'
import { useState } from 'react'
import { conversationService } from '@/features/chat/services/conversation.service'
import type { AnswerModelId } from '@/features/chat/types/chat.types'

const STORAGE_KEY = 'contaai.answer-model'

/** Modelo elegido para preguntar; la elección se recuerda en este navegador. */
export function useAnswerModel() {
  const { data: options = [] } = useQuery({
    queryKey: ['answer-models'],
    queryFn: conversationService.getAnswerModels,
    staleTime: Infinity,
  })
  const [stored, setStored] = useState(() => localStorage.getItem(STORAGE_KEY))

  const selected = (
    options.find((option) => option.id === stored) ?? options.find((option) => option.isDefault)
  )?.id

  const select = (model: AnswerModelId) => {
    localStorage.setItem(STORAGE_KEY, model)
    setStored(model)
  }

  return { options, selected, select }
}
