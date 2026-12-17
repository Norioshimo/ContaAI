import { createColumnHelper, tableFeatures, useTable } from '@tanstack/react-table'
import { MoreHorizontalIcon } from 'lucide-react'
import { useMemo, useState } from 'react'
import { toast } from 'sonner'
import { PageHeader } from '@/components/common/PageHeader'
import { Pagination } from '@/components/common/Pagination'
import { Badge } from '@/components/ui/badge'
import { Button } from '@/components/ui/button'
import {
  Dialog,
  DialogContent,
  DialogDescription,
  DialogHeader,
  DialogTitle,
} from '@/components/ui/dialog'
import {
  DropdownMenu,
  DropdownMenuContent,
  DropdownMenuItem,
  DropdownMenuTrigger,
} from '@/components/ui/dropdown-menu'
import { Input } from '@/components/ui/input'
import { Select, SelectContent, SelectItem, SelectTrigger, SelectValue } from '@/components/ui/select'
import {
  Table,
  TableBody,
  TableCell,
  TableHead,
  TableHeader,
  TableRow,
} from '@/components/ui/table'
import { useDebounce } from '@/hooks/use-debounce'
import { ROLE_LABELS, USER_STATUS_LABELS } from '@/lib/labels'
import { toastError } from '@/lib/problem-detail'
import { ResetPasswordDialog } from '@/features/users/components/ResetPasswordDialog'
import { RoleSelect } from '@/features/users/components/RoleSelect'
import { UserForm } from '@/features/users/components/UserForm'
import { useSetUserStatus, useUsers } from '@/features/users/hooks/use-users'
import type { CompanyRole, User, UserStatus } from '@/features/users/types/user.types'

const features = tableFeatures({})
const columnHelper = createColumnHelper<typeof features, User>()
const NO_USERS: User[] = []

type DialogState =
  | { type: 'create' }
  | { type: 'edit'; user: User }
  | { type: 'reset'; user: User }
  | null

export function UsersPage() {
  const [page, setPage] = useState(0)
  const [search, setSearch] = useState('')
  const [role, setRole] = useState('all')
  const [status, setStatus] = useState('all')
  const [dialog, setDialog] = useState<DialogState>(null)
  const q = useDebounce(search.trim(), 300)

  const { data, isPending } = useUsers({
    page,
    size: 20,
    q: q || undefined,
    role: role === 'all' ? undefined : (role as CompanyRole),
    status: status === 'all' ? undefined : (status as UserStatus),
  })
  const { mutate: setUserStatus } = useSetUserStatus()

  const columns = useMemo(() => {
    const toggle = (user: User) => {
      const enabled = user.status === 'DISABLED'
      setUserStatus(
        { id: user.id, enabled },
        {
          onSuccess: () => toast.success(enabled ? 'Usuario habilitado' : 'Usuario deshabilitado'),
          onError: toastError,
        },
      )
    }

    return columnHelper.columns([
      columnHelper.accessor('name', { header: 'Nombre' }),
      columnHelper.accessor('email', { header: 'Email' }),
      columnHelper.accessor('role', {
        header: 'Rol',
        cell: (info) => ROLE_LABELS[info.getValue()],
      }),
      columnHelper.accessor('status', {
        header: 'Estado',
        cell: (info) => (
          <Badge variant={info.getValue() === 'ACTIVE' ? 'secondary' : 'destructive'}>
            {USER_STATUS_LABELS[info.getValue()]}
          </Badge>
        ),
      }),
      columnHelper.display({
        id: 'actions',
        header: () => <span className="sr-only">Acciones</span>,
        cell: ({ row: { original: user } }) => (
          <DropdownMenu>
            <DropdownMenuTrigger asChild>
              <Button variant="ghost" size="icon-sm" aria-label={`Acciones de ${user.name}`}>
                <MoreHorizontalIcon />
              </Button>
            </DropdownMenuTrigger>
            <DropdownMenuContent align="end" className="w-52">
              <DropdownMenuItem onSelect={() => setDialog({ type: 'edit', user })}>
                Editar
              </DropdownMenuItem>
              <DropdownMenuItem onSelect={() => setDialog({ type: 'reset', user })}>
                Restablecer contraseña
              </DropdownMenuItem>
              <DropdownMenuItem onSelect={() => toggle(user)}>
                {user.status === 'ACTIVE' ? 'Deshabilitar' : 'Habilitar'}
              </DropdownMenuItem>
            </DropdownMenuContent>
          </DropdownMenu>
        ),
      }),
    ])
  }, [setUserStatus])

  // La paginación la hace el servidor: la tabla solo recibe la página actual.
  const table = useTable({ features, columns, data: data?.content ?? NO_USERS })
  const close = () => setDialog(null)

  return (
    <>
      <PageHeader title="Usuarios">
        <Button onClick={() => setDialog({ type: 'create' })}>Nuevo usuario</Button>
      </PageHeader>

      <div className="flex flex-wrap gap-2">
        <Input
          type="search"
          aria-label="Buscar usuarios"
          placeholder="Buscar por nombre o email"
          className="max-w-xs"
          value={search}
          onChange={(event) => {
            setSearch(event.target.value)
            setPage(0)
          }}
        />
        <div>
          <RoleSelect
            id="roleFilter"
            withAll
            value={role}
            onChange={(value) => {
              setRole(value)
              setPage(0)
            }}
          />
        </div>
        <Select
          value={status}
          onValueChange={(value) => {
            setStatus(value)
            setPage(0)
          }}
        >
          <SelectTrigger aria-label="Estado" className="min-w-44">
            <SelectValue />
          </SelectTrigger>
          <SelectContent>
            <SelectItem value="all">Todos los estados</SelectItem>
            <SelectItem value="ACTIVE">Activos</SelectItem>
            <SelectItem value="DISABLED">Deshabilitados</SelectItem>
          </SelectContent>
        </Select>
      </div>

      <Table>
        <TableHeader>
          {table.getHeaderGroups().map((group) => (
            <TableRow key={group.id}>
              {group.headers.map((header) => (
                <TableHead key={header.id}>
                  {header.isPlaceholder ? null : <table.FlexRender header={header} />}
                </TableHead>
              ))}
            </TableRow>
          ))}
        </TableHeader>
        <TableBody>
          {table.getRowModel().rows.map((row) => (
            <TableRow key={row.original.id}>
              {row.getAllCells().map((cell) => (
                <TableCell key={cell.id}>
                  <table.FlexRender cell={cell} />
                </TableCell>
              ))}
            </TableRow>
          ))}
          {!data?.content.length && (
            <TableRow>
              <TableCell colSpan={5} className="text-center text-muted-foreground">
                {isPending ? 'Cargando…' : 'No hay usuarios.'}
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

      {(dialog?.type === 'create' || dialog?.type === 'edit') && (
        <Dialog open onOpenChange={(open) => !open && close()}>
          <DialogContent>
            <DialogHeader>
              <DialogTitle>{dialog.type === 'edit' ? 'Editar usuario' : 'Nuevo usuario'}</DialogTitle>
              <DialogDescription>
                {dialog.type === 'edit'
                  ? 'El email no se puede cambiar.'
                  : 'Deberá cambiar la contraseña al ingresar.'}
              </DialogDescription>
            </DialogHeader>
            <UserForm user={dialog.type === 'edit' ? dialog.user : undefined} onDone={close} />
          </DialogContent>
        </Dialog>
      )}
      {dialog?.type === 'reset' && <ResetPasswordDialog user={dialog.user} onClose={close} />}
    </>
  )
}
