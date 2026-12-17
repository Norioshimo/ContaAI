import { Link, type LinkProps } from '@tanstack/react-router'
import type { ReactNode } from 'react'
import { Card, CardContent, CardHeader, CardTitle } from '@/components/ui/card'

interface Props {
  title: string
  value: ReactNode
  /** Destino al hacer clic; sin él la tarjeta no es un enlace. */
  link?: Pick<LinkProps, 'to' | 'search'>
}

export function MetricCard({ title, value, link }: Props) {
  const card = (
    <Card className={link ? 'h-full transition-colors group-hover:bg-muted' : 'h-full'}>
      <CardHeader>
        <CardTitle className="text-sm text-muted-foreground">{title}</CardTitle>
      </CardHeader>
      <CardContent className="text-3xl font-semibold tabular-nums">{value}</CardContent>
    </Card>
  )

  if (!link) return card

  return (
    <Link
      {...link}
      className="group rounded-xl focus-visible:outline-2 focus-visible:outline-offset-2 focus-visible:outline-ring"
    >
      {card}
    </Link>
  )
}
