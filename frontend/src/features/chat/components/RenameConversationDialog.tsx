import { zodResolver } from '@hookform/resolvers/zod'
import { useForm } from 'react-hook-form'
import { FormField } from '@/components/forms/FormField'
import { Button } from '@/components/ui/button'
import { Dialog, DialogContent, DialogHeader, DialogTitle } from '@/components/ui/dialog'
import { handleFormError } from '@/lib/problem-detail'
import { useRenameConversation } from '@/features/chat/hooks/use-conversations'
import {
  renameConversationSchema,
  type RenameConversationInput,
} from '@/features/chat/schemas/chat.schema'
import type { ConversationSummary } from '@/features/chat/types/chat.types'

interface Props {
  conversation: ConversationSummary
  onClose: () => void
}

export function RenameConversationDialog({ conversation, onClose }: Props) {
  return (
    <Dialog open onOpenChange={(open) => !open && onClose()}>
      <DialogContent aria-describedby={undefined}>
        <DialogHeader>
          <DialogTitle>Renombrar conversación</DialogTitle>
        </DialogHeader>
        <RenameForm conversation={conversation} onClose={onClose} />
      </DialogContent>
    </Dialog>
  )
}

function RenameForm({ conversation, onClose }: Props) {
  'use no memo' // React Hook Form muta `formState` y el compilador podría no repintar.
  const rename = useRenameConversation()
  const {
    register,
    handleSubmit,
    setError,
    formState: { errors, isSubmitting },
  } = useForm<RenameConversationInput>({
    resolver: zodResolver(renameConversationSchema),
    defaultValues: { title: conversation.title ?? '' },
  })

  const onSubmit = handleSubmit(async ({ title }) => {
    try {
      await rename.mutateAsync({ id: conversation.id, title })
      onClose()
    } catch (error) {
      handleFormError(error, setError)
    }
  })

  return (
    <form onSubmit={onSubmit} noValidate className="grid gap-4">
      <FormField id="title" label="Título" error={errors.title?.message} {...register('title')} />
      <Button type="submit" disabled={isSubmitting}>
        {isSubmitting ? 'Guardando…' : 'Guardar'}
      </Button>
    </form>
  )
}
