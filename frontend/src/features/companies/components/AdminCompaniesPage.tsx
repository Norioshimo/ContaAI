import { Link } from '@tanstack/react-router'
import { useState } from 'react'
import { PageHeader } from '@/components/common/PageHeader'
import { Pagination } from '@/components/common/Pagination'
import { Input } from '@/components/ui/input'
import {
  Table,
  TableBody,
  TableCell,
  TableHead,
  TableHeader,
  TableRow,
} from '@/components/ui/table'
import { useDebounce } from '@/hooks/use-debounce'
import {
  CompanyStatusBadge,
  CompanyStatusButton,
} from '@/features/companies/components/CompanyStatusButton'
import { CreateCompanyDialog } from '@/features/companies/components/CreateCompanyDialog'
import { useAdminCompanies } from '@/features/companies/hooks/use-companies'

export function AdminCompaniesPage() {
  const [page, setPage] = useState(0)
  const [search, setSearch] = useState('')
  const q = useDebounce(search.trim(), 300)
  const { data, isPending } = useAdminCompanies({ page, size: 20, q: q || undefined })

  return (
    <>
      <PageHeader title="Empresas">
        <CreateCompanyDialog />
      </PageHeader>
      <Input
        type="search"
        aria-label="Buscar empresas"
        placeholder="Buscar por nombre, razón social o identificador"
        className="max-w-sm"
        value={search}
        onChange={(event) => {
          setSearch(event.target.value)
          setPage(0)
        }}
      />
      <Table>
        <TableHeader>
          <TableRow>
            <TableHead>Nombre</TableHead>
            <TableHead>Identificador fiscal</TableHead>
            <TableHead>Usuarios</TableHead>
            <TableHead>Estado</TableHead>
            <TableHead className="text-right">Acciones</TableHead>
          </TableRow>
        </TableHeader>
        <TableBody>
          {data?.content.map((company) => (
            <TableRow key={company.id}>
              <TableCell>
                <Link
                  to="/admin/empresas/$companyId"
                  params={{ companyId: company.id }}
                  className="font-medium underline-offset-4 hover:underline"
                >
                  {company.name}
                </Link>
              </TableCell>
              <TableCell>{company.taxIdentifier ?? '—'}</TableCell>
              <TableCell>{company.userCount}</TableCell>
              <TableCell>
                <CompanyStatusBadge status={company.status} />
              </TableCell>
              <TableCell className="text-right">
                <CompanyStatusButton company={company} />
              </TableCell>
            </TableRow>
          ))}
          {!data?.content.length && (
            <TableRow>
              <TableCell colSpan={5} className="text-center text-muted-foreground">
                {isPending ? 'Cargando…' : 'No hay empresas.'}
              </TableCell>
            </TableRow>
          )}
        </TableBody>
      </Table>
      {data && (
        <Pagination
          page={page}
          totalPages={data.totalPages}
          totalElements={data.totalElements}
          onPageChange={setPage}
        />
      )}
    </>
  )
}
