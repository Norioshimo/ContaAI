import { getRouteApi, Link } from '@tanstack/react-router'
import { createColumnHelper, tableFeatures, useTable } from '@tanstack/react-table'
import { useEffect, useEffectEvent, useState } from 'react'
import { DocumentStatusBadge } from '@/components/common/DocumentStatusBadge'
import { PageHeader } from '@/components/common/PageHeader'
import { Pagination } from '@/components/common/Pagination'
import { Button } from '@/components/ui/button'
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
import { formatDateTime } from '@/lib/format-date'
import { DOCUMENT_STATUS_LABELS } from '@/lib/labels'
import { useSessionStore } from '@/stores/session.store'
import { formatFileSize } from '@/features/documents/components/format'
import { UploadDialog } from '@/features/documents/components/UploadDialog'
import { useDocuments } from '@/features/documents/hooks/use-documents'
import type { DocumentSearch } from '@/features/documents/schemas/document.schema'
import type { DocumentItem } from '@/features/documents/types/document.types'
import type { DocumentStatus } from '@/types/document-status'

const route = getRouteApi('/app/documentos')

const features = tableFeatures({})
const columnHelper = createColumnHelper<typeof features, DocumentItem>()
const NO_DOCUMENTS: DocumentItem[] = []

const columns = columnHelper.columns([
  columnHelper.accessor('filename', {
    header: 'Nombre',
    cell: ({ row: { original: document } }) => (
      <Link
        to="/documentos/$documentId"
        params={{ documentId: document.id }}
        className="font-medium hover:underline"
      >
        {document.filename}
      </Link>
    ),
  }),
  columnHelper.accessor('fileType', { header: 'Tipo' }),
  columnHelper.accessor('fileSize', {
    header: 'Tamaño',
    cell: (info) => formatFileSize(info.getValue()),
  }),
  columnHelper.accessor('status', {
    header: 'Estado',
    cell: (info) => <DocumentStatusBadge status={info.getValue()} />,
  }),
  columnHelper.accessor('uploadedBy', {
    header: 'Subido por',
    cell: (info) => info.getValue().name ?? '—',
  }),
  columnHelper.accessor('createdAt', {
    header: 'Fecha',
    cell: (info) => formatDateTime(info.getValue()),
  }),
])

export function DocumentsPage() {
  const { page = 0, size = 20, status, q } = route.useSearch()
  const navigate = route.useNavigate()
  const role = useSessionStore((state) => state.user?.role)
  const canUpload = role === 'ADMIN' || role === 'MANAGER'
  const [uploading, setUploading] = useState(false)

  const [search, setSearch] = useState(q ?? '')
  const [syncedQ, setSyncedQ] = useState(q)
  const debounced = useDebounce(search.trim(), 300)

  // La URL cambió desde fuera (atrás, menú lateral): el input debe reflejarlo.
  if (q !== syncedQ) {
    setSyncedQ(q)
    if ((q ?? '') !== debounced) setSearch(q ?? '')
  }

  const setFilters = (changes: DocumentSearch, replace = false) =>
    void navigate({ search: (previous) => ({ ...previous, ...changes }), replace })

  const pushSearch = useEffectEvent((value: string) => {
    if (value !== (q ?? '')) setFilters({ q: value || undefined, page: undefined }, true)
  })
  useEffect(() => pushSearch(debounced), [debounced])

  const { data, isPending } = useDocuments({ page, size, status, q: q || undefined })

  // La paginación la hace el servidor: la tabla solo recibe la página actual.
  const table = useTable({ features, columns, data: data?.content ?? NO_DOCUMENTS })

  return (
    <>
      <PageHeader title="Documentos">
        {canUpload && <Button onClick={() => setUploading(true)}>Cargar documento</Button>}
      </PageHeader>

      <div className="flex flex-wrap gap-2">
        <Input
          type="search"
          aria-label="Buscar documentos"
          placeholder="Buscar por nombre"
          className="max-w-xs"
          value={search}
          onChange={(event) => setSearch(event.target.value)}
        />
        <Select
          value={status ?? 'all'}
          onValueChange={(value) =>
            setFilters({
              status: value === 'all' ? undefined : (value as DocumentStatus),
              page: undefined,
            })
          }
        >
          <SelectTrigger aria-label="Estado" className="min-w-44">
            <SelectValue />
          </SelectTrigger>
          <SelectContent>
            <SelectItem value="all">Todos los estados</SelectItem>
            {Object.entries(DOCUMENT_STATUS_LABELS).map(([value, label]) => (
              <SelectItem key={value} value={value}>
                {label}
              </SelectItem>
            ))}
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
              <TableCell colSpan={columns.length} className="text-center text-muted-foreground">
                {isPending ? 'Cargando…' : 'No hay documentos.'}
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
          onPageChange={(next) => setFilters({ page: next || undefined })}
        />
      )}

      {uploading && <UploadDialog onClose={() => setUploading(false)} />}
    </>
  )
}
