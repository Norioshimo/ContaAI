import { z } from 'zod'
import { env } from '@/lib/env'

export const ACCEPTED_EXTENSIONS = ['.pdf', '.docx', '.txt']

export const uploadDocumentSchema = z.object({
  file: z
    .instanceof(File, { error: 'Selecciona un archivo' })
    .refine(
      (file) => ACCEPTED_EXTENSIONS.some((ext) => file.name.toLowerCase().endsWith(ext)),
      'Solo se admiten archivos PDF, DOCX o TXT',
    )
    .refine((file) => file.size > 0, 'El archivo está vacío')
    .refine(
      (file) => file.size <= env.uploadMaxSizeMb * 1024 * 1024,
      `El archivo supera el máximo de ${env.uploadMaxSizeMb} MB`,
    ),
})

export type UploadDocumentInput = z.infer<typeof uploadDocumentSchema>

// Los valores inválidos de la URL se descartan en lugar de romper la página.
export const documentSearchSchema = z.object({
  page: z.number().int().min(0).optional().catch(undefined),
  size: z.number().int().min(1).max(100).optional().catch(undefined),
  status: z.enum(['PENDING', 'PROCESSING', 'COMPLETED', 'FAILED']).optional().catch(undefined),
  // El router convierte `?q=2024` en número.
  q: z.coerce.string().optional().catch(undefined),
})

export type DocumentSearch = z.infer<typeof documentSearchSchema>
