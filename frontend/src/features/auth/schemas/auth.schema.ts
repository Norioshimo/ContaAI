import { z } from 'zod'
import { emailSchema, passwordSchema } from '@/lib/validation'

export const loginSchema = z.object({
  email: emailSchema,
  password: z.string().min(1, 'Este campo es obligatorio').max(100, 'Máximo 100 caracteres'),
})

export const changePasswordSchema = z.object({
  currentPassword: z
    .string()
    .min(1, 'Este campo es obligatorio')
    .max(100, 'Máximo 100 caracteres'),
  newPassword: passwordSchema,
})

export type LoginInput = z.infer<typeof loginSchema>
export type ChangePasswordInput = z.infer<typeof changePasswordSchema>
