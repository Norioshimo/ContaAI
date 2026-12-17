import { Select, SelectContent, SelectItem, SelectTrigger, SelectValue } from '@/components/ui/select'
import { ROLE_LABELS } from '@/lib/labels'
import { COMPANY_ROLES } from '@/features/users/schemas/user.schema'

interface RoleSelectProps {
  id: string
  value: string
  onChange: (value: string) => void
  /** Agrega la opción «Todos los roles» con valor `all`. */
  withAll?: boolean
}

export function RoleSelect({ id, value, onChange, withAll }: RoleSelectProps) {
  return (
    <Select value={value} onValueChange={onChange}>
      <SelectTrigger id={id} aria-label="Rol" className="w-full min-w-44">
        <SelectValue />
      </SelectTrigger>
      <SelectContent>
        {withAll && <SelectItem value="all">Todos los roles</SelectItem>}
        {COMPANY_ROLES.map((role) => (
          <SelectItem key={role} value={role}>
            {ROLE_LABELS[role]}
          </SelectItem>
        ))}
      </SelectContent>
    </Select>
  )
}
