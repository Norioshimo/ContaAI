import { Link, useParams } from '@tanstack/react-router'
import { PageHeader } from '@/components/common/PageHeader'
import { Card, CardContent, CardHeader, CardTitle } from '@/components/ui/card'
import { Skeleton } from '@/components/ui/skeleton'
import {
  Table,
  TableBody,
  TableCell,
  TableHead,
  TableHeader,
  TableRow,
} from '@/components/ui/table'
import { ROLE_LABELS, USER_STATUS_LABELS } from '@/lib/labels'
import { CompanyForm } from '@/features/companies/components/CompanyForm'
import {
  CompanyStatusBadge,
  CompanyStatusButton,
} from '@/features/companies/components/CompanyStatusButton'
import { CreateAdminDialog } from '@/features/companies/components/CreateAdminDialog'
import {
  useAdminCompany,
  useCompanyUsers,
  useUpdateCompany,
} from '@/features/companies/hooks/use-companies'

export function AdminCompanyDetailPage() {
  const { companyId = '' } = useParams({ strict: false })
  const { data: company, isPending, isError } = useAdminCompany(companyId)
  const { data: users } = useCompanyUsers(companyId)
  const update = useUpdateCompany(companyId)

  if (isPending) return <Skeleton className="h-64 w-full" />
  if (isError) return <p className="text-destructive">No se pudo cargar la empresa.</p>

  return (
    <>
      <Link to="/admin/empresas" className="text-sm text-muted-foreground hover:underline">
        ← Empresas
      </Link>
      <PageHeader title={company.name}>
        <div className="flex items-center gap-2">
          <CompanyStatusBadge status={company.status} />
          <CompanyStatusButton company={company} />
        </div>
      </PageHeader>
      <Card>
        <CardHeader>
          <CardTitle>Datos</CardTitle>
        </CardHeader>
        <CardContent>
          <CompanyForm
            key={company.id}
            company={company}
            withTaxIdentifier
            onSubmit={update.mutateAsync}
          />
        </CardContent>
      </Card>
      <Card>
        <CardHeader className="flex flex-row items-center justify-between">
          <CardTitle>Usuarios</CardTitle>
          <CreateAdminDialog companyId={company.id} />
        </CardHeader>
        <CardContent>
          <Table>
            <TableHeader>
              <TableRow>
                <TableHead>Nombre</TableHead>
                <TableHead>Email</TableHead>
                <TableHead>Rol</TableHead>
                <TableHead>Estado</TableHead>
              </TableRow>
            </TableHeader>
            <TableBody>
              {users?.map((user) => (
                <TableRow key={user.id}>
                  <TableCell>{user.name}</TableCell>
                  <TableCell>{user.email}</TableCell>
                  <TableCell>{ROLE_LABELS[user.role]}</TableCell>
                  <TableCell>{USER_STATUS_LABELS[user.status]}</TableCell>
                </TableRow>
              ))}
              {users?.length === 0 && (
                <TableRow>
                  <TableCell colSpan={4} className="text-center text-muted-foreground">
                    No hay usuarios.
                  </TableCell>
                </TableRow>
              )}
            </TableBody>
          </Table>
        </CardContent>
      </Card>
    </>
  )
}
