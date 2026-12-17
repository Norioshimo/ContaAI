export interface MessageSource {
  ref: number
  documentId: string | null
  filename: string
  pageNumber: number | null
  relevanceScore: number
  excerpt: string
}

export type AnswerModelId = 'FAST' | 'ADVANCED'

export interface AnswerModelOption {
  id: AnswerModelId
  name: string
  isDefault: boolean
}

export interface ChatMessage {
  id: string
  role: 'USER' | 'ASSISTANT'
  content: string
  grounded: boolean | null
  createdAt: string
  sources: MessageSource[]
}

export interface ConversationSummary {
  id: string
  title: string | null
  updatedAt: string
}

export interface ConversationDetail {
  id: string
  title: string | null
  messages: ChatMessage[]
}
