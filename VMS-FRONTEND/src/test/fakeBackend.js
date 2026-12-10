import { vi } from 'vitest'

export const ok = (data, message = 'OK') => ({ status: 200, body: { success: true, message, data } })
export const fail = (status, errorCode, message, errors) => ({ status, body: { success: false, message, errorCode, errors } })

export const superAdminProfile = {
  id: 1, email: 'boss@vms.test', fullName: 'Sam Boss', phone: null, role: 'SUPER_ADMIN', roleDisplayName: 'Super Admin',
  permissions: ['USER_VIEW', 'USER_CREATE', 'USER_UPDATE', 'USER_STATUS', 'USER_UNLOCK', 'USER_RESET_PASSWORD', 'ROLE_VIEW', 'ROLE_MANAGE',
    'PERMISSION_VIEW', 'PERMISSION_MANAGE', 'ROLE_PERMISSION_ASSIGN', 'SESSION_VIEW_ALL', 'SESSION_REVOKE_ANY', 'SECURITY_EVENT_VIEW_ALL',
    'CLIENT_VIEW', 'CLIENT_UPDATE', 'CLIENT_REVIEW', 'CLIENT_STATUS', 'CLIENT_USER_MANAGE',
    'VENDOR_VIEW', 'VENDOR_UPDATE', 'VENDOR_REVIEW', 'VENDOR_STATUS', 'VENDOR_USER_MANAGE', 'VENDOR_AGREEMENT_MANAGE', 'VENDOR_BANK_REVEAL',
    'REQUIREMENT_VIEW', 'REQUIREMENT_CREATE', 'REQUIREMENT_APPROVE', 'REQUIREMENT_STATUS', 'APPROVAL_CONFIG_MANAGE', 'MASTER_DATA_MANAGE'],
  mustChangePassword: false, lastLoginAt: '2026-11-26T10:00:00Z',
}

export const adminProfile = {
  id: 3, email: 'ops@vms.test', fullName: 'Olga Ops', phone: null, role: 'ADMIN', roleDisplayName: 'Admin',
  permissions: ['CLIENT_VIEW', 'VENDOR_VIEW', 'USER_VIEW', 'ROLE_VIEW', 'PERMISSION_VIEW'],
  mustChangePassword: false, lastLoginAt: null,
}

export const clientProfile = {
  id: 7, email: 'client@acme.test', fullName: 'Cathy Client', phone: null, role: 'CLIENT', roleDisplayName: 'Client',
  permissions: [], mustChangePassword: false, lastLoginAt: null,
}

const users = [
  { id: 1, email: 'boss@vms.test', fullName: 'Sam Boss', roleId: 1, roleName: 'SUPER_ADMIN', roleDisplayName: 'Super Admin', status: 'ACTIVE', locked: false, mustChangePassword: false, createdAt: '2026-11-01T10:00:00Z' },
  { id: 2, email: 'ann@vms.test', fullName: 'Ann Admin', roleId: 2, roleName: 'ADMIN', roleDisplayName: 'Admin', status: 'ACTIVE', locked: true, mustChangePassword: false, createdAt: '2026-11-02T10:00:00Z' },
]

/**
 * Installs a fake fetch that behaves like the VMS API. `config.accounts` maps email -> { password, profile, otp? }.
 * Returns { calls, restore } so tests can assert on the requests that were made.
 */
