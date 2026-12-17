import { zodResolver } from '@hookform/resolvers/zod'
import { UploadIcon } from 'lucide-react'
import { Controller, useForm } from 'react-hook-form'
import { toast } from 'sonner'
import { Button } from '@/components/ui/button'
import {
  Dialog,
  DialogContent,
  DialogDescription,
  DialogHeader,
  DialogTitle,
} from '@/components/ui/dialog'
import { env } from '@/lib/env'
import { handleFormError } from '@/lib/problem-detail'
import { cn } from '@/lib/utils'
import { formatFileSize } from '@/features/documents/components/format'
import { useUploadDocument } from '@/features/documents/hooks/use-documents'
import {
  ACCEPTED_EXTENSIONS,
  uploadDocumentSchema,
  type UploadDocumentInput,
} from '@/features/documents/schemas/document.schema'

const FILE_ERROR_CODES = [
  'DOCUMENT_UNSUPPORTED_TYPE',
  'DOCUMENT_CONTENT_MISMATCH',
  'DOCUMENT_EMPTY',
  'CONTENT_TOO_LARGE',
  'DOCUMENT_ALREADY_EXISTS',
]
const FIELD_BY_CODE = Object.fromEntries(FILE_ERROR_CODES.map((code) => [code, 'file' as const]))

export function UploadDialog({ onClose }: { onClose: () => void }) {
  'use no memo' // React Hook Form muta `formState` y el compilador podría no repintar.
  const upload = useUploadDocument()
  const {
    control,
    handleSubmit,
    setError,
    trigger,
    formState: { errors, isSubmitting },
  } = useForm<UploadDocumentInput>({ resolver: zodResolver(uploadDocumentSchema) })

  const onSubmit = handleSubmit(async ({ file }) => {
    try {
      await upload.mutateAsync(file)
      toast.success('Documento cargado')
      onClose()
    } catch (error) {
      handleFormError(error, setError, FIELD_BY_CODE)
    }
  })

  return (
    <Dialog open onOpenChange={(open) => !open && onClose()}>
      <DialogContent>
        <DialogHeader>
          <DialogTitle>Cargar documento</DialogTitle>
          <DialogDescription>PDF, DOCX o TXT de hasta {env.uploadMaxSizeMb} MB.</DialogDescription>
        </DialogHeader>
        <form onSubmit={onSubmit} noValidate className="grid min-w-0 gap-4">
          <Controller
            control={control}
            name="file"
            render={({ field }) => {
              const select = (file: File | undefined) => {
                if (!file || isSubmitting) return
                field.onChange(file)
                // Se valida al elegir, antes de enviar.
                void trigger('file')
              }

              return (
                <label
                  onDragOver={(event) => event.preventDefault()}
                  onDrop={(event) => {
                    event.preventDefault()
                    select(event.dataTransfer.files[0])
                  }}
                  className={cn(
                    'flex cursor-pointer flex-col items-center gap-2 rounded-lg border border-dashed p-6 text-center text-sm hover:bg-muted/50 focus-within:ring-3 focus-within:ring-ring/50',
                    errors.file && 'border-destructive',
                  )}
                >
                  <UploadIcon className="size-6 text-muted-foreground" />
                  <span className="max-w-full break-all">
                    {field.value
                      ? `${field.value.name} (${formatFileSize(field.value.size)})`
                      : 'Arrastra un archivo aquí o haz clic para elegirlo'}
                  </span>
                  <input
                    type="file"
                    accept={ACCEPTED_EXTENSIONS.join(',')}
                    className="sr-only"
                    aria-invalid={!!errors.file}
                    aria-describedby={errors.file ? 'file-error' : undefined}
                    onChange={(event) => {
                      select(event.target.files?.[0])
                      // Permite volver a elegir el mismo archivo.
                      event.target.value = ''
                    }}
                  />
                </label>
              )
            }}
          />
          {errors.file && (
            <p id="file-error" role="alert" className="text-sm text-destructive">
              {errors.file.message}
            </p>
          )}
          <Button type="submit" disabled={isSubmitting}>
            {isSubmitting ? 'Subiendo…' : 'Cargar'}
          </Button>
        </form>
      </DialogContent>
    </Dialog>
  )
}
