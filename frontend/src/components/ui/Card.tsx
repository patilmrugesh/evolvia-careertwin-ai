import { type ReactNode } from 'react'
import { cn } from '@/lib/utils'

export function Card({ children, className }: { children: ReactNode; className?: string }) {
  return (
    <div className={cn('rounded-xl border border-border bg-card text-card-foreground shadow-xs', className)}>
      {children}
    </div>
  )
}

export function CardHeader({ children, className }: { children: ReactNode; className?: string }) {
  return <div className={cn('p-6 pb-3 space-y-1', className)}>{children}</div>
}

export function CardTitle({ id, children, className }: { id?: string; children: ReactNode; className?: string }) {
  return <h2 id={id} className={cn('text-lg font-semibold tracking-tight text-foreground', className)}>{children}</h2>
}

export function CardDescription({ children, className }: { children: ReactNode; className?: string }) {
  return <p className={cn('text-sm text-muted-foreground', className)}>{children}</p>
}

export function CardContent({ children, className }: { children: ReactNode; className?: string }) {
  return <div className={cn('p-6 pt-3', className)}>{children}</div>
}

