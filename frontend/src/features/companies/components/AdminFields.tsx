import type { ComponentProps } from 'react'
import { FormField } from '@/components/forms/FormField'

type FieldName = 'name' | 'email' | 'initialPassword'

interface AdminFieldsProps {
  field: (name: FieldName) => Omit<ComponentProps<typeof FormField>, 'id' | 'label' | 'error'>
  errors?: Partial<Record<FieldName, { message?: string }>>
}

/** Campos del usuario ADMIN, comunes al alta de empresa y al alta de administrador. */
export function AdminFields({ field, errors }: AdminFieldsProps) {
  return (
    <>
      <FormField
        id="adminName"
        label="Nombre del administrador"
        autoComplete="off"
        error={errors?.name?.message}
        {...field('name')}
      />
      <FormField
        id="adminEmail"
        label="Email del administrador"
        type="email"
        autoComplete="off"
        error={errors?.email?.message}
        {...field('email')}
      />
      <FormField
        id="initialPassword"
        label="Contraseña inicial"
        type="password"
        autoComplete="new-password"
        error={errors?.initialPassword?.message}
        {...field('initialPassword')}
      />
    </>
  )
}
