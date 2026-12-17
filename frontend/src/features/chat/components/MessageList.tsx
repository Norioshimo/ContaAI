import { Loader2Icon } from 'lucide-react'
import { useEffect, useRef } from 'react'
import { ScrollArea } from '@/components/ui/scroll-area'
import { MessageBubble } from '@/features/chat/components/MessageBubble'
import type { ChatMessage } from '@/features/chat/types/chat.types'

export function MessageList({ messages, waiting }: { messages: ChatMessage[]; waiting: boolean }) {
  const list = useRef<HTMLUListElement>(null)

  // Se mueve solo el área de mensajes: `scrollIntoView` arrastraría también la página.
  useEffect(() => {
    const viewport = list.current?.closest('[data-slot="scroll-area-viewport"]')
    if (viewport) viewport.scrollTop = viewport.scrollHeight
  }, [messages.length, waiting])

  return (
    // Radix envuelve el contenido en una `display: table`, que ignora los anchos máximos.
    <ScrollArea className="min-h-0 flex-1 [&_[data-slot=scroll-area-viewport]>div]:!block">
      <ul ref={list} aria-live="polite" className="grid gap-4 pr-3 pb-2">
        {messages.map((message) => (
          <MessageBubble key={message.id} message={message} />
        ))}
        {waiting && (
          <li role="status" className="flex items-center gap-2 text-sm text-muted-foreground">
            <Loader2Icon className="size-4 animate-spin" />
            Buscando en tus documentos…
          </li>
        )}
      </ul>
    </ScrollArea>
  )
}
