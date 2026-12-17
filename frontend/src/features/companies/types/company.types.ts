import type { Role } from '@/types/session'

export type CompanyStatus = 'ACTIVE' | 'SUSPENDED'

export interface Company {
  id: string
  name: string
  legalName: string | null
  taxIdentifier: string | null
  status: CompanyStatus
}

export interface AdminCompany extends Company {
  userCount: number
  createdAt: string
}

export interface CompanyUser {
  id: string
  name: string
  email: string
  role: Role
  status: 'ACTIVE' | 'DISABLED'
}

export interface UpdateMyCompanyRequest {
  name: string
  legalName: string
}

export interface UpdateCompanyRequest extends UpdateMyCompanyRequest {
  taxIdentifier: string
}

export interface CreateAdminRequest {
  name: string
  email: string
  initialPassword: string
}

export interface CreateCompanyRequest {
  name: string
  legalName?: string
  taxIdentifier?: string
  admin: CreateAdminRequest
}

export interface CompanyListParams {
  page: number
  size: number
  q?: string
}
