import { BrowserRouter, Navigate, Route, Routes } from 'react-router-dom'
import { AuthProvider } from '@/features/auth/AuthProvider'
import { AppShell } from '@/components/AppShell'
import { ProtectedRoute } from '@/components/ProtectedRoute'
import { LandingPage } from '@/pages/LandingPage'
import { RegisterPage } from '@/pages/RegisterPage'
import { LoginPage } from '@/pages/LoginPage'
import { OnboardingPage } from '@/pages/OnboardingPage'
import { DashboardPage } from '@/pages/DashboardPage'
import { ProfileSettingsPage } from '@/pages/ProfileSettingsPage'
import { AssessmentsPage } from '@/pages/AssessmentsPage'
import { AssessmentRunnerPage } from '@/pages/AssessmentRunnerPage'
import { AssessmentResultsPage } from '@/pages/AssessmentResultsPage'
import { CareerIntelligencePage } from '@/pages/CareerIntelligencePage'
import { SkillGapDetailPage } from '@/pages/SkillGapDetailPage'
import { RoadmapPage } from '@/pages/RoadmapPage'
import { RoadmapDetailPage } from '@/pages/RoadmapDetailPage'
import { SkillExplorerPage } from '@/pages/SkillExplorerPage'
import { SkillDetailPage } from '@/pages/SkillDetailPage'
import { CompetencyDashboardPage } from '@/pages/CompetencyDashboardPage'
import { RoadmapHistoryPage } from '@/pages/RoadmapHistoryPage'
import { HealthPage } from '@/pages/HealthPage'

function App() {
  return (
    <BrowserRouter>
      <AuthProvider>
        <AppShell>
          <Routes>
            <Route path="/" element={<LandingPage />} />
            <Route path="/register" element={<RegisterPage />} />
            <Route path="/login" element={<LoginPage />} />
            <Route path="/system" element={<HealthPage />} />

            <Route
              path="/onboarding"
              element={
                <ProtectedRoute>
                  <OnboardingPage />
                </ProtectedRoute>
              }
            />
            <Route
              path="/dashboard"
              element={
                <ProtectedRoute>
                  <DashboardPage />
                </ProtectedRoute>
              }
            />
            <Route
              path="/profile"
              element={
                <ProtectedRoute>
                  <ProfileSettingsPage />
                </ProtectedRoute>
              }
            />
            <Route
              path="/assessments"
              element={
                <ProtectedRoute>
                  <AssessmentsPage />
                </ProtectedRoute>
              }
            />
            <Route
              path="/assessments/:attemptId"
              element={
                <ProtectedRoute>
                  <AssessmentRunnerPage />
                </ProtectedRoute>
              }
            />
            <Route
              path="/assessments/:attemptId/results"
              element={
                <ProtectedRoute>
                  <AssessmentResultsPage />
                </ProtectedRoute>
              }
            />
            <Route
              path="/careers"
              element={
                <ProtectedRoute>
                  <CareerIntelligencePage />
                </ProtectedRoute>
              }
            />
            <Route
              path="/careers/:roleId/gaps"
              element={
                <ProtectedRoute>
                  <SkillGapDetailPage />
                </ProtectedRoute>
              }
            />
            <Route
              path="/roadmap"
              element={
                <ProtectedRoute>
                  <RoadmapPage />
                </ProtectedRoute>
              }
            />
            <Route
              path="/skills"
              element={
                <ProtectedRoute>
                  <SkillExplorerPage />
                </ProtectedRoute>
              }
            />
            <Route
              path="/skills/:skillId"
              element={
                <ProtectedRoute>
                  <SkillDetailPage />
                </ProtectedRoute>
              }
            />
            <Route
              path="/competencies"
              element={
                <ProtectedRoute>
                  <CompetencyDashboardPage />
                </ProtectedRoute>
              }
            />
            <Route
              path="/roadmap/history"
              element={
                <ProtectedRoute>
                  <RoadmapHistoryPage />
                </ProtectedRoute>
              }
            />
            <Route
              path="/roadmap/:id"
              element={
                <ProtectedRoute>
                  <RoadmapDetailPage />
                </ProtectedRoute>
              }
            />

            <Route path="*" element={<Navigate to="/" replace />} />
          </Routes>
        </AppShell>
      </AuthProvider>
    </BrowserRouter>
  )
}

export default App
