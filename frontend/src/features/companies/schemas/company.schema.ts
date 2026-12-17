import { z } from 'zod'
import { emailSchema, optionalText, passwordSchema, requiredText } from '@/lib/validation'

export const myCompanySchema = z.object({
  name: requiredText(150),
  legalName: optionalText(200),
})

export const companySchema = myCompanySchema.extend({
  taxIdentifier: optionalText(30),
})

/** Para ADMIN: el identificador se muestra, pero no se edita ni se valida. */
export const readOnlyTaxCompanySchema = myCompanySchema.extend({
  taxIdentifier: z.string(),
})

export const createAdminSchema = z.object({
  name: requiredText(150),
  email: emailSchema,
  initialPassword: passwordSchema,
})

export const createCompanySchema = companySchema.extend({
  admin: createAdminSchema,
})

export type CompanyInput = z.infer<typeof companySchema>
export type CreateAdminInput = z.infer<typeof createAdminSchema>
export type CreateCompanyInput = z.infer<typeof createCompanySchema>
