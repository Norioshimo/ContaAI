import { zodResolver } from '@hookform/resolvers/zod'
import { useState } from 'react'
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
  DialogTrigger,
} from '@/components/ui/dialog'
import { handleFormError } from '@/lib/problem-detail'
import { AdminFields } from '@/features/companies/components/AdminFields'
import { useCreateCompany } from '@/features/companies/hooks/use-companies'
import {
  createCompanySchema,
  type CreateCompanyInput,
} from '@/features/companies/schemas/company.schema'

export function CreateCompanyDialog() {
  const [open, setOpen] = useState(false)

  return (
    <Dialog open={open} onOpenChange={setOpen}>
      <DialogTrigger asChild>
        <Button>Nueva empresa</Button>
      </DialogTrigger>
      <DialogContent className="max-h-[90vh] overflow-y-auto">
        <DialogHeader>
          <DialogTitle>Nueva empresa</DialogTitle>
          <DialogDescription>Se crea junto con su primer administrador.</DialogDescription>
        </DialogHeader>
        <CreateCompanyForm onDone={() => setOpen(false)} />
      </DialogContent>
    </Dialog>
  )
}

function CreateCompanyForm({ onDone }: { onDone: () => void }) {
  'use no memo' // React Hook Form muta `formState` y el compilador podría no repintar.
  const create = useCreateCompany()
  const {
    register,
    handleSubmit,
    setError,
    formState: { errors, isSubmitting },
  } = useForm<CreateCompanyInput>({
    resolver: zodResolver(createCompanySchema),
    defaultValues: {
      name: '',
      legalName: '',
      taxIdentifier: '',
      admin: { name: '', email: '', initialPassword: '' },
    },
  })

  const onSubmit = handleSubmit(async ({ legalName, taxIdentifier, ...values }) => {
    try {
      await create.mutateAsync({
        ...values,
        // Vacíos se omiten: no deben guardarse como cadena vacía.
        legalName: legalName || undefined,
        taxIdentifier: taxIdentifier || undefined,
      })
      toast.success('Empresa creada')
      onDone()
    } catch (error) {
      handleFormError(error, setError, {
        COMPANY_TAX_ID_ALREADY_EXISTS: 'taxIdentifier',
        USER_EMAIL_ALREADY_EXISTS: 'admin.email',
      })
    }
  })

  return (
    <form onSubmit={onSubmit} noValidate className="grid gap-4">
      <FormField id="name" label="Nombre" error={errors.name?.message} {...register('name')} />
      <FormField
        id="legalName"
        label="Razón social (opcional)"
        error={errors.legalName?.message}
        {...register('legalName')}
      />
      <FormField
        id="taxIdentifier"
        label="Identificador fiscal (opcional)"
        error={errors.taxIdentifier?.message}
        {...register('taxIdentifier')}
      />
      <AdminFields field={(name) => register(`admin.${name}`)} errors={errors.admin} />
      <Button type="submit" disabled={isSubmitting}>
        {isSubmitting ? 'Creando…' : 'Crear empresa'}
      </Button>
    </form>
  )
}
