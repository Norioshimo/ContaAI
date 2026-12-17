import { zodResolver } from '@hookform/resolvers/zod'
import { useState } from 'react'
import { useForm } from 'react-hook-form'
import { toast } from 'sonner'
import { Button } from '@/components/ui/button'
import {
  Dialog,
  DialogContent,
  DialogDescription,
  DialogHeader,
  DialogTitle,
  DialogTrigger,
} from '@/components/ui/dialog'
import { handleFormError } from '@/lib/problem-detail'
import { AdminFields } from '@/features/companies/components/AdminFields'
import { useCreateCompanyAdmin } from '@/features/companies/hooks/use-companies'
import {
  createAdminSchema,
  type CreateAdminInput,
} from '@/features/companies/schemas/company.schema'

export function CreateAdminDialog({ companyId }: { companyId: string }) {
  const [open, setOpen] = useState(false)

  return (
    <Dialog open={open} onOpenChange={setOpen}>
      <DialogTrigger asChild>
        <Button size="sm">Nuevo administrador</Button>
      </DialogTrigger>
      <DialogContent>
        <DialogHeader>
          <DialogTitle>Nuevo administrador</DialogTitle>
          <DialogDescription>Deberá cambiar la contraseña al ingresar.</DialogDescription>
        </DialogHeader>
        <CreateAdminForm companyId={companyId} onDone={() => setOpen(false)} />
      </DialogContent>
    </Dialog>
  )
}

function CreateAdminForm({ companyId, onDone }: { companyId: string; onDone: () => void }) {
  'use no memo' // React Hook Form muta `formState` y el compilador podría no repintar.
  const create = useCreateCompanyAdmin(companyId)
  const {
    register,
    handleSubmit,
    setError,
    formState: { errors, isSubmitting },
  } = useForm<CreateAdminInput>({
    resolver: zodResolver(createAdminSchema),
    defaultValues: { name: '', email: '', initialPassword: '' },
  })

  const onSubmit = handleSubmit(async (values) => {
    try {
      await create.mutateAsync(values)
      toast.success('Administrador creado')
      onDone()
    } catch (error) {
      handleFormError(error, setError, { USER_EMAIL_ALREADY_EXISTS: 'email' })
    }
  })

  return (
    <form onSubmit={onSubmit} noValidate className="grid gap-4">
      <AdminFields field={(name) => register(name)} errors={errors} />
      <Button type="submit" disabled={isSubmitting}>
        {isSubmitting ? 'Creando…' : 'Crear administrador'}
      </Button>
    </form>
  )
}
