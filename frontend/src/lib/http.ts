import axios from 'axios'
import { env } from '@/lib/env'

/** Cliente HTTP único. Los services de cada feature lo usan con rutas relativas a /api/v1. */
export const http = axios.create({
  baseURL: `${env.apiUrl.replace(/\/$/, '')}/api/v1`,
  headers: { 'Content-Type': 'application/json' },
})
