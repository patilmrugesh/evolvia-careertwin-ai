import { Link } from 'react-router-dom'
import { ArrowRight, CheckCircle2, ShieldCheck, UserCheck } from 'lucide-react'
import { useAuth } from '@/features/auth/useAuth'
import { Button } from '@/components/ui/Button'
import { Card, CardContent } from '@/components/ui/Card'

/**
 * Evolvia public landing page.
 * Restraint & honesty: describes what V0.2 actually provides (student account
 * and structured profiling) without fake career scores or unimplemented claims.
 */
export function LandingPage() {
  const { isAuthenticated } = useAuth()

  const capabilities = [
    {
      icon: ShieldCheck,
      title: 'Verified Student Identity',
      description:
        'Create your private student account protected by BCrypt password hashing and short-lived signed JWT sessions.',
    },
    {
      icon: UserCheck,
      title: 'Structured Academic Profile',
      description:
        'Capture your college, engineering branch, academic year, technical interests, and self-reported skills.',
    },
    {
      icon: CheckCircle2,
      title: 'Foundation for CareerTwin',
      description:
        'Your self-reported profile stays strictly separate from upcoming server-graded skill assessments and roadmaps.',
    },
  ]

  return (
    <div className="space-y-16 py-6">
      <section className="max-w-3xl mx-auto text-center space-y-6">
        <span className="inline-flex items-center rounded-full border border-primary/20 bg-primary/10 px-3 py-1 text-xs font-medium text-primary">
          Career Intelligence for Engineering Students
        </span>

        <h1 className="text-4xl sm:text-5xl font-semibold tracking-tight text-foreground leading-tight">
          Build your structured engineering career profile.
        </h1>

        <p className="text-base sm:text-lg text-muted-foreground leading-relaxed max-w-2xl mx-auto">
          Evolvia connects your academic background, technical interests, and career goals into a
          persistent CareerTwin foundation—designed for transparent, evidence-based career guidance.
        </p>

        <div className="flex flex-wrap items-center justify-center gap-3 pt-2">
          {isAuthenticated ? (
            <Link to="/dashboard">
              <Button size="lg">
                Go to Dashboard
                <ArrowRight className="h-4 w-4" />
              </Button>
            </Link>
          ) : (
            <>
              <Link to="/register">
                <Button size="lg">
                  Create Student Account
                  <ArrowRight className="h-4 w-4" />
                </Button>
              </Link>
              <Link to="/login">
                <Button variant="outline" size="lg">
                  Sign in
                </Button>
              </Link>
            </>
          )}
        </div>
      </section>

      <section className="grid grid-cols-1 md:grid-cols-3 gap-6">
        {capabilities.map((item) => {
          const Icon = item.icon
          return (
            <Card key={item.title}>
              <CardContent className="p-6 space-y-3">
                <div className="h-9 w-9 rounded-lg bg-primary/10 text-primary flex items-center justify-center">
                  <Icon className="h-5 w-5" />
                </div>
                <h2 className="text-base font-semibold text-foreground">{item.title}</h2>
                <p className="text-sm text-muted-foreground leading-relaxed">{item.description}</p>
              </CardContent>
            </Card>
          )
        })}
      </section>
    </div>
  )
}

