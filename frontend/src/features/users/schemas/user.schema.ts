import { z } from 'zod'
import { emailSchema, passwordSchema, requiredText } from '@/lib/validation'

export const COMPANY_ROLES = ['ADMIN', 'MANAGER', 'USER'] as const

export const updateUserSchema = z.object({
  name: requiredText(150),
  role: z.enum(COMPANY_ROLES, 'Elige un rol'),
})

export const createUserSchema = updateUserSchema.extend({
  email: emailSchema,
  initialPassword: passwordSchema,
})

/** Al editar, email y contraseña no se envían: no se validan. */
export const editUserFormSchema = updateUserSchema.extend({
  email: z.string(),
  initialPassword: z.string(),
})

export const resetPasswordSchema = z.object({ newPassword: passwordSchema })

export type CreateUserInput = z.infer<typeof createUserSchema>
export type ResetPasswordInput = z.infer<typeof resetPasswordSchema>
