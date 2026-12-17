import {
  keepPreviousData,
  useMutation,
  useMutationState,
  useQuery,
  useQueryClient,
} from '@tanstack/react-query'
import { conversationService } from '@/features/chat/services/conversation.service'
import type { ChatMessage, ConversationDetail } from '@/features/chat/types/chat.types'

export const conversationKeys = {
  all: ['conversations'] as const,
  list: (page: number) => [...conversationKeys.all, 'list', page] as const,
  detail: (id: string) => [...conversationKeys.all, id] as const,
}

const SEND_KEY = ['send-message']

export const useConversations = (page: number) =>
  useQuery({
    queryKey: conversationKeys.list(page),
    queryFn: () => conversationService.getConversations(page),
    placeholderData: keepPreviousData,
  })

/** `paused` evita que un refetch pise el mensaje optimista mientras el asistente responde. */
export const useConversation = (id: string | undefined, paused: boolean) =>
  useQuery({
    queryKey: conversationKeys.detail(id ?? ''),
    queryFn: () => conversationService.getConversation(id!),
    enabled: !!id && !paused,
  })

/** Sale de la caché de mutaciones: sigue valiendo si se cambia de conversación y se vuelve. */
export function useIsSending(id: string | undefined) {
  const sending = useMutationState({
    filters: { mutationKey: SEND_KEY, status: 'pending' },
    select: (mutation) => (mutation.state.variables as { id: string }).id,
  })
  return !!id && sending.includes(id)
}

export function useCreateConversation() {
  const queryClient = useQueryClient()

  return useMutation({
    mutationFn: conversationService.createConversation,
    onSuccess: () => queryClient.invalidateQueries({ queryKey: conversationKeys.all }),
  })
}

export function useSendMessage() {
  const queryClient = useQueryClient()

  const updateMessages = (id: string, update: (messages: ChatMessage[]) => ChatMessage[]) =>
    queryClient.setQueryData<ConversationDetail>(conversationKeys.detail(id), (detail) => ({
      id,
      title: detail?.title ?? null,
      messages: update(detail?.messages ?? []),
    }))

  return useMutation({
    mutationKey: SEND_KEY,
    mutationFn: conversationService.sendMessage,
    onMutate: async ({ id, question }) => {
      await queryClient.cancelQueries({ queryKey: conversationKeys.detail(id) })
      const temporaryId = `temp-${crypto.randomUUID()}`
      updateMessages(id, (messages) => [
        ...messages,
        {
          id: temporaryId,
          role: 'USER',
          content: question,
          grounded: null,
          createdAt: new Date().toISOString(),
          sources: [],
        },
      ])
      return { temporaryId }
    },
    onSuccess: (reply, { id }) => {
      updateMessages(id, (messages) => [...messages, reply])
      // Cubre el detalle (se vuelve a pedir al terminar el envío) y el orden de la lista.
      void queryClient.invalidateQueries({ queryKey: conversationKeys.all })
    },
    onError: (_error, { id }, context) => {
      updateMessages(id, (messages) =>
        messages.filter((message) => message.id !== context?.temporaryId),
      )
    },
  })
}

export function useRenameConversation() {
  const queryClient = useQueryClient()

  return useMutation({
    mutationFn: conversationService.renameConversation,
    onSuccess: () => queryClient.invalidateQueries({ queryKey: conversationKeys.all }),
  })
}

export function useDeleteConversation() {
  const queryClient = useQueryClient()

  return useMutation({
    mutationFn: conversationService.deleteConversation,
    // Se salta la eliminada: volver a pedirla daría 404 con la conversación aún abierta.
    onSuccess: (_data, id) =>
      queryClient.invalidateQueries({
        queryKey: conversationKeys.all,
        predicate: (query) => query.queryKey[1] !== id,
      }),
  })
}
