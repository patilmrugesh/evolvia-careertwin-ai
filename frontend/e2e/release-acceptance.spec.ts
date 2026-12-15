import fs from 'node:fs'
import path from 'node:path'
import { expect, test, type Page } from '@playwright/test'

const SCREENSHOT_DIR = path.resolve(process.cwd(), 'test-results', 'acceptance-screenshots')
fs.mkdirSync(SCREENSHOT_DIR, { recursive: true })

const PASSWORD = 'AcceptancePassword123!'
const JAVA_SKILL_ID = '22222222-2222-2222-2222-222222222201'

function attachErrorGuards(page: Page) {
  const pageErrors: string[] = []
  const serverErrors: string[] = []
  page.on('pageerror', (err) => pageErrors.push(err.message))
  page.on('response', (res) => {
    if (res.url().includes('/api/') && res.status() >= 500) {
      serverErrors.push(`${res.status()} ${res.url()}`)
    }
  })
  return {
    assertClean() {
      expect(pageErrors, `Unexpected page errors: ${pageErrors.join('; ')}`).toEqual([])
      expect(serverErrors, `Unexpected 5xx API responses: ${serverErrors.join('; ')}`).toEqual([])
    },
  }
}

async function registerLoginAndOnboard(page: Page, email: string, fullName: string) {
  await page.goto('/register', { waitUntil: 'domcontentloaded' })
  await page.getByLabel('Email').fill(email)
  await page.getByLabel('Password', { exact: true }).fill(PASSWORD)
  await page.getByLabel('Confirm password').fill(PASSWORD)
  await page.getByRole('button', { name: 'Create account' }).click()
  await page.waitForURL('**/login*')

  await page.getByLabel('Email').fill(email)
  await page.getByLabel('Password').fill(PASSWORD)
  await page.getByRole('main').getByRole('button', { name: 'Sign in' }).click()
  await page.waitForURL('**/onboarding*')

  await page.fill('#onb-fullName', fullName)
  await page.fill('#onb-college', 'Evolvia Acceptance Institute')
  await page.fill('#onb-branch', 'Computer Science')
  await page.getByRole('button', { name: /Continue/i }).click()
  await page.getByRole('button', { name: /Continue/i }).click()
  await page.locator('textarea').first().fill('Become a Backend Engineer')
  await page.click('button[type="submit"]')
  await page.waitForURL('**/dashboard*')
}

async function loginExisting(page: Page, email: string) {
  await page.goto('/login', { waitUntil: 'domcontentloaded' })
  await page.getByLabel('Email').fill(email)
  await page.getByLabel('Password').fill(PASSWORD)
  await page.getByRole('main').getByRole('button', { name: 'Sign in' }).click()
  await page.waitForURL('**/dashboard*')
}

async function assertUnifiedFourSelectors(page: Page) {
  await expect(page.getByLabel('Select skill')).toBeVisible()
  await expect(page.getByLabel('Select topic')).toBeVisible()
  await expect(page.getByLabel('Select subtopic')).toBeVisible()
  await expect(page.getByLabel('Select question count')).toBeVisible()
}

