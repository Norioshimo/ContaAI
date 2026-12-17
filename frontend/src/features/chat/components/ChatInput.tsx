import { SendIcon } from 'lucide-react'
import { useEffect, type KeyboardEvent } from 'react'
import { useWatch, type UseFormReturn } from 'react-hook-form'
import { Button } from '@/components/ui/button'
import { Textarea } from '@/components/ui/textarea'
import { QUESTION_MAX_LENGTH, type SendMessageInput } from '@/features/chat/schemas/chat.schema'

const COUNTER_FROM = 1800

interface Props {
  form: UseFormReturn<SendMessageInput>
  disabled: boolean
  onSend: (question: string) => void
}

export function ChatInput({ form, disabled, onSend }: Props) {
  'use no memo' // React Hook Form muta `formState` y el compilador podría no repintar.
  const { register, handleSubmit, control, setFocus, formState } = form
  const length = useWatch({ control, name: 'question' }).length
  const error = formState.errors.question?.message

  // Deshabilitar el textarea le quita el foco: se le devuelve al terminar la respuesta.
  useEffect(() => {
    if (!disabled) setFocus('question')
  }, [disabled, setFocus])

  const submit = handleSubmit(({ question }) => onSend(question))

  const onKeyDown = (event: KeyboardEvent<HTMLTextAreaElement>) => {
    if (event.key !== 'Enter' || event.shiftKey || event.nativeEvent.isComposing) return
    event.preventDefault()
    if (!disabled) void submit()
  }

  return (
    <form onSubmit={submit} noValidate className="grid gap-1">
      <div className="flex items-end gap-2">
        <Textarea
          aria-label="Pregunta"
          aria-invalid={!!error}
          placeholder="Pregunta sobre tus documentos"
          rows={1}
          // 6 líneas más el relleno; a partir de ahí se desplaza.
          className="max-h-[10.125rem] min-h-10 resize-none md:max-h-[8.625rem]"
          disabled={disabled}
          onKeyDown={onKeyDown}
          {...register('question')}
        />
        <Button type="submit" size="icon-lg" aria-label="Enviar" disabled={disabled}>
          <SendIcon />
        </Button>
      </div>
      <div className="flex justify-between gap-2 text-xs">
        <p role="alert" className="text-destructive">
          {error}
        </p>
        {length > COUNTER_FROM && (
          <p
            className={length > QUESTION_MAX_LENGTH ? 'text-destructive' : 'text-muted-foreground'}
          >
            {length}/{QUESTION_MAX_LENGTH}
          </p>
        )}
      </div>
    </form>
  )
}
