import type { ComponentProps, ReactNode } from 'react'
import { Input } from '@/components/ui/input'
import { Label } from '@/components/ui/label'

interface FieldProps {
  id: string
  label: string
  error?: string
  children: ReactNode
}

export function Field({ id, label, error, children }: FieldProps) {
  return (
    <div className="grid gap-1.5">
      <Label htmlFor={id}>{label}</Label>
      {children}
      {error && (
        <p id={`${id}-error`} role="alert" className="text-sm text-destructive">
          {error}
        </p>
      )}
    </div>
  )
}

type FormFieldProps = Omit<ComponentProps<typeof Input>, 'id'> & {
  id: string
  label: string
  error?: string
}

/** Campo de texto con etiqueta y error. Acepta las props de `register()`. */
export function FormField({ id, label, error, ...props }: FormFieldProps) {
  return (
    <Field id={id} label={label} error={error}>
      <Input
        id={id}
        aria-invalid={!!error}
        aria-describedby={error ? `${id}-error` : undefined}
        {...props}
      />
    </Field>
  )
}
