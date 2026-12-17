import { useState } from 'react'
import { Pagination } from '@/components/common/Pagination'
import { Card, CardContent, CardHeader, CardTitle } from '@/components/ui/card'
import { Skeleton } from '@/components/ui/skeleton'
import { useDocumentChunks } from '@/features/documents/hooks/use-documents'

export function ChunkViewer({ documentId }: { documentId: string }) {
  const [page, setPage] = useState(0)
  const { data, isPending } = useDocumentChunks(documentId, page)

  return (
    <Card>
      <CardHeader>
        <CardTitle>Fragmentos</CardTitle>
      </CardHeader>
      <CardContent className="grid gap-4">
        {isPending && <Skeleton className="h-32 w-full" />}
        <ol className="grid gap-3">
          {data?.content.map((chunk) => (
            <li key={chunk.id} className="rounded-lg border p-3">
              <p className="mb-1 text-xs text-muted-foreground">
                {chunk.pageNumber === null ? 'Sin página' : `Página ${chunk.pageNumber}`}
              </p>
              <p className="text-sm break-words whitespace-pre-wrap">{chunk.content}</p>
            </li>
          ))}
        </ol>
        {data && (
          <Pagination
            page={page}
            totalPages={data.totalPages}
            totalElements={data.totalElements}
            onPageChange={setPage}
          />
        )}
      </CardContent>
    </Card>
  )
}
