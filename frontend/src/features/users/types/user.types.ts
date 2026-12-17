import type { Role } from '@/types/session'

export type CompanyRole = Exclude<Role, 'SUPER_ADMIN'>
export type UserStatus = 'ACTIVE' | 'DISABLED'

export interface User {
  id: string
  name: string
  email: string
  role: CompanyRole
  status: UserStatus
  mustChangePassword: boolean
  createdAt: string
}

export interface UserListParams {
  page: number
  size: number
  q?: string
  role?: CompanyRole
  status?: UserStatus
}

export interface CreateUserRequest {
  name: string
  email: string
  role: CompanyRole
  initialPassword: string
}

export interface UpdateUserRequest {
  name: string
  role: CompanyRole
}
