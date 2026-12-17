import { z } from 'zod'

export const QUESTION_MAX_LENGTH = 2000

export const sendMessageSchema = z.object({
  question: z
    .string()
    .trim()
    .min(1, 'Escribe una pregunta')
    .max(QUESTION_MAX_LENGTH, `La pregunta no puede superar los ${QUESTION_MAX_LENGTH} caracteres`),
})

export const renameConversationSchema = z.object({
  title: z
    .string()
    .trim()
    .min(1, 'El título es obligatorio')
    .max(120, 'El título no puede superar los 120 caracteres'),
})

export type SendMessageInput = z.infer<typeof sendMessageSchema>
export type RenameConversationInput = z.infer<typeof renameConversationSchema>
