import { zodResolver } from '@hookform/resolvers/zod'
import { Controller, useForm } from 'react-hook-form'
import { toast } from 'sonner'
import { Field, FormField } from '@/components/forms/FormField'
import { Button } from '@/components/ui/button'
import { handleFormError } from '@/lib/problem-detail'
import { RoleSelect } from '@/features/users/components/RoleSelect'
import { useCreateUser, useUpdateUser } from '@/features/users/hooks/use-users'
import {
  createUserSchema,
  editUserFormSchema,
  type CreateUserInput,
} from '@/features/users/schemas/user.schema'
import type { User } from '@/features/users/types/user.types'

/** Sin `user` es un alta; con `user` edita nombre y rol (el email no se cambia). */
export function UserForm({ user, onDone }: { user?: User; onDone: () => void }) {
  'use no memo' // React Hook Form muta `formState` y el compilador podría no repintar.
  const create = useCreateUser()
  const update = useUpdateUser()
  const {
    register,
    control,
    handleSubmit,
    setError,
    formState: { errors, isSubmitting },
  } = useForm<CreateUserInput>({
    resolver: zodResolver(user ? editUserFormSchema : createUserSchema),
    defaultValues: {
      name: user?.name ?? '',
      email: user?.email ?? '',
      role: user?.role ?? 'USER',
      initialPassword: '',
    },
  })

  const onSubmit = handleSubmit(async (values) => {
    try {
      if (user) {
        await update.mutateAsync({ id: user.id, name: values.name, role: values.role })
      } else {
        await create.mutateAsync(values)
      }
      toast.success(user ? 'Usuario actualizado' : 'Usuario creado')
      onDone()
    } catch (error) {
      handleFormError(error, setError, { USER_EMAIL_ALREADY_EXISTS: 'email' })
    }
  })

  return (
    <form onSubmit={onSubmit} noValidate className="grid gap-4">
      <FormField
        id="name"
        label="Nombre"
        autoComplete="off"
        error={errors.name?.message}
        {...register('name')}
      />
      <FormField
        id="email"
        label="Email"
        type="email"
        autoComplete="off"
        readOnly={!!user}
        error={errors.email?.message}
        {...register('email')}
      />
      <Field id="role" label="Rol" error={errors.role?.message}>
        <Controller
          control={control}
          name="role"
          render={({ field }) => (
            <RoleSelect id="role" value={field.value} onChange={field.onChange} />
          )}
        />
      </Field>
      {!user && (
        <FormField
          id="initialPassword"
          label="Contraseña inicial"
          type="password"
          autoComplete="new-password"
          error={errors.initialPassword?.message}
          {...register('initialPassword')}
        />
      )}
      <Button type="submit" disabled={isSubmitting}>
        {isSubmitting ? 'Guardando…' : user ? 'Guardar cambios' : 'Crear usuario'}
      </Button>
    </form>
  )
}
