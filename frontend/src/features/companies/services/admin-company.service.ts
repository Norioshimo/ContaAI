import { http } from '@/lib/http'
import type { Page } from '@/types/page'
import type {
  AdminCompany,
  CompanyListParams,
  CompanyUser,
  CreateAdminRequest,
  CreateCompanyRequest,
  UpdateCompanyRequest,
} from '@/features/companies/types/company.types'

const BASE = '/admin/companies'

export const adminCompanyService = {
  list: async (params: CompanyListParams) =>
    (await http.get<Page<AdminCompany>>(BASE, { params })).data,
  get: async (id: string) => (await http.get<AdminCompany>(`${BASE}/${id}`)).data,
  create: async (body: CreateCompanyRequest) => (await http.post<AdminCompany>(BASE, body)).data,
  update: async (id: string, body: UpdateCompanyRequest) =>
    (await http.patch<AdminCompany>(`${BASE}/${id}`, body)).data,
  suspend: async (id: string) => (await http.post<AdminCompany>(`${BASE}/${id}/suspend`)).data,
  activate: async (id: string) => (await http.post<AdminCompany>(`${BASE}/${id}/activate`)).data,
  listUsers: async (id: string) => (await http.get<CompanyUser[]>(`${BASE}/${id}/users`)).data,
  createAdmin: async (id: string, body: CreateAdminRequest) => {
    await http.post(`${BASE}/${id}/admins`, body)
  },
}