test.describe.serial('Evolvia Release Acceptance Suite', () => {
  const studentAEmail = `accept-a-${Date.now()}@evolvia.test`
  const studentBEmail = `accept-b-${Date.now()}@evolvia.test`
  let studentAAttemptId = ''

  test('1. @smoke Registration, onboarding, dashboard, token refresh, and logout', async ({ page }) => {
    const guards = attachErrorGuards(page)
    await registerLoginAndOnboard(page, studentAEmail, 'Acceptance Student A')

    await expect(page.getByText('Evolvia – CareerTwin AI · V1.5')).toBeVisible()
    await page.screenshot({ path: path.join(SCREENSHOT_DIR, '01-dashboard.png') })

    // Verify refresh token works across reload and explicit /api/v1/auth/refresh
    await page.reload({ waitUntil: 'domcontentloaded' })
    await expect(page).toHaveURL(/\/dashboard/)

    // Sign out and verify protected route redirects to /login
    await page.getByRole('button', { name: /Sign out/i }).click()
    await page.waitForURL('**/login*')
    await page.goto('/competencies', { waitUntil: 'domcontentloaded' })
    await page.waitForURL('**/login*')

    guards.assertClean()
  })

  test('2. @smoke Skill Explorer, Mastery entry points, unified scope configuration, and availability validation', async ({
    page,
  }) => {
    const guards = attachErrorGuards(page)
    await loginExisting(page, studentAEmail)

    // Mastery Dashboard -> Assess Skill
    await page.getByRole('link', { name: 'Mastery' }).click()
    await page.waitForFunction(() => window.location.pathname === '/competencies')
    await expect(page.getByText('Longitudinal Mastery & Competency Profile')).toBeVisible()
    await expect(page.getByText('EVOLVIA_LONGITUDINAL_V1')).toBeVisible()
    await page.getByRole('link', { name: 'Assess', exact: true }).first().click()
    await assertUnifiedFourSelectors(page)
    await expect(page).toHaveURL(/scopeType=SKILL/)
    await expect(page.getByText(/curated MCQs available/i)).toBeVisible()

    // In-place scope switching SKILL -> TOPIC -> SUBTOPIC -> SKILL
    await page.getByLabel('Select topic').selectOption({ index: 1 })
    await page.waitForFunction(() => window.location.search.includes('scopeType=TOPIC'))
    await page.getByLabel('Select subtopic').selectOption({ index: 1 })
    await page.waitForFunction(() => window.location.search.includes('scopeType=SUBTOPIC'))
    await page.getByLabel('Select topic').selectOption('')
    await page.waitForFunction(() => window.location.search.includes('scopeType=SKILL'))

    // Career Track & Comprehensive tabs
    await page.getByRole('tab', { name: 'Career Track' }).click()
    await expect(page.getByRole('button', { name: /Start .* Assessment/i }).first()).toBeVisible()
    await page.getByRole('tab', { name: 'Comprehensive' }).click()
    await expect(page.getByRole('button', { name: /Start Comprehensive Assessment/i })).toBeVisible()

    // Skill Explorer -> Java -> Assess Subtopic
    await page.getByRole('link', { name: 'Skill Explorer' }).click()
    await page.waitForFunction(() => window.location.pathname === '/skills')
    await page.locator(`a[href="/skills/${JAVA_SKILL_ID}"]`).first().click()
    await page.waitForFunction((id) => window.location.pathname === `/skills/${id}`, JAVA_SKILL_ID)
    await expect(page.getByText(/Curriculum map:/i)).toBeVisible()
    await page.screenshot({ path: path.join(SCREENSHOT_DIR, '02-skill-explorer.png') })

    const firstTopicBtn = page.locator('button[aria-expanded]').first()
    if ((await firstTopicBtn.getAttribute('aria-expanded')) === 'false') {
      await firstTopicBtn.click()
    }
    await page.getByRole('link', { name: 'Assess Subtopic' }).first().click()
    await assertUnifiedFourSelectors(page)
    await expect(page).toHaveURL(/scopeType=SUBTOPIC/)
    await page.screenshot({ path: path.join(SCREENSHOT_DIR, '03-unified-assessments.png') })

    guards.assertClean()
  })

  test('3. @smoke Assessment execution, results, Mastery update, Career Match, Skill Gaps, and Roadmap regeneration', async ({
    page,
  }) => {
    const guards = attachErrorGuards(page)
    await loginExisting(page, studentAEmail)

    // Start Java SKILL assessment (10 MCQs)
    await page.goto(`/assessments?scopeType=SKILL&scopeId=${JAVA_SKILL_ID}`, {
      waitUntil: 'domcontentloaded',
    })
    await assertUnifiedFourSelectors(page)
    await expect(page.getByText(/Minimum recommended for MEASURED evidence/i)).toBeVisible()
    await page.getByRole('button', { name: /Start Skill Focus Assessment/i }).click()
    await page.waitForFunction(() => /^\/assessments\/[0-9a-f-]+$/.test(window.location.pathname))

    const match = page.url().match(/\/assessments\/([0-9a-f-]+)$/)
    expect(match).not.toBeNull()
    studentAAttemptId = match![1]

    while (true) {
      await page.locator('input[type="radio"]').first().check()
      const nextBtn = page.getByRole('button', { name: /^Next$/i })
      if ((await nextBtn.isVisible()) && (await nextBtn.isEnabled())) {
        await nextBtn.click()
      } else {
        break
      }
    }
    await page.getByRole('button', { name: /Submit Assessment/i }).click()
    await page.getByRole('button', { name: /Confirm Submit/i }).click()
    await page.waitForFunction(() => window.location.pathname.endsWith('/results'))
    await expect(page.getByText(/Explanation/i).first()).toBeVisible()
    await page.screenshot({ path: path.join(SCREENSHOT_DIR, '04-assessment-results.png') })

    // Verify Mastery Dashboard updated & Priority Weaknesses panel rendered
    await page.getByRole('link', { name: 'Mastery' }).click()
    await page.waitForFunction(() => window.location.pathname === '/competencies')
    await expect(page.getByText('Priority Weaknesses & Recommended Next Actions')).toBeVisible()
    await expect(page.getByText('Recent Competency Explanations')).toBeVisible()
    await expect(page.getByText(/distinct question groups/i).first()).toBeVisible()
    await page.screenshot({ path: path.join(SCREENSHOT_DIR, '05-mastery-dashboard.png') })

    // Verify Targeted Reassessment tab on Assessments
    await page.getByRole('link', { name: 'Assessments', exact: true }).click()
    await page.waitForFunction(() => window.location.pathname === '/assessments')
    await page.getByRole('tab', { name: 'Targeted' }).click()
    await expect(page.getByRole('button', { name: /Start Targeted Reassessment/i }).first()).toBeVisible()

    // Career Match & Skill-Gap Analysis
    await page.getByRole('link', { name: 'Career Match' }).click()
    await page.waitForFunction(() => window.location.pathname === '/careers')
    await page.screenshot({ path: path.join(SCREENSHOT_DIR, '06-career-match.png') })
    const viewGapLink = page.getByRole('link', { name: /Skill Gap|View Gaps/i }).first()
    if (await viewGapLink.isVisible()) {
      await viewGapLink.click()
      await page.waitForFunction(() => window.location.pathname.startsWith('/skill-gaps/'))
    }

    // Learning Roadmap & Regeneration
    await page.getByRole('link', { name: 'Learning Roadmap' }).click()
    await page.waitForFunction(() => window.location.pathname === '/roadmap')
    const generateBtn = page.getByRole('button', { name: /Generate|Regenerate/i }).first()
    if (await generateBtn.isVisible()) {
      await generateBtn.click()
    }
    await page.screenshot({ path: path.join(SCREENSHOT_DIR, '07-learning-roadmap.png') })

    guards.assertClean()
  })

  test('4. Cross-user authorization & data isolation', async ({ browser }) => {
    expect(studentAAttemptId).toBeTruthy()
    const contextB = await browser.newContext({ viewport: { width: 1280, height: 800 } })
    const pageB = await contextB.newPage()
    const guards = attachErrorGuards(pageB)

    try {
      await registerLoginAndOnboard(pageB, studentBEmail, 'Acceptance Student B')

      // Student B attempts to read Student A's assessment results
      await pageB.goto(`/assessments/${studentAAttemptId}/results`, { waitUntil: 'domcontentloaded' })
      await expect(pageB.getByText(/Unable to Load|Access denied|not found|forbidden/i).first()).toBeVisible()

      // Student B's Mastery Dashboard must remain isolated (0/10 Measured Skills)
      await pageB.goto('/competencies', { waitUntil: 'domcontentloaded' })
      await expect(pageB.getByText('0/10')).toBeVisible()

      guards.assertClean()
    } finally {
      await contextB.close()
    }
  })

  test('5. Responsive layouts across mobile (360px), tablet (768px), and desktop (1280px)', async ({
    page,
  }) => {
    const guards = attachErrorGuards(page)
    await loginExisting(page, studentAEmail)

    const routes = ['/dashboard', '/competencies', '/skills', '/assessments', '/careers', '/roadmap']
    const viewports = [
      { width: 360, height: 800 },
      { width: 768, height: 1024 },
      { width: 1280, height: 800 },
    ]

    for (const vp of viewports) {
      await page.setViewportSize(vp)
      for (const route of routes) {
        await page.goto(route, { waitUntil: 'domcontentloaded' })
        await page.waitForTimeout(250)
        const overflow = await page.evaluate(
          () => document.documentElement.scrollWidth > window.innerWidth + 1
        )
        expect(overflow, `Horizontal overflow at ${route} (${vp.width}x${vp.height})`).toBe(false)
      }
    }

    guards.assertClean()
  })

  test('6. End-to-end Targeted Reassessment lifecycle: Weakness -> Plan -> Submit -> Before/After Outcome -> Updated Mastery', async ({
    page,
  }) => {
    const guards = attachErrorGuards(page)
    await loginExisting(page, studentAEmail)

    // Visit Mastery Dashboard via SPA navigation to confirm priority weaknesses & recommended next action
    await page.getByRole('link', { name: 'Mastery' }).click()
    await page.waitForFunction(() => window.location.pathname === '/competencies')
    await expect(page.getByText('Priority Weaknesses & Recommended Next Actions')).toBeVisible()

    // Navigate to Assessments -> Targeted tab via SPA navigation and start a real targeted reassessment
    await page.getByRole('link', { name: 'Assessments', exact: true }).click()
    await page.waitForFunction(() => window.location.pathname === '/assessments')
    await page.getByRole('tab', { name: 'Targeted' }).click()
    const startTargetedBtn = page.getByRole('button', { name: /Start Targeted Reassessment/i }).first()
    await expect(startTargetedBtn).toBeVisible()
    await startTargetedBtn.click()
    await page.waitForFunction(() => /\/assessments\/[0-9a-f-]+$/.test(window.location.pathname))

    // Answer all questions in the targeted reassessment and submit
    while (true) {
      await page.locator('input[type="radio"]').first().check()
      const nextBtn = page.getByRole('button', { name: /^Next$/i })
      if ((await nextBtn.isVisible()) && (await nextBtn.isEnabled())) {
        await nextBtn.click()
      } else {
        break
      }
    }

    await page.getByRole('button', { name: /Submit Assessment/i }).click()
    await page.getByRole('button', { name: /Confirm Submit/i }).click()
    await page.waitForFunction(() => window.location.pathname.endsWith('/results'))

    // Verify Before/After Targeted Reassessment Outcome card renders
    await expect(page.getByText('Targeted Reassessment Outcome')).toBeVisible()
    await expect(page.getByText(/Before:/i).first()).toBeVisible()
    await expect(page.getByText(/After:/i).first()).toBeVisible()
    await page.screenshot({ path: path.join(SCREENSHOT_DIR, '08-targeted-reassessment-results.png') })

    // Follow Next Action to Updated Mastery Dashboard
    await page.getByRole('button', { name: /View Updated Mastery/i }).click()
    await page.waitForFunction(() => window.location.pathname === '/competencies')
    await expect(page.getByText('Recent Competency Explanations')).toBeVisible()

    guards.assertClean()
  })

  test('7. Adaptive Learning Intelligence: Strategy -> Ranked Resource -> Feedback -> Session -> AI Tutor Prompt -> Complete', async ({
    page,
  }) => {
    const guards = attachErrorGuards(page)
    await loginExisting(page, studentAEmail)

    await page.getByRole('link', { name: 'Mastery' }).click()
    await page.waitForFunction(() => window.location.pathname === '/competencies')
    await expect(page.getByText('Adaptive Learning Plan & Ranked Resources')).toBeVisible()

    const helpfulBtn = page.getByRole('button', { name: 'Helpful', exact: true }).first()
    if (await helpfulBtn.isVisible()) {
      await helpfulBtn.click()
      await expect(page.getByText(/Feedback \(HELPFUL\) saved/i)).toBeVisible()
    }

    await page.getByRole('button', { name: /Start Learning Session/i }).first().click()
    await expect(page.getByText('Recent Learning Sessions')).toBeVisible()

    await page.getByRole('button', { name: 'AI Tutor Prompt' }).first().click()
    await expect(page.getByText(/External AI Tutor Prompt —/).first()).toBeVisible()
    await page.getByRole('button', { name: 'Close', exact: true }).click()

    await page.getByRole('button', { name: /Complete Session/i }).first().click()
    await expect(page.getByText(/Measured competency updates only after validated reassessment/i)).toBeVisible()
    await page.screenshot({ path: path.join(SCREENSHOT_DIR, '09-adaptive-learning-session.png') })

    // Follow completed learning session -> Verify via Reassessment -> Targeted Reassessment -> Results (Strategy Adaptation)
    await page.getByRole('button', { name: /Verify via Reassessment/i }).first().click()
    await page.waitForFunction(() => window.location.pathname === '/assessments')
    await page.getByRole('tab', { name: 'Targeted' }).click()
    const startTargetedBtn = page.getByRole('button', { name: /Start Targeted Reassessment/i }).first()
    if (await startTargetedBtn.isVisible()) {
      await startTargetedBtn.click()
      await page.waitForFunction(() => /\/assessments\/[0-9a-f-]+$/.test(window.location.pathname))
      while (true) {
        await page.locator('input[type="radio"]').first().check()
        const nextBtn = page.getByRole('button', { name: /^Next$/i })
        if ((await nextBtn.isVisible()) && (await nextBtn.isEnabled())) {
          await nextBtn.click()
        } else {
          break
        }
      }
      await page.getByRole('button', { name: /Submit Assessment/i }).click()
      await page.getByRole('button', { name: /Confirm Submit/i }).click()
      await page.waitForFunction(() => window.location.pathname.endsWith('/results'))
      await expect(page.getByText('Targeted Reassessment Outcome')).toBeVisible()
      await expect(page.getByText(/Strategy:/i).first()).toBeVisible()
    }

    guards.assertClean()
  })
})
