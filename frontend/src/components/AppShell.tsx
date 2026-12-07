import { type ReactNode } from 'react'
import { Link, useLocation, useNavigate } from 'react-router-dom'
import { LogOut, User } from 'lucide-react'
import { cn } from '@/lib/utils'
import { useAuth } from '@/features/auth/useAuth'
import { Button } from '@/components/ui/Button'

interface AppShellProps {
  children: ReactNode
}

/**
 * Persistent SaaS application shell.
 * Shows only implemented routes for V0.2 (no links to future-milestone pages).
 */
export function AppShell({ children }: AppShellProps) {
  const location = useLocation()
  const navigate = useNavigate()
  const { isAuthenticated, profile, email, logout } = useAuth()

  function handleLogout() {
    logout()
    navigate('/login', { replace: true })
  }

  const navLinks = isAuthenticated
    ? [
      { label: 'Dashboard', href: '/dashboard' },
      { label: 'Mastery', href: '/competencies' },
      { label: 'Skill Explorer', href: '/skills' },
      { label: 'Assessments', href: '/assessments' },
      { label: 'Career Match', href: '/careers' },
      { label: 'Learning Roadmap', href: '/roadmap' },
      { label: 'Profile', href: '/profile' },
    ]
    : [{ label: 'Home', href: '/' }]

  return (
    <div className="min-h-screen bg-background text-foreground flex flex-col">
      <header className="border-b border-border bg-card/95 backdrop-blur-xs sticky top-0 z-50">
        <div className="max-w-6xl mx-auto px-4 sm:px-6 lg:px-8">
          <div className="flex h-16 items-center justify-between gap-3">
            <Link to={isAuthenticated ? '/dashboard' : '/'} className="flex items-center gap-2.5 group shrink-0">
              <div className="flex h-8 w-8 items-center justify-center rounded-lg bg-primary text-primary-foreground font-semibold text-sm">
                E
              </div>
              <div className="flex flex-col leading-tight">
                <span className="font-semibold text-sm text-foreground group-hover:text-primary transition-colors">
                  Evolvia
                </span>
                <span className="text-xs text-muted-foreground">CareerTwin AI</span>
              </div>
            </Link>

            <nav aria-label="Primary navigation" className="hidden lg:flex items-center gap-1">
              {navLinks.map((link) => (
                <Link
                  key={link.href}
                  to={link.href}
                  className={cn(
                    'px-3 py-1.5 rounded-md text-sm font-medium transition-colors whitespace-nowrap',
                    location.pathname === link.href
                      ? 'bg-primary/10 text-primary'
                      : 'text-muted-foreground hover:text-foreground hover:bg-muted'
                  )}
                >
                  {link.label}
                </Link>
              ))}
            </nav>

            <div className="flex items-center gap-2 shrink-0">
              {isAuthenticated ? (
                <>
                  <span className="hidden sm:inline-flex items-center gap-1.5 text-xs text-muted-foreground px-2.5 py-1 rounded-md bg-muted max-w-44 truncate">
                    <User className="h-3.5 w-3.5 shrink-0" />
                    <span className="truncate">{profile?.fullName ?? email}</span>
                  </span>
                  <Button variant="ghost" size="sm" onClick={handleLogout}>
                    <LogOut className="h-4 w-4" />
                    <span className="hidden sm:inline">Sign out</span>
                  </Button>
                </>
              ) : (
                <>
                  <Link to="/login">
                    <Button variant="ghost" size="sm">
                      Sign in
                    </Button>
                  </Link>
                  <Link to="/register">
                    <Button size="sm">Get started</Button>
                  </Link>
                </>
              )}
            </div>
          </div>

          {isAuthenticated && (
            <nav aria-label="Mobile navigation" className="flex lg:hidden flex-wrap items-center gap-1 pb-2.5">
              {navLinks.map((link) => (
                <Link
                  key={link.href}
                  to={link.href}
                  className={cn(
                    'px-2.5 py-1 rounded-md text-xs font-medium transition-colors',
                    location.pathname === link.href
                      ? 'bg-primary/10 text-primary'
                      : 'text-muted-foreground hover:text-foreground hover:bg-muted'
                  )}
                >
                  {link.label}
                </Link>
              ))}
            </nav>
          )}
        </div>
      </header>

      <main className="flex-1 max-w-6xl w-full mx-auto px-4 sm:px-6 lg:px-8 py-10">
        {children}
      </main>

      <footer className="border-t border-border py-5 bg-card/50">
        <div className="max-w-6xl mx-auto px-4 sm:px-6 lg:px-8 flex flex-col sm:flex-row items-center justify-between gap-2 text-xs text-muted-foreground">
          <span>Evolvia – CareerTwin AI · V1.3</span>
          <Link to="/system" className="hover:text-foreground transition-colors">
            System Status
          </Link>
        </div>
      </footer>
    </div>
  )
}
