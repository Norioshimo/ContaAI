import { keepPreviousData, useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import { documentService } from '@/features/documents/services/document.service'
import type { DocumentItem, DocumentListParams } from '@/features/documents/types/document.types'

export const documentKeys = {
  all: ['documents'] as const,
  list: (params: DocumentListParams) => [...documentKeys.all, 'list', params] as const,
  detail: (id: string) => [...documentKeys.all, id] as const,
  chunks: (id: string, page: number) => [...documentKeys.all, id, 'chunks', page] as const,
}

const POLL_MS = 5_000

const isInFlight = (document: DocumentItem) =>
  document.status === 'PENDING' || document.status === 'PROCESSING'

export const useDocuments = (params: DocumentListParams) =>
  useQuery({
    queryKey: documentKeys.list(params),
    queryFn: () => documentService.list(params),
    placeholderData: keepPreviousData,
    refetchInterval: (query) => (query.state.data?.content.some(isInFlight) ? POLL_MS : false),
  })

export const useDocument = (id: string) =>
  useQuery({
    queryKey: documentKeys.detail(id),
    queryFn: () => documentService.get(id),
    refetchInterval: (query) =>
      query.state.data && isInFlight(query.state.data) ? POLL_MS : false,
  })

export const useDocumentChunks = (id: string, page: number) =>
  useQuery({
    queryKey: documentKeys.chunks(id, page),
    queryFn: () => documentService.chunks(id, page),
    placeholderData: keepPreviousData,
  })

function useDocumentMutation<TVariables, TData>(mutationFn: (v: TVariables) => Promise<TData>) {
  const queryClient = useQueryClient()

  return useMutation({
    mutationFn,
    onSuccess: () => queryClient.invalidateQueries({ queryKey: documentKeys.all }),
  })
}

export const useUploadDocument = () => useDocumentMutation(documentService.upload)

export const useReprocessDocument = () => useDocumentMutation(documentService.reprocess)

export function useDeleteDocument() {
  const queryClient = useQueryClient()

  return useMutation({
    mutationFn: documentService.delete,
    // Se salta el documento eliminado: volver a pedirlo daría 404 con la página aún abierta.
    onSuccess: (_data, id) =>
      queryClient.invalidateQueries({
        queryKey: documentKeys.all,
        predicate: (query) => query.queryKey[1] !== id,
      }),
  })
}

export const useDownloadDocument = () =>
  useMutation({
    mutationFn: async ({ id, filename }: Pick<DocumentItem, 'id' | 'filename'>) => {
      const url = URL.createObjectURL(await documentService.download(id))
      const link = window.document.createElement('a')
      link.href = url
      link.download = filename
      link.click()
      URL.revokeObjectURL(url)
    },
  })
