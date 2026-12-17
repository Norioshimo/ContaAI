import { z } from 'zod'

// Mismos límites y política que las validaciones de Jakarta del backend.

export const requiredText = (max: number) =>
  z
    .string()
    .trim()
    .min(1, 'Este campo es obligatorio')
    .max(max, `Máximo ${max} caracteres`)

export const optionalText = (max: number) =>
  z.string().trim().max(max, `Máximo ${max} caracteres`)

export const emailSchema = z
  .string()
  .trim()
  .min(1, 'Este campo es obligatorio')
  .max(254, 'Máximo 254 caracteres')
  .pipe(z.email('Email inválido'))

export const passwordSchema = z
  .string()
  .min(8, 'Mínimo 8 caracteres')
  .max(100, 'Máximo 100 caracteres')
  .regex(/^(?=.*[A-Za-z])(?=.*\d).+$/, 'Debe contener al menos una letra y un número')
