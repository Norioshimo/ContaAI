export type Role = 'SUPER_ADMIN' | 'ADMIN' | 'MANAGER' | 'USER'

export interface SessionUser {
  id: string
  name: string
  email: string
  role: Role
  companyId: string | null
  companyName: string | null
  mustChangePassword: boolean
}

/** Respuesta de `/auth/login` y `/auth/refresh`. */
export interface AuthResponse {
  accessToken: string
  expiresIn: number
  user: SessionUser
}
