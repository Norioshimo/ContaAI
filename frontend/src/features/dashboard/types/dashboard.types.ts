import type { DocumentStatus } from '@/types/document-status'

// Espejo de DashboardResponse.
export interface DashboardResponse {
  documents: { total: number; completed: number; inProgress: number; failed: number }
  conversations: { companyTotal: number; mine: number }
  recentDocuments: { id: string; filename: string; status: DocumentStatus; createdAt: string }[]
  recentConversations: { id: string; title: string | null; updatedAt: string }[]
}
