import { zodResolver } from '@hookform/resolvers/zod'
import { useForm } from 'react-hook-form'
import { toast } from 'sonner'
import { FormField } from '@/components/forms/FormField'
import { Button } from '@/components/ui/button'
import {
  Dialog,
  DialogContent,
  DialogDescription,
  DialogHeader,
  DialogTitle,
} from '@/components/ui/dialog'
import { handleFormError } from '@/lib/problem-detail'
import { useResetPassword } from '@/features/users/hooks/use-users'
import {
  resetPasswordSchema,
  type ResetPasswordInput,
} from '@/features/users/schemas/user.schema'
import type { User } from '@/features/users/types/user.types'

export function ResetPasswordDialog({ user, onClose }: { user: User; onClose: () => void }) {
  return (
    <Dialog open onOpenChange={(open) => !open && onClose()}>
      <DialogContent>
        <DialogHeader>
          <DialogTitle>Restablecer contraseña</DialogTitle>
          <DialogDescription>
            {user.name} tendrá que cambiarla al volver a ingresar.
          </DialogDescription>
        </DialogHeader>
        <ResetPasswordForm userId={user.id} onDone={onClose} />
      </DialogContent>
    </Dialog>
  )
}

function ResetPasswordForm({ userId, onDone }: { userId: string; onDone: () => void }) {
  'use no memo' // React Hook Form muta `formState` y el compilador podría no repintar.
  const reset = useResetPassword()
  const {
    register,
    handleSubmit,
    setError,
    formState: { errors, isSubmitting },
  } = useForm<ResetPasswordInput>({
    resolver: zodResolver(resetPasswordSchema),
    defaultValues: { newPassword: '' },
  })

  const onSubmit = handleSubmit(async ({ newPassword }) => {
    try {
      await reset.mutateAsync({ id: userId, newPassword })
      toast.success('Contraseña restablecida')
      onDone()
    } catch (error) {
      handleFormError(error, setError)
    }
  })

  return (
    <form onSubmit={onSubmit} noValidate className="grid gap-4">
      <FormField
        id="newPassword"
        label="Contraseña nueva"
        type="password"
        autoComplete="new-password"
        error={errors.newPassword?.message}
        {...register('newPassword')}
      />
      <Button type="submit" disabled={isSubmitting}>
        {isSubmitting ? 'Guardando…' : 'Restablecer'}
      </Button>
    </form>
  )
}
