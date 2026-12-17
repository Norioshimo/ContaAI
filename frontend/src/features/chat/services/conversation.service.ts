import { http } from '@/lib/http'
import type { Page } from '@/types/page'
import type {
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
  sendMessage: async ({ id, question }: { id: string; question: string }) =>
    (await http.post<ChatMessage>(`/conversations/${id}/messages`, { question })).data,
  renameConversation: async ({ id, title }: { id: string; title: string }) =>
    (await http.patch<ConversationSummary>(`/conversations/${id}`, { title })).data,
  deleteConversation: async (id: string) => {
    await http.delete(`/conversations/${id}`)
  },
}
