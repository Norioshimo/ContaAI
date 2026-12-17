import { isAxiosError } from 'axios'
import type { FieldValues, Path, UseFormSetError } from 'react-hook-form'
import { toast } from 'sonner'
import type { ProblemDetail } from '@/types/problem-detail'

export const GENERIC_ERROR = 'Ocurrió un error. Inténtalo de nuevo.'

export function getProblem(error: unknown): ProblemDetail | null {
  if (!isAxiosError(error)) return null

  const data = error.response?.data as Partial<ProblemDetail> | undefined
  return typeof data?.code === 'string' ? (data as ProblemDetail) : null
}

export function getErrorMessage(error: unknown): string {
  return getProblem(error)?.detail ?? GENERIC_ERROR
}

export function toastError(error: unknown) {
  const message = getErrorMessage(error)
  // El id evita toasts repetidos cuando fallan varias peticiones por lo mismo.
  toast.error(message, { id: message })
}

/** Vuelca `errors` del backend en los campos del formulario. Devuelve si marcó alguno. */
export function applyFieldErrors<T extends FieldValues>(
  problem: ProblemDetail,
  setError: UseFormSetError<T>,
): boolean {
  const entries = Object.entries(problem.errors ?? {})
  for (const [field, message] of entries) {
    setError(field as Path<T>, { type: 'server', message })
  }
  return entries.length > 0
}

/**
 * Error de un formulario: `fieldByCode` lleva ciertos `code` a un campo, `VALIDATION_ERROR` se
 * reparte por campo y el resto se muestra como toast.
 */
export function handleFormError<T extends FieldValues>(
  error: unknown,
  setError: UseFormSetError<T>,
  fieldByCode: Record<string, Path<T>> = {},
) {
  const problem = getProblem(error)
  if (problem) {
    const field = fieldByCode[problem.code]
    if (field) {
      setError(field, { type: 'server', message: problem.detail ?? GENERIC_ERROR })
      return
    }
    if (problem.code === 'VALIDATION_ERROR' && applyFieldErrors(problem, setError)) return
  }
  toastError(error)
}
