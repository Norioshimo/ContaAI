// Espejo de DocumentResponse y DocumentChunkResponse.
export type DocumentStatus = 'PENDING' | 'PROCESSING' | 'COMPLETED' | 'FAILED'

export interface DocumentItem {
  id: string
  filename: string
  fileType: 'PDF' | 'DOCX' | 'TXT'
  fileSize: number
  status: DocumentStatus
  totalChunks: number | null
  errorMessage: string | null
  attempts: number
  uploadedBy: { id: string; name: string | null }
  createdAt: string
  processedAt: string | null
}

export interface DocumentChunk {
  id: string
  chunkIndex: number
  pageNumber: number | null
  tokenCount: number
  content: string
}

export interface DocumentListParams {
  page: number
  size: number
  status?: DocumentStatus
  q?: string
}
