import { Link } from '@tanstack/react-router'
import { Button } from '@/components/ui/button'
import { Popover, PopoverContent, PopoverTrigger } from '@/components/ui/popover'
import type { MessageSource } from '@/features/chat/types/chat.types'

export function SourceChips({ sources }: { sources: MessageSource[] }) {
  return (
    <ul aria-label="Fuentes" className="flex flex-wrap gap-1.5">
      {sources.map((source) => (
        <li key={source.ref} className="max-w-full">
          <Popover>
            <PopoverTrigger asChild>
              <Button variant="outline" size="sm" className="max-w-full">
                <span className="truncate">
                  [{source.ref}] {source.filename}
                  {source.pageNumber !== null && ` · p. ${source.pageNumber}`}
                </span>
              </Button>
            </PopoverTrigger>
            <PopoverContent align="start" className="w-80 max-w-[calc(100vw-2rem)]">
              <p className="max-h-60 overflow-y-auto break-words whitespace-pre-wrap">
                {source.excerpt}
              </p>
              {source.documentId ? (
                <Link
                  to="/documentos/$documentId"
                  params={{ documentId: source.documentId }}
                  className="font-medium underline"
                >
                  Ver documento
                </Link>
              ) : (
                <span aria-disabled="true" className="text-muted-foreground">
                  Documento eliminado
                </span>
              )}
            </PopoverContent>
          </Popover>
        </li>
      ))}
    </ul>
  )
}
