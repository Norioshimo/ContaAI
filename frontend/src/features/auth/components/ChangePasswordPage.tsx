import { zodResolver } from '@hookform/resolvers/zod'
import { useNavigate } from '@tanstack/react-router'
import { useForm } from 'react-hook-form'
import { FormField } from '@/components/forms/FormField'
import { Button } from '@/components/ui/button'
import { Card, CardContent, CardDescription, CardHeader, CardTitle } from '@/components/ui/card'
import { homePathFor } from '@/lib/navigation'
import { handleFormError } from '@/lib/problem-detail'
import { useSessionStore } from '@/stores/session.store'
import { useChangePassword, useLogout } from '@/features/auth/hooks/use-auth'
import { changePasswordSchema, type ChangePasswordInput } from '@/features/auth/schemas/auth.schema'

export function ChangePasswordPage() {
  'use no memo' // React Hook Form muta `formState` y el compilador podría no repintar.
  const navigate = useNavigate()
  const forced = useSessionStore((state) => state.user?.mustChangePassword)
  const changePassword = useChangePassword()
  const logout = useLogout()
  const {
    register,
    handleSubmit,
    setError,
    formState: { errors, isSubmitting },
  } = useForm<ChangePasswordInput>({
    resolver: zodResolver(changePasswordSchema),
    defaultValues: { currentPassword: '', newPassword: '' },
  })

  const onSubmit = handleSubmit(async (values) => {
    try {
      await changePassword.mutateAsync(values)
      const { user } = useSessionStore.getState()
      if (user) await navigate({ to: homePathFor(user.role), replace: true })
    } catch (error) {
      handleFormError(error, setError, {
        INVALID_CURRENT_PASSWORD: 'currentPassword',
        PASSWORD_REUSED: 'newPassword',
      })
    }
  })

  return (
    <main className="flex min-h-screen items-center justify-center p-4">
      <Card className="w-full max-w-sm">
        <CardHeader>
          <CardTitle>
            <h1 className="text-xl">Cambiar contraseña</h1>
          </CardTitle>
          {forced && (
            <CardDescription>Debes elegir una contraseña nueva para continuar.</CardDescription>
          )}
        </CardHeader>
        <CardContent>
          <form onSubmit={onSubmit} noValidate className="grid gap-4">
            <FormField
              id="currentPassword"
              label="Contraseña actual"
              type="password"
              autoComplete="current-password"
              error={errors.currentPassword?.message}
              {...register('currentPassword')}
            />
            <FormField
              id="newPassword"
              label="Contraseña nueva"
              type="password"
              autoComplete="new-password"
              error={errors.newPassword?.message}
              {...register('newPassword')}
            />
            <Button type="submit" disabled={isSubmitting}>
              {isSubmitting ? 'Guardando…' : 'Guardar'}
            </Button>
            <Button type="button" variant="ghost" onClick={() => logout.mutate()}>
              Cerrar sesión
            </Button>
          </form>
        </CardContent>
      </Card>
    </main>
  )
}
