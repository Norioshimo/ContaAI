import { http } from '@/lib/http'
import type { Page } from '@/types/page'
import type {
  AnswerModelId,
  AnswerModelOption,
  ChatMessage,
  ConversationDetail,
  ConversationSummary,
} from '@/features/chat/types/chat.types'

export const conversationService = {
  getConversations: async (page: number) =>
    (await http.get<Page<ConversationSummary>>('/conversations', { params: { page } })).data,
  getConversation: async (id: string) =>
    (await http.get<ConversationDetail>(`/conversations/${id}`)).data,
  createConversation: async () => (await http.post<ConversationSummary>('/conversations')).data,
  getAnswerModels: async () => (await http.get<AnswerModelOption[]>('/chat/models')).data,
  sendMessage: async ({
    id,
    question,
    model,
  }: {
    id: string
    question: string
    model?: AnswerModelId
  }) => (await http.post<ChatMessage>(`/conversations/${id}/messages`, { question, model })).data,
  renameConversation: async ({ id, title }: { id: string; title: string }) =>
    (await http.patch<ConversationSummary>(`/conversations/${id}`, { title })).data,
  deleteConversation: async (id: string) => {
    await http.delete(`/conversations/${id}`)
  },
}
