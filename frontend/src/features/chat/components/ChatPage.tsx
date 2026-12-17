import { zodResolver } from '@hookform/resolvers/zod'
import { useNavigate, useParams } from '@tanstack/react-router'
import { MessagesSquareIcon } from 'lucide-react'
import { useEffect, useState } from 'react'
import { useForm } from 'react-hook-form'
import { PageHeader } from '@/components/common/PageHeader'
import { Button } from '@/components/ui/button'
import {
  Sheet,
  SheetContent,
  SheetHeader,
  SheetTitle,
  SheetTrigger,
} from '@/components/ui/sheet'
import { Skeleton } from '@/components/ui/skeleton'
import { getProblem, toastError } from '@/lib/problem-detail'
import { ChatInput } from '@/features/chat/components/ChatInput'
import { ConversationList } from '@/features/chat/components/ConversationList'
import { MessageList } from '@/features/chat/components/MessageList'
import { ModelSelect } from '@/features/chat/components/ModelSelect'
import { useAnswerModel } from '@/features/chat/hooks/use-answer-model'
import {
  useConversation,
  useCreateConversation,
  useIsSending,
  useSendMessage,
} from '@/features/chat/hooks/use-conversations'
import { sendMessageSchema, type SendMessageInput } from '@/features/chat/schemas/chat.schema'

const EXAMPLE_QUESTIONS = [
  '¿Cuál es el total de la última factura?',
  '¿Qué plazos de pago aparecen en mis documentos?',
  'Resume las obligaciones tributarias mencionadas',
]

const NOT_FOUND = 'CONVERSATION_NOT_FOUND'

export function ChatPage() {
  const { conversationId } = useParams({ strict: false })
  // La key reinicia el input y el borrador al cambiar de conversación.
  return <Chat key={conversationId ?? 'new'} conversationId={conversationId} />
}

function Chat({ conversationId }: { conversationId: string | undefined }) {
  'use no memo' // React Hook Form muta `formState` y el compilador podría no repintar.
  const navigate = useNavigate()
  const [listOpen, setListOpen] = useState(false)
  // Conversación creada desde /asistente cuya URL todavía no cambió. Si el envío falla, el
  // reintento la reutiliza en lugar de crear otra.
  const [draftId, setDraftId] = useState<string>()
  const activeId = conversationId ?? draftId

  const create = useCreateConversation()
  const send = useSendMessage()
  const answerModel = useAnswerModel()
  const sending = useIsSending(activeId)
  const busy = create.isPending || sending
  const { data, error, isLoading } = useConversation(activeId, sending)

  const form = useForm<SendMessageInput>({
    resolver: zodResolver(sendMessageSchema),
    defaultValues: { question: '' },
  })

  const notFound = getProblem(error)?.code === NOT_FOUND

  const leaveMissing = () => {
    setDraftId(undefined)
    void navigate({ to: '/asistente', replace: true })
  }

  useEffect(() => {
    if (notFound) void navigate({ to: '/asistente', replace: true })
  }, [notFound, navigate])

  const submit = async (question: string) => {
    form.reset()
    let id = activeId
    try {
      id ??= (await create.mutateAsync()).id
    } catch (cause) {
      form.setValue('question', question)
      toastError(cause)
      return
    }
    if (!conversationId) setDraftId(id)

    // Estos callbacks no corren si el usuario ya se fue a otra conversación.
    send.mutate(
      { id, question, model: answerModel.selected },
      {
        onSuccess: () => {
          if (conversationId) return
          void navigate({
            to: '/asistente/$conversationId',
            params: { conversationId: id },
            replace: true,
          })
        },
        onError: (cause) => {
          toastError(cause)
          if (getProblem(cause)?.code === NOT_FOUND) leaveMissing()
          else form.setValue('question', question)
        },
      },
    )
  }

  const messages = data?.messages ?? []
  const empty = !isLoading && !error && !busy && messages.length === 0

  return (
    <div className="flex h-[calc(100dvh-12rem)] min-h-96 flex-col gap-4 md:h-[calc(100dvh-3rem)]">
      <PageHeader title="Asistente">
        <Sheet open={listOpen} onOpenChange={setListOpen}>
          <SheetTrigger asChild>
            <Button variant="outline" size="sm" className="md:hidden">
              <MessagesSquareIcon />
              Conversaciones
            </Button>
          </SheetTrigger>
          <SheetContent side="left" aria-describedby={undefined}>
            <SheetHeader>
              <SheetTitle>Conversaciones</SheetTitle>
            </SheetHeader>
            <div className="flex min-h-0 flex-1 flex-col px-4 pb-4">
              <ConversationList activeId={conversationId} onNavigate={() => setListOpen(false)} />
            </div>
          </SheetContent>
        </Sheet>
      </PageHeader>

      <div className="flex min-h-0 flex-1 gap-4">
        <aside className="hidden w-64 shrink-0 flex-col border-r pr-3 md:flex">
          <ConversationList activeId={conversationId} />
        </aside>

        <section aria-label="Mensajes" className="flex min-w-0 flex-1 flex-col gap-3">
          {isLoading && !busy ? (
            <Skeleton className="min-h-0 flex-1" />
          ) : empty ? (
            <div className="flex min-h-0 flex-1 flex-col items-center justify-center gap-3 overflow-y-auto text-center">
              <p className="text-muted-foreground">
                Haz una pregunta sobre los documentos de tu empresa.
              </p>
              {EXAMPLE_QUESTIONS.map((question) => (
                <Button
                  key={question}
                  variant="outline"
                  className="h-auto py-2 whitespace-normal"
                  onClick={() => void submit(question)}
                >
                  {question}
                </Button>
              ))}
            </div>
          ) : (
            <MessageList messages={messages} waiting={busy} />
          )}
          <div className="flex justify-end">
            <ModelSelect {...answerModel} />
          </div>
          <ChatInput
            form={form}
            disabled={busy || isLoading}
            onSend={(question) => void submit(question)}
          />
        </section>
      </div>
    </div>
  )
}
