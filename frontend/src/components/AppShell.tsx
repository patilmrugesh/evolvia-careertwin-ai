import { type ReactNode } from 'react'
import { Link, useLocation } from 'react-router-dom'
import { cn } from '@/lib/utils'

interface AppShellProps {
  children: ReactNode
}

/**
 * Application shell – persistent navigation header + main content area.
 *
 * V0.1: Header with brand name and nav link to health status page.
 * Future milestones will add auth-aware navigation, profile menu,
 * and sidebar layout as features are implemented.
 */
export function AppShell({ children }: AppShellProps) {
  const location = useLocation()

  const navLinks = [
    { label: 'System', href: '/' },
  ]

  return (
    <div className="min-h-screen bg-background text-foreground flex flex-col">
      {/* ── Header ─────────────────────────────────────────────────── */}
      <header className="border-b border-border bg-card sticky top-0 z-50">
        <div className="max-w-7xl mx-auto px-4 sm:px-6 lg:px-8">
          <div className="flex h-16 items-center justify-between">
            {/* Brand */}
            <Link to="/" className="flex items-center gap-2 group">
              <div className="flex h-8 w-8 items-center justify-center rounded-lg bg-primary text-primary-foreground font-bold text-sm">
                E
              </div>
              <div className="flex flex-col leading-tight">
                <span className="font-semibold text-sm text-foreground group-hover:text-primary transition-colors">
                  Evolvia
                </span>
                <span className="text-xs text-muted-foreground">CareerTwin AI</span>
              </div>
            </Link>

            {/* Nav */}
            <nav className="flex items-center gap-1">
              {navLinks.map(link => (
                <Link
                  key={link.href}
                  to={link.href}
                  className={cn(
                    'px-3 py-1.5 rounded-md text-sm font-medium transition-colors',
                    location.pathname === link.href
                      ? 'bg-primary/10 text-primary'
                      : 'text-muted-foreground hover:text-foreground hover:bg-muted'
                  )}
                >
                  {link.label}
                </Link>
              ))}
            </nav>

            {/* V0.2: Auth buttons go here */}
            <div className="flex items-center gap-2">
              <span className="text-xs text-muted-foreground px-2 py-1 rounded-full border border-border bg-muted">
                v0.1 · Foundation
              </span>
            </div>
          </div>
        </div>
      </header>

      {/* ── Main content ───────────────────────────────────────────── */}
      <main className="flex-1 max-w-7xl w-full mx-auto px-4 sm:px-6 lg:px-8 py-8">
        {children}
      </main>

      {/* ── Footer ─────────────────────────────────────────────────── */}
      <footer className="border-t border-border py-4">
        <div className="max-w-7xl mx-auto px-4 sm:px-6 lg:px-8">
          <p className="text-xs text-center text-muted-foreground">
            Evolvia – CareerTwin AI · V0.1 Foundation
          </p>
        </div>
      </footer>
    </div>
  )
}

