import { PageHeader } from '@/components/common/PageHeader'
import { Card, CardContent } from '@/components/ui/card'
import { Skeleton } from '@/components/ui/skeleton'
import { useSessionStore } from '@/stores/session.store'
import { CompanyForm } from '@/features/companies/components/CompanyForm'
import { useMyCompany, useUpdateMyCompany } from '@/features/companies/hooks/use-companies'

export function CompanyPage() {
  const canEdit = useSessionStore((state) => state.user?.role === 'ADMIN')
  const { data: company, isPending, isError } = useMyCompany()
  const update = useUpdateMyCompany()

  return (
    <>
      <PageHeader title="Mi empresa" />
      {isPending && <Skeleton className="h-48 w-full max-w-md" />}
      {isError && <p className="text-destructive">No se pudo cargar la empresa.</p>}
      {company && (
        <Card>
          <CardContent>
            {canEdit ? (
              <CompanyForm
                company={company}
                // `taxIdentifier` no se envía: en /companies/me no es editable.
                onSubmit={({ name, legalName }) => update.mutateAsync({ name, legalName })}
              />
            ) : (
              <dl className="grid gap-3">
                {[
                  ['Nombre', company.name],
                  ['Razón social', company.legalName],
                  ['Identificador fiscal', company.taxIdentifier],
                ].map(([label, value]) => (
                  <div key={label}>
                    <dt className="text-sm text-muted-foreground">{label}</dt>
                    <dd>{value || '—'}</dd>
                  </div>
                ))}
              </dl>
            )}
          </CardContent>
        </Card>
      )}
    </>
  )
}
