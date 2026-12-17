import { InfoIcon } from 'lucide-react'
import { SourceChips } from '@/features/chat/components/SourceChips'
import type { ChatMessage } from '@/features/chat/types/chat.types'

export function MessageBubble({ message }: { message: ChatMessage }) {
  const isUser = message.role === 'USER'
  const ungrounded = message.grounded === false

  const tone = isUser
    ? 'bg-primary text-primary-foreground'
    : ungrounded
      ? 'border border-dashed text-muted-foreground'
      : 'bg-muted'

  return (
    <li className={`flex flex-col gap-1.5 ${isUser ? 'items-end' : 'items-start'}`}>
      <div className={`flex max-w-[85%] gap-2 rounded-xl px-3 py-2 text-sm ${tone}`}>
        {ungrounded && (
          <InfoIcon
            role="img"
            aria-label="Respuesta sin respaldo en tus documentos"
            className="mt-0.5 size-4 shrink-0"
          />
        )}
        <p className="min-w-0 break-words whitespace-pre-wrap">{message.content}</p>
      </div>
      {!ungrounded && message.sources.length > 0 && <SourceChips sources={message.sources} />}
    </li>
  )
}
