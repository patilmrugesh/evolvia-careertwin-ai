import { Link } from 'react-router-dom'
import { cn } from '@/lib/utils'

/**
 * Placeholder page shown at /dashboard.
 *
 * Purpose: demonstrates the routing structure is in place
 * and shows future feature scope to the user.
 * Actual dashboard implementation is scoped to V0.5.
 */
export function DashboardPlaceholderPage() {
  const upcomingFeatures = [
    { milestone: 'V0.2', feature: 'Register & Login', desc: 'Secure JWT authentication' },
    { milestone: 'V0.3', feature: 'Technical Assessment', desc: 'Server-graded skill quiz' },
    { milestone: 'V0.4', feature: 'Career Ranking', desc: 'Deterministic skill-match scoring' },
    { milestone: 'V0.5', feature: 'Roadmap & Dashboard', desc: 'Personalised learning plan' },
  ]

  return (
    <div className="max-w-2xl mx-auto space-y-6">
      <div className="space-y-1">
        <h1 className="text-2xl font-semibold text-foreground">Dashboard</h1>
        <p className="text-sm text-muted-foreground">
          This page will show your career profile, latest assessment, and roadmap.
          It is implemented in milestone V0.5.
        </p>
      </div>

      <div className="rounded-xl border border-border bg-card p-6 space-y-4">
        <p className="text-sm font-medium text-muted-foreground uppercase tracking-wide">
          Upcoming milestones
        </p>
        <div className="space-y-3">
          {upcomingFeatures.map(item => (
            <div key={item.milestone} className="flex items-start gap-3">
              <span className={cn(
                'inline-flex items-center rounded-full px-2 py-0.5 text-xs font-medium shrink-0',
                'bg-primary/10 text-primary'
              )}>
                {item.milestone}
              </span>
              <div>
                <p className="text-sm font-medium text-foreground">{item.feature}</p>
                <p className="text-xs text-muted-foreground">{item.desc}</p>
              </div>
            </div>
          ))}
        </div>
      </div>

      <Link
        to="/"
        className={cn(
          'inline-flex items-center gap-2 px-4 py-2 rounded-lg text-sm font-medium transition-colors',
          'border border-border text-foreground hover:bg-muted',
          'focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-ring focus-visible:ring-offset-2'
        )}
      >
        ← Back to System Status
      </Link>
    </div>
  )
}

