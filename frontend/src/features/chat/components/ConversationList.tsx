import { Link, useNavigate } from '@tanstack/react-router'
import { EllipsisIcon, PencilIcon, PlusIcon, Trash2Icon } from 'lucide-react'
import { useState } from 'react'
import { Pagination } from '@/components/common/Pagination'
import {
  AlertDialog,
  AlertDialogAction,
  AlertDialogCancel,
  AlertDialogContent,
  AlertDialogDescription,
  AlertDialogFooter,
  AlertDialogHeader,
  AlertDialogTitle,
} from '@/components/ui/alert-dialog'
import { Button } from '@/components/ui/button'
import {
  DropdownMenu,
  DropdownMenuContent,
  DropdownMenuItem,
  DropdownMenuTrigger,
} from '@/components/ui/dropdown-menu'
import { Skeleton } from '@/components/ui/skeleton'
import { toastError } from '@/lib/problem-detail'
import { RenameConversationDialog } from '@/features/chat/components/RenameConversationDialog'
import { useConversations, useDeleteConversation } from '@/features/chat/hooks/use-conversations'
import type { ConversationSummary } from '@/features/chat/types/chat.types'

interface Props {
  activeId: string | undefined
  /** Cierra el panel en móvil al elegir una conversación. */
  onNavigate?: () => void
}

const titleOf = (conversation: ConversationSummary) => conversation.title ?? 'Sin título'

export function ConversationList({ activeId, onNavigate }: Props) {
  const [page, setPage] = useState(0)
  const [renaming, setRenaming] = useState<ConversationSummary | null>(null)
  const [deleting, setDeleting] = useState<ConversationSummary | null>(null)
  const { data, isPending } = useConversations(page)
  const remove = useDeleteConversation()
  const navigate = useNavigate()

  const confirmDelete = async (id: string) => {
    try {
      await remove.mutateAsync(id)
      if (id === activeId) await navigate({ to: '/asistente' })
    } catch (error) {
      toastError(error)
    }
  }

  return (
    <div className="flex min-h-0 flex-1 flex-col gap-2">
      <Button asChild variant="outline">
        <Link to="/asistente" onClick={onNavigate}>
          <PlusIcon />
          Nueva conversación
        </Link>
      </Button>

      <ul aria-label="Conversaciones" className="grid min-h-0 flex-1 content-start gap-1 overflow-y-auto">
        {isPending && <Skeleton className="h-24 w-full" />}
        {data?.content.length === 0 && (
          <li className="px-2 py-1 text-sm text-muted-foreground">Todavía no hay conversaciones.</li>
        )}
        {data?.content.map((conversation) => (
          <li
            key={conversation.id}
            className={`flex min-w-0 items-center gap-1 rounded-lg hover:bg-muted ${conversation.id === activeId ? 'bg-muted font-medium' : ''}`}
          >
            <Link
              to="/asistente/$conversationId"
              params={{ conversationId: conversation.id }}
              onClick={onNavigate}
              className="min-w-0 flex-1 truncate px-2 py-1.5 text-sm"
            >
              {titleOf(conversation)}
            </Link>
            <DropdownMenu>
              <DropdownMenuTrigger asChild>
                <Button
                  variant="ghost"
                  size="icon-sm"
                  aria-label={`Opciones de ${titleOf(conversation)}`}
                >
                  <EllipsisIcon />
                </Button>
              </DropdownMenuTrigger>
              <DropdownMenuContent align="end" className="w-40">
                <DropdownMenuItem onSelect={() => setRenaming(conversation)}>
                  <PencilIcon />
                  Renombrar
                </DropdownMenuItem>
                <DropdownMenuItem variant="destructive" onSelect={() => setDeleting(conversation)}>
                  <Trash2Icon />
                  Eliminar
                </DropdownMenuItem>
              </DropdownMenuContent>
            </DropdownMenu>
          </li>
        ))}
      </ul>

      {data && data.totalPages > 1 && (
        <Pagination
          page={page}
          totalPages={data.totalPages}
          totalElements={data.totalElements}
          onPageChange={setPage}
        />
      )}

      {renaming && (
        <RenameConversationDialog conversation={renaming} onClose={() => setRenaming(null)} />
      )}

      {deleting && (
        <AlertDialog open onOpenChange={(open) => !open && setDeleting(null)}>
          <AlertDialogContent>
            <AlertDialogHeader>
              <AlertDialogTitle>¿Eliminar la conversación?</AlertDialogTitle>
              <AlertDialogDescription>
                Se borrará «{titleOf(deleting)}» con todos sus mensajes. No se puede deshacer.
              </AlertDialogDescription>
            </AlertDialogHeader>
            <AlertDialogFooter>
              <AlertDialogCancel>Cancelar</AlertDialogCancel>
              <AlertDialogAction onClick={() => void confirmDelete(deleting.id)}>
                Eliminar
              </AlertDialogAction>
            </AlertDialogFooter>
          </AlertDialogContent>
        </AlertDialog>
      )}
    </div>
  )
}
