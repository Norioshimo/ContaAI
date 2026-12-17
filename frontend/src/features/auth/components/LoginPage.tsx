import { zodResolver } from '@hookform/resolvers/zod'
import { useNavigate, useSearch } from '@tanstack/react-router'
import { useForm } from 'react-hook-form'
import { FormField } from '@/components/forms/FormField'
import { Button } from '@/components/ui/button'
import { Card, CardContent, CardHeader, CardTitle } from '@/components/ui/card'
import { env } from '@/lib/env'
import { homePathFor, safeRedirect } from '@/lib/navigation'
import { getProblem, handleFormError } from '@/lib/problem-detail'
import { useLogin } from '@/features/auth/hooks/use-auth'
import { loginSchema, type LoginInput } from '@/features/auth/schemas/auth.schema'

export function LoginPage() {
  'use no memo' // React Hook Form muta `formState` y el compilador podría no repintar.
  const navigate = useNavigate()
  const { redirect } = useSearch({ from: '/login' })
  const login = useLogin()
  const {
    register,
    handleSubmit,
    setError,
    formState: { errors, isSubmitting },
  } = useForm<LoginInput>({
    resolver: zodResolver(loginSchema),
    defaultValues: { email: '', password: '' },
  })

  const onSubmit = handleSubmit(async (values) => {
    try {
      const { user } = await login.mutateAsync(values)
      await navigate({
        to: user.mustChangePassword
          ? '/cambiar-clave'
          : (safeRedirect(redirect) ?? homePathFor(user.role)),
        replace: true,
      })
    } catch (error) {
      if (getProblem(error)?.code === 'INVALID_CREDENTIALS') {
        setError('root', { message: 'Email o contraseña incorrectos' })
      } else {
        handleFormError(error, setError)
      }
    }
  })

  return (
    <main className="flex min-h-screen items-center justify-center p-4">
      <Card className="w-full max-w-sm">
        <CardHeader>
          <CardTitle>
            <h1 className="text-xl">Iniciar sesión en {env.appName}</h1>
          </CardTitle>
        </CardHeader>
        <CardContent>
          <form onSubmit={onSubmit} noValidate className="grid gap-4">
            <FormField
              id="email"
              label="Email"
              type="email"
              autoComplete="username"
              error={errors.email?.message}
              {...register('email')}
            />
            <FormField
              id="password"
              label="Contraseña"
              type="password"
              autoComplete="current-password"
              error={errors.password?.message}
              {...register('password')}
            />
            {errors.root && (
              <p role="alert" className="text-sm text-destructive">
                {errors.root.message}
              </p>
            )}
            <Button type="submit" disabled={isSubmitting}>
              {isSubmitting ? 'Ingresando…' : 'Ingresar'}
            </Button>
          </form>
        </CardContent>
      </Card>
    </main>
  )
}
