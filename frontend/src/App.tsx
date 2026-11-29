import { BrowserRouter, Route, Routes } from 'react-router-dom'
import { AppShell } from '@/components/AppShell'
import { DashboardPlaceholderPage } from '@/pages/DashboardPlaceholderPage'
import { HealthPage } from '@/pages/HealthPage'

/**
 * Root application component.
 *
 * V0.1 routing:
 * - /          → HealthPage (backend connectivity status)
 * - /dashboard → Placeholder (shows feature scope; implemented in V0.5)
 *
 * React Router is introduced now so the routing structure is established
 * early and each milestone adds routes incrementally.
 */
function App() {
  return (
    <BrowserRouter>
      <AppShell>
        <Routes>
          <Route path="/" element={<HealthPage />} />
          <Route path="/dashboard" element={<DashboardPlaceholderPage />} />
          {/* Additional routes added in future milestones */}
        </Routes>
      </AppShell>
    </BrowserRouter>
  )
}

export default App
