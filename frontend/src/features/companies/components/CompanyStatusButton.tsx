import { toast } from 'sonner'
import {
  AlertDialog,
  AlertDialogAction,
  AlertDialogCancel,
  AlertDialogContent,
  AlertDialogDescription,
  AlertDialogFooter,
  AlertDialogHeader,
  AlertDialogTitle,
  AlertDialogTrigger,
} from '@/components/ui/alert-dialog'
import { Badge } from '@/components/ui/badge'
import { Button } from '@/components/ui/button'
import { toastError } from '@/lib/problem-detail'
import { useSetCompanyStatus } from '@/features/companies/hooks/use-companies'
import type { AdminCompany, CompanyStatus } from '@/features/companies/types/company.types'

export function CompanyStatusBadge({ status }: { status: CompanyStatus }) {
  return (
    <Badge variant={status === 'ACTIVE' ? 'secondary' : 'destructive'}>
      {status === 'ACTIVE' ? 'Activa' : 'Suspendida'}
    </Badge>
  )
}

export function CompanyStatusButton({ company }: { company: AdminCompany }) {
  const setStatus = useSetCompanyStatus()
  const activate = company.status === 'SUSPENDED'
  const label = activate ? 'Activar' : 'Suspender'

  const confirm = () =>
    setStatus.mutate(
      { id: company.id, active: activate },
      {
        onSuccess: () => toast.success(activate ? 'Empresa activada' : 'Empresa suspendida'),
        onError: toastError,
      },
    )

  return (
    <AlertDialog>
      <AlertDialogTrigger asChild>
        <Button variant={activate ? 'outline' : 'destructive'} size="sm" disabled={setStatus.isPending}>
          {label}
        </Button>
      </AlertDialogTrigger>
      <AlertDialogContent>
        <AlertDialogHeader>
          <AlertDialogTitle>
            ¿{label} {company.name}?
          </AlertDialogTitle>
          <AlertDialogDescription>
            {activate
              ? 'Sus usuarios podrán volver a iniciar sesión.'
              : 'Sus usuarios no podrán iniciar sesión hasta que se active de nuevo.'}
          </AlertDialogDescription>
        </AlertDialogHeader>
        <AlertDialogFooter>
          <AlertDialogCancel>Cancelar</AlertDialogCancel>
          <AlertDialogAction onClick={confirm}>{label}</AlertDialogAction>
        </AlertDialogFooter>
      </AlertDialogContent>
    </AlertDialog>
  )
}
