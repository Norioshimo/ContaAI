import { zodResolver } from '@hookform/resolvers/zod'
import { useForm } from 'react-hook-form'
import { toast } from 'sonner'
import { FormField } from '@/components/forms/FormField'
import { Button } from '@/components/ui/button'
import { handleFormError } from '@/lib/problem-detail'
import {
  companySchema,
  readOnlyTaxCompanySchema,
  type CompanyInput,
} from '@/features/companies/schemas/company.schema'
import type { Company } from '@/features/companies/types/company.types'

interface CompanyFormProps {
  company: Company
  /** El identificador fiscal solo lo cambia el super-admin. */
  withTaxIdentifier?: boolean
  onSubmit: (values: CompanyInput) => Promise<unknown>
}

export function CompanyForm({ company, withTaxIdentifier = false, onSubmit }: CompanyFormProps) {
  'use no memo' // React Hook Form muta `formState` y el compilador podría no repintar.
  const {
    register,
    handleSubmit,
    setError,
    formState: { errors, isSubmitting },
  } = useForm<CompanyInput>({
    resolver: zodResolver(withTaxIdentifier ? companySchema : readOnlyTaxCompanySchema),
    defaultValues: {
      name: company.name,
      legalName: company.legalName ?? '',
      taxIdentifier: company.taxIdentifier ?? '',
    },
  })

  const submit = handleSubmit(async (values) => {
    try {
      await onSubmit(values)
      toast.success('Empresa actualizada')
    } catch (error) {
      handleFormError(error, setError, { COMPANY_TAX_ID_ALREADY_EXISTS: 'taxIdentifier' })
    }
  })

  return (
    <form onSubmit={submit} noValidate className="grid max-w-md gap-4">
      <FormField id="name" label="Nombre" error={errors.name?.message} {...register('name')} />
      <FormField
        id="legalName"
        label="Razón social"
        error={errors.legalName?.message}
        {...register('legalName')}
      />
      <FormField
        id="taxIdentifier"
        label="Identificador fiscal"
        readOnly={!withTaxIdentifier}
        error={errors.taxIdentifier?.message}
        {...register('taxIdentifier')}
      />
      <Button type="submit" disabled={isSubmitting} className="justify-self-start">
        {isSubmitting ? 'Guardando…' : 'Guardar cambios'}
      </Button>
    </form>
  )
}
