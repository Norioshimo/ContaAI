import { isAxiosError } from 'axios'
import { http } from '@/lib/http'
import type { Page } from '@/types/page'
import type {
  DocumentChunk,
  DocumentItem,
  DocumentListParams,
} from '@/features/documents/types/document.types'

const CHUNKS_PAGE_SIZE = 10

/** Con `responseType: 'blob'` el ProblemDetail también llega como Blob: hay que leerlo. */
async function parseBlobError(error: unknown): Promise<never> {
  if (isAxiosError(error) && error.response?.data instanceof Blob) {
    try {
      error.response.data = JSON.parse(await error.response.data.text())
    } catch {
      // No era JSON: se deja el error como está.
    }
  }
  throw error
}

export const documentService = {
  list: async (params: DocumentListParams) =>
    (await http.get<Page<DocumentItem>>('/documents', { params })).data,
  get: async (id: string) => (await http.get<DocumentItem>(`/documents/${id}`)).data,
  chunks: async (id: string, page: number) =>
    (
      await http.get<Page<DocumentChunk>>(`/documents/${id}/chunks`, {
        params: { page, size: CHUNKS_PAGE_SIZE },
      })
    ).data,
  upload: async (file: File) => {
    const body = new FormData()
    body.append('file', file)
    // Sin esto, axios convertiría el FormData a JSON por el Content-Type por defecto.
    const headers = { 'Content-Type': 'multipart/form-data' }
    return (await http.post<DocumentItem>('/documents', body, { headers })).data
  },
  download: async (id: string) =>
    (
      await http
        .get<Blob>(`/documents/${id}/download`, { responseType: 'blob' })
        .catch(parseBlobError)
    ).data,
  delete: async (id: string) => {
    await http.delete(`/documents/${id}`)
  },
  reprocess: async (id: string) =>
    (await http.post<DocumentItem>(`/documents/${id}/reprocess`)).data,
}