export function installFakeBackend(config) {
  const calls = []
  let sessionAlive = true

  const handle = async (method, url, body, headers) => {
    const path = url.pathname
    const key = `${method} ${path}`
    const authed = Boolean(headers.Authorization)

    if (key === 'POST /api/auth/login') {
      const account = config.accounts[body.email]
      if (!account || account.password !== body.password) return fail(401, 'INVALID_CREDENTIALS', 'Invalid email or password.')
      if (account.otp) return ok({ otpRequired: true, challengeId: 'chal-1', maskedEmail: 'a***@vms.test', otpExpiryMinutes: 5 })
      sessionAlive = true
      return ok({ otpRequired: false, accessToken: 'token-123', tokenType: 'Bearer', idleTimeoutMinutes: 30, user: account.profile })
    }
    if (key === 'POST /api/auth/verify-otp') {
      if (body.otp !== '123456') return fail(401, 'OTP_INVALID', 'Incorrect verification code.')
      const account = Object.values(config.accounts).find((a) => a.otp)
      return ok({ otpRequired: false, accessToken: 'token-otp', tokenType: 'Bearer', idleTimeoutMinutes: 30, user: account.profile })
    }
    const extra = config.extra ? await config.extra(method, url, body, headers) : undefined
    if (extra) return extra
    if (!authed) return fail(401, 'UNAUTHENTICATED', 'Authentication is required.')
    if (!sessionAlive) return fail(401, 'SESSION_EXPIRED', 'Your session has expired. Please sign in again.')

    if (key === 'GET /api/auth/me') return ok(config.currentProfile())
    if (key === 'GET /api/requirements/stats') return ok({ total: 0, draft: 0, pendingApproval: 0, open: 0, onHold: 0, closed: 0, rejected: 0, awaitingMyApproval: 0 })
    if (key === 'POST /api/auth/logout') return ok(null, 'Logged out successfully')
    if (key === 'GET /api/sessions/me') return ok([{ sessionId: 's1', deviceLabel: 'Chrome on Windows', ipAddress: '127.0.0.1', createdAt: '2026-11-27T08:00:00Z', lastActivityAt: '2026-11-27T08:05:00Z', expiresAt: '2026-11-27T16:00:00Z', current: true }])
    if (key === 'GET /api/login-history/me') return ok({ content: [{ id: 1, eventType: 'LOGIN_SUCCESS', success: true, email: 'x', ipAddress: '127.0.0.1', device: 'Chrome on Windows', createdAt: '2026-11-27T08:00:00Z' }], page: 0, size: 5, totalElements: 1, totalPages: 1 })
    if (key === 'GET /api/roles') return ok([{ id: 1, name: 'SUPER_ADMIN', displayName: 'Super Admin', systemRole: true, permissions: [] }, { id: 2, name: 'ADMIN', displayName: 'Admin', systemRole: true, permissions: [] }])
    if (key === 'GET /api/users') {
      const q = (url.searchParams.get('q') || '').toLowerCase()
      const status = url.searchParams.get('status')
      let rows = users.filter((u) => !q || u.fullName.toLowerCase().includes(q) || u.email.includes(q))
      if (status === 'LOCKED') rows = rows.filter((u) => u.locked)
      return ok({ content: rows, page: 0, size: 10, totalElements: rows.length, totalPages: 1 })
    }
    if (key === 'POST /api/auth/change-password') {
      if (body.currentPassword !== 'Old!Passw0rd') return fail(422, 'CURRENT_PASSWORD_INCORRECT', 'The current password is incorrect.')
      config.onPasswordChanged?.()
      return ok(null, 'Password changed successfully. Other devices were signed out.')
    }
    return fail(404, 'NOT_FOUND', `No fake handler for ${key}`)
  }

  const fetchMock = vi.fn(async (input, init = {}) => {
    const url = new URL(typeof input === 'string' ? input : input.url)
    const method = (init.method || 'GET').toUpperCase()
    const isForm = typeof FormData !== 'undefined' && init.body instanceof FormData
    const body = init.body ? (isForm ? init.body : JSON.parse(init.body)) : undefined
    const headers = init.headers || {}
    calls.push({ method, path: url.pathname, query: Object.fromEntries(url.searchParams), body, isForm, headers })
    const result = await handle(method, url, body, headers)
    return {
      ok: result.status >= 200 && result.status < 300,
      status: result.status,
      text: async () => JSON.stringify(result.body),
      blob: async () => new Blob([result.blobContent ?? ''], { type: 'application/pdf' }),
      headers: { get: (name) => (result.headers || {})[name] ?? null },
    }
  })
  vi.stubGlobal('fetch', fetchMock)

  return { calls, expireSession: () => { sessionAlive = false }, restore: () => vi.unstubAllGlobals() }
}