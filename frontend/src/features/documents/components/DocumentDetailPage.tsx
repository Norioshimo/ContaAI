import { Link, useNavigate, useParams } from '@tanstack/react-router'
import { useEffect, useEffectEvent } from 'react'
import { toast } from 'sonner'
import { DocumentStatusBadge } from '@/components/common/DocumentStatusBadge'
import { PageHeader } from '@/components/common/PageHeader'
import {
  AlertDialog,
  AlertDialogAction,
  AlertDialogCancel,
  AlertDialogContent,
  AlertDialogDescription,
  AlertDialogFooter,
  AlertDialogHeader,
  AlertDialogTitle,
  AlertDialogTrigger,
} from '@/components/ui/alert-dialog'
import { Button } from '@/components/ui/button'
import { Card, CardContent, CardHeader, CardTitle } from '@/components/ui/card'
import { Skeleton } from '@/components/ui/skeleton'
import { formatDateTime } from '@/lib/format-date'
import { getProblem, toastError } from '@/lib/problem-detail'
import { useSessionStore } from '@/stores/session.store'
import { ChunkViewer } from '@/features/documents/components/ChunkViewer'
import { formatFileSize } from '@/features/documents/components/format'
import {
  useDeleteDocument,
  useDocument,
  useDownloadDocument,
  useReprocessDocument,
} from '@/features/documents/hooks/use-documents'

const isNotFound = (error: unknown) => getProblem(error)?.code === 'DOCUMENT_NOT_FOUND'

export function DocumentDetailPage() {
  const { documentId = '' } = useParams({ strict: false })
  const navigate = useNavigate()
  const role = useSessionStore((state) => state.user?.role)
  const canManage = role === 'ADMIN' || role === 'MANAGER'

  const { data: document, error, isPending } = useDocument(documentId)
  const download = useDownloadDocument()
  const reprocess = useReprocessDocument()
  const remove = useDeleteDocument()

  const goToList = () => void navigate({ to: '/documentos' })

  const onError = (failure: unknown) => {
    // El id de `toastError` evita repetir el toast que ya muestra la caché de queries.
    toastError(failure)
    if (isNotFound(failure)) goToList()
  }

  const leaveIfNotFound = useEffectEvent((failure: unknown) => {
    if (isNotFound(failure)) onError(failure)
  })
  useEffect(() => leaveIfNotFound(error), [error])

  if (isPending) return <Skeleton className="h-64 w-full" />

  const backLink = (
    <Link to="/documentos" className="text-sm text-muted-foreground hover:underline">
      ← Documentos
    </Link>
  )

  // Con datos ya cargados, un fallo del polling no debe ocultar la página.
  if (!document) {
    return (
      <>
        {backLink}
        <p className="text-destructive">No se pudo cargar el documento.</p>
      </>
    )
  }

  const details = [
    ['Tipo', document.fileType],
    ['Tamaño', formatFileSize(document.fileSize)],
    ['Subido por', document.uploadedBy.name ?? '—'],
    ['Fecha de carga', formatDateTime(document.createdAt)],
    ['Procesado', document.processedAt ? formatDateTime(document.processedAt) : '—'],
    ['Fragmentos', document.totalChunks ?? '—'],
    ['Intentos', document.attempts],
  ]

  return (
    <>
      {backLink}
      <PageHeader title={document.filename}>
        <div className="flex flex-wrap items-center gap-2">
          <DocumentStatusBadge status={document.status} />
          <Button
            variant="outline"
            size="sm"
            disabled={download.isPending}
            onClick={() => download.mutate(document, { onError })}
          >
            Descargar
          </Button>
          {canManage && (
            <AlertDialog>
              <AlertDialogTrigger asChild>
                <Button
                  variant="destructive"
                  size="sm"
                  disabled={document.status === 'PROCESSING' || remove.isPending}
                >
                  Eliminar
                </Button>
              </AlertDialogTrigger>
              <AlertDialogContent>
                <AlertDialogHeader>
                  <AlertDialogTitle>¿Eliminar este documento?</AlertDialogTitle>
                  <AlertDialogDescription className="break-all">
                    Se eliminará {document.filename} y su archivo. No se puede deshacer.
                  </AlertDialogDescription>
                </AlertDialogHeader>
                <AlertDialogFooter>
                  <AlertDialogCancel>Cancelar</AlertDialogCancel>
                  <AlertDialogAction
                    onClick={() =>
                      remove.mutate(document.id, {
                        onSuccess: () => {
                          toast.success('Documento eliminado')
                          goToList()
                        },
                        onError,
                      })
                    }
                  >
                    Eliminar
                  </AlertDialogAction>
                </AlertDialogFooter>
              </AlertDialogContent>
            </AlertDialog>
          )}
        </div>
      </PageHeader>

      {document.status === 'FAILED' && (
        <div className="flex flex-wrap items-center justify-between gap-3 rounded-lg border border-destructive/50 p-4">
          <p className="text-sm text-destructive">
            {document.errorMessage ?? 'No se pudo procesar el documento.'}
          </p>
          {canManage && (
            <Button
              size="sm"
              disabled={reprocess.isPending}
              onClick={() =>
                reprocess.mutate(document.id, {
                  onSuccess: () => toast.success('El documento se volverá a procesar'),
                  onError,
                })
              }
            >
              Reprocesar
            </Button>
          )}
        </div>
      )}

      <Card>
        <CardHeader>
          <CardTitle>Datos</CardTitle>
        </CardHeader>
        <CardContent>
          <dl className="grid gap-3 text-sm sm:grid-cols-2 lg:grid-cols-4">
            {details.map(([label, value]) => (
              <div key={label}>
                <dt className="text-muted-foreground">{label}</dt>
                <dd>{value}</dd>
              </div>
            ))}
          </dl>
        </CardContent>
      </Card>

      {document.status === 'COMPLETED' && (
        <ChunkViewer key={document.id} documentId={document.id} />
      )}
    </>
  )
}
