import { z } from 'zod'

const schema = z.object({
  VITE_APP_NAME: z.string().min(1),
  VITE_API_URL: z.url(),
  // Debe coincidir con UPLOAD_MAX_SIZE_MB del backend.
  VITE_UPLOAD_MAX_SIZE_MB: z.coerce.number().positive().default(20),
})

const result = schema.safeParse(import.meta.env)

if (!result.success) {
  throw new Error(
    `Revisa el archivo .env (ver .env.template):\n${z.prettifyError(result.error)}`,
  )
}

export const env = {
  appName: result.data.VITE_APP_NAME,
  apiUrl: result.data.VITE_API_URL,
  uploadMaxSizeMb: result.data.VITE_UPLOAD_MAX_SIZE_MB,
}
