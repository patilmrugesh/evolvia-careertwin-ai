import test from 'node:test'
import assert from 'node:assert/strict'
import {
  fetchDashboard,
  fetchHealth,
  generateRoadmap,
  getAccessToken,
  refreshAccessToken,
  SERVER_WAKING_MESSAGE,
  setAccessToken,
  setUnauthorizedHandler,
} from '../src/services/api.ts'
import { ApiError } from '../src/types/api.ts'

test('GET retries bounded times on 502/503 and succeeds when backend wakes up', async () => {
  let calls = 0
  const originalFetch = globalThis.fetch
  globalThis.fetch = (async () => {
    calls += 1
    if (calls < 3) {
      return new Response('Bad Gateway', { status: 502 })
    }
    return new Response(JSON.stringify({ status: 'UP' }), {
      status: 200,
      headers: { 'Content-Type': 'application/json' },
    })
  }) as typeof fetch

  try {
    const res = await fetchHealth()
    assert.equal(res.status, 'UP')
    assert.equal(calls, 3)
  } finally {
    globalThis.fetch = originalFetch
  }
})

test('GET throws friendly waking-up ApiError after exhausting bounded retries on 503', async () => {
  let calls = 0
  const originalFetch = globalThis.fetch
  globalThis.fetch = (async () => {
    calls += 1
    return new Response('Service Unavailable', { status: 503 })
  }) as typeof fetch

  try {
    await assert.rejects(
      () => fetchHealth(),
      (err: unknown) => {
        assert.ok(err instanceof ApiError)
        assert.equal(err.status, 503)
        assert.equal(err.code, 'SERVER_WAKING_UP')
        assert.equal(err.message, SERVER_WAKING_MESSAGE)
        assert.equal(err.isTransient, true)
        return true
      }
    )
    assert.equal(calls, 3)
  } finally {
    globalThis.fetch = originalFetch
  }
})

test('POST non-idempotent write is NOT retried on 502 and throws friendly waking-up error', async () => {
  let calls = 0
  const originalFetch = globalThis.fetch
  setAccessToken('valid-token')
  globalThis.fetch = (async () => {
    calls += 1
    return new Response('Bad Gateway', { status: 502 })
  }) as typeof fetch

  try {
    await assert.rejects(
      () => generateRoadmap({ roleId: 'role-1', weeklyHours: 10 }),
      (err: unknown) => {
        assert.ok(err instanceof ApiError)
        assert.equal(err.status, 502)
        assert.equal(err.message, SERVER_WAKING_MESSAGE)
        assert.equal(err.isTransient, true)
        return true
      }
    )
    assert.equal(calls, 1)
  } finally {
    setAccessToken(null)
    globalThis.fetch = originalFetch
  }
})

test('Transient 504 during refresh does not clear auth token or invoke unauthorizedHandler', async () => {
  let unauthorizedCalled = false
  let refreshCalls = 0
  setAccessToken('existing-token')
  setUnauthorizedHandler(() => {
    unauthorizedCalled = true
  })

  const originalFetch = globalThis.fetch
  globalThis.fetch = (async () => {
    refreshCalls += 1
    return new Response('Gateway Timeout', { status: 504 })
  }) as typeof fetch

  try {
    const result = await refreshAccessToken()
    assert.equal(result.session, null)
    assert.equal(result.transientFailure, true)
    assert.equal(refreshCalls, 2)
    assert.equal(getAccessToken(), 'existing-token')
    assert.equal(unauthorizedCalled, false)
  } finally {
    setUnauthorizedHandler(null)
    setAccessToken(null)
    globalThis.fetch = originalFetch
  }
})

test('Hung/aborted GET requests exhaust bounded retries and reject with 504 REQUEST_TIMEOUT', async () => {
  let calls = 0
  setAccessToken('test-token')
  const originalFetch = globalThis.fetch
  globalThis.fetch = (async () => {
    calls += 1
    throw new DOMException('The operation was aborted', 'AbortError')
  }) as typeof fetch

  try {
    await assert.rejects(
      () => fetchDashboard(),
      (err: unknown) => {
        assert.ok(err instanceof ApiError)
        assert.equal(err.status, 504)
        assert.equal(err.code, 'REQUEST_TIMEOUT')
        assert.equal(err.isTransient, true)
        return true
      }
    )
    assert.equal(calls, 1)
  } finally {
    setAccessToken(null)
    globalThis.fetch = originalFetch
  }
})
