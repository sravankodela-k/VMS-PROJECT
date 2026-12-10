import { render, screen, waitFor, within } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { afterEach, beforeEach, describe, expect, it } from 'vitest'
import App from '../App'
import { clientProfile, installFakeBackend, ok, superAdminProfile } from './fakeBackend'

// All three modules in ONE app instance: M1 (sign-in, roles, permissions), M2 (clients), M3 (vendors).
const clientAdmin = { ...clientProfile, id: 7, email: 'owner@acme.test', fullName: 'Olivia Owner', clientId: 5, clientAdmin: true }
const vendorUser = { ...clientProfile, id: 20, email: 'vik@tb.test', fullName: 'Vik Vendor', role: 'VENDOR', roleDisplayName: 'Vendor', clientId: null }

let backend
let currentProfile

const company = { id: 5, companyName: 'Acme Corp', status: 'APPROVED', requiredDocuments: [], missingDocuments: [], canResubmit: false }
const agency = { id: 9, agencyName: 'Talent Bridge', status: 'APPROVED', tier: 'GOLD', requiredDocuments: [], missingDocuments: [], canResubmit: false, vendorAdmin: true }

async function modules(method, url) {
  const key = `${method} ${url.pathname}`
  if (key === 'GET /api/notifications/me/unread-count') return ok({ count: 0 })
  if (key === 'GET /api/clients') return ok({ content: [], page: 0, size: 1, totalElements: 3, totalPages: 3 })
  if (key === 'GET /api/vendors') return ok({ content: [], page: 0, size: 1, totalElements: 2, totalPages: 2 })
  if (key === 'GET /api/clients/me') return ok(company)
  if (key === 'GET /api/vendors/me') return ok(agency)
  if (key === 'GET /api/vendors/approved') return ok({ content: [{ id: 9, agencyName: 'Talent Bridge', tier: 'GOLD', city: 'Pune', country: 'India' }], page: 0, size: 10, totalElements: 1, totalPages: 1 })
  return undefined
}

beforeEach(() => {
  currentProfile = superAdminProfile
  backend = installFakeBackend({
    accounts: {
      'boss@vms.test': { password: 'Str0ng!Pass', profile: superAdminProfile },
      'owner@acme.test': { password: 'Str0ng!Pass', profile: clientAdmin },
      'vik@tb.test': { password: 'Str0ng!Pass', profile: vendorUser },
    },
    currentProfile: () => currentProfile,
    extra: modules,
  })
})
afterEach(() => backend.restore())

async function signInAs(profile, email) {
  currentProfile = profile
  window.history.pushState({}, '', '/login')
  render(<App />)
  const user = userEvent.setup()
  await user.type(await screen.findByLabelText(/^email/i), email)
  await user.type(screen.getByLabelText(/^password/i), 'Str0ng!Pass')
  await user.click(screen.getByRole('button', { name: /^sign in$/i }))
  return user
}
const nav = () => within(screen.getByRole('navigation'))
const goto = (path) => { window.history.pushState({}, '', path); window.dispatchEvent(new PopStateEvent('popstate')) }

/** Navigates to a page the role may not open and waits for the redirect to the "no access" screen to finish. */
async function expectForbidden(path) {
  goto(path)
  await waitFor(() => expect(window.location.pathname).toBe('/forbidden'))
  await waitFor(() => expect(screen.getByText(/you do not have access to this page/i)).toBeInTheDocument())
}

describe('modules 1, 2 and 3 working together', () => {
  it('Super Admin sees the administration menus of every module and work waiting in Clients and Vendors', async () => {
    await signInAs(superAdminProfile, 'boss@vms.test')
    await screen.findByRole('heading', { name: /welcome, sam/i })
    for (const label of ['Clients', 'Vendors', 'Users', 'Roles', 'Permissions', 'Security events']) {
      expect(nav().getByRole('link', { name: label })).toBeInTheDocument()
    }
    expect(await screen.findByText('Clients awaiting review')).toBeInTheDocument()
    expect(await screen.findByText('Vendors awaiting review')).toBeInTheDocument()
    expect(backend.calls.every((c) => c.path === '/api/auth/login' || c.headers.Authorization === 'Bearer token-123')).toBe(true)
  })

  it('a client user gets the client menus (company, approved vendors) and is kept out of vendor and staff pages', async () => {
    const user = await signInAs(clientAdmin, 'owner@acme.test')
    await screen.findByRole('heading', { name: /welcome, olivia/i })
    expect(nav().getByRole('link', { name: 'My company' })).toBeInTheDocument()
    expect(nav().getByRole('link', { name: 'Approved vendors' })).toBeInTheDocument()
    for (const hidden of ['My agency', 'Vendors', 'Clients', 'Users']) expect(nav().queryByRole('link', { name: hidden })).not.toBeInTheDocument()

    await user.click(nav().getByRole('link', { name: 'Approved vendors' }))
    expect(await screen.findByText('Talent Bridge')).toBeInTheDocument()
    for (const forbidden of ['/agency', '/vendors', '/clients', '/users']) {
      await expectForbidden(forbidden)
    }
  })

  it('a vendor user gets the vendor menus and is kept out of client and staff pages', async () => {
    const user = await signInAs(vendorUser, 'vik@tb.test')
    await screen.findByRole('heading', { name: /welcome, vik/i })
    expect(nav().getByRole('link', { name: 'My agency' })).toBeInTheDocument()
    for (const hidden of ['My company', 'Approved vendors', 'Vendors', 'Clients', 'Users']) expect(nav().queryByRole('link', { name: hidden })).not.toBeInTheDocument()

    await user.click(nav().getByRole('link', { name: 'My agency' }))
    expect(await screen.findByRole('heading', { name: 'Talent Bridge' })).toBeInTheDocument()
    for (const forbidden of ['/company', '/approved-vendors', '/vendors', '/clients']) {
      await expectForbidden(forbidden)
    }
  })

  it('all three modules share one sign-in, one session and the same account pages', async () => {
    const user = await signInAs(vendorUser, 'vik@tb.test')
    await screen.findByRole('heading', { name: /welcome, vik/i })
    await user.click(nav().getByRole('link', { name: 'Sessions & devices' }))
    expect(await screen.findByText('Chrome on Windows')).toBeInTheDocument()
    await user.click(screen.getByRole('button', { name: /sign out/i }))
    expect(await screen.findByRole('heading', { name: /welcome back/i })).toBeInTheDocument()
    expect(sessionStorage.getItem('vms.accessToken')).toBeNull()
    expect(screen.getByRole('link', { name: /register your company/i })).toBeInTheDocument()
    expect(screen.getByRole('link', { name: /register as a vendor/i })).toBeInTheDocument()
  })
})
