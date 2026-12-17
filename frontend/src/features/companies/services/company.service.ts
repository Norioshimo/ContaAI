import { http } from '@/lib/http'
import type { Company, UpdateMyCompanyRequest } from '@/features/companies/types/company.types'

export const companyService = {
  getMine: async () => (await http.get<Company>('/companies/me')).data,
  updateMine: async (body: UpdateMyCompanyRequest) =>
    (await http.patch<Company>('/companies/me', body)).data,
}
