import { Link } from '@tanstack/react-router'
import { BuildingIcon, FileTextIcon, HouseIcon, MessageSquareIcon, UsersIcon } from 'lucide-react'
import { useSessionStore } from '@/stores/session.store'
import type { Role } from '@/types/session'

const ITEMS = [
  { to: '/', label: 'Inicio', icon: HouseIcon, roles: ['ADMIN', 'MANAGER', 'USER'] },
  { to: '/asistente', label: 'Asistente', icon: MessageSquareIcon, roles: ['ADMIN', 'MANAGER', 'USER'] },
  { to: '/documentos', label: 'Documentos', icon: FileTextIcon, roles: ['ADMIN', 'MANAGER', 'USER'] },
  { to: '/empresa', label: 'Mi empresa', icon: BuildingIcon, roles: ['ADMIN', 'MANAGER', 'USER'] },
  { to: '/usuarios', label: 'Usuarios', icon: UsersIcon, roles: ['ADMIN'] },
  { to: '/admin/empresas', label: 'Empresas', icon: BuildingIcon, roles: ['SUPER_ADMIN'] },
] satisfies { to: string; label: string; icon: typeof HouseIcon; roles: Role[] }[]

export function Sidebar() {
  const role = useSessionStore((state) => state.user?.role)

  return (
    <nav aria-label="Principal" className="flex gap-1 overflow-x-auto md:flex-col">
      {ITEMS.filter((item) => role && (item.roles as Role[]).includes(role)).map(
        ({ to, label, icon: Icon }) => (
          <Link
            key={to}
            to={to}
            activeOptions={{ exact: to === '/' }}
            className="flex items-center gap-2 rounded-lg px-3 py-2 text-sm whitespace-nowrap hover:bg-sidebar-accent data-[status=active]:bg-sidebar-accent data-[status=active]:font-medium"
          >
            <Icon className="size-4" />
            {label}
          </Link>
        ),
      )}
    </nav>
  )
}
