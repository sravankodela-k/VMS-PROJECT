import { render, screen, waitFor, within } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { afterEach, beforeEach, describe, expect, it } from 'vitest'
import App from '../App'
import { clientProfile, installFakeBackend, superAdminProfile } from './fakeBackend'

let backend
let currentProfile

function start(path = '/') {
  window.history.pushState({}, '', path)
  return render(<App />)
}

async function signIn(user, email, password) {
  await user.type(await screen.findByLabelText(/^email/i), email)
  await user.type(screen.getByLabelText(/^password/i), password)
  await user.click(screen.getByRole('button', { name: /^sign in$/i }))
}

beforeEach(() => {
  currentProfile = superAdminProfile
  backend = installFakeBackend({
    accounts: {
      'boss@vms.test': { password: 'Str0ng!Pass', profile: superAdminProfile },
      'client@acme.test': { password: 'Str0ng!Pass', profile: clientProfile },
      'otp@vms.test': { password: 'Str0ng!Pass', profile: superAdminProfile, otp: true },
    },
    currentProfile: () => currentProfile,
  })
})

afterEach(() => backend.restore())

describe('login', () => {
  it('sends unauthenticated visitors to the login page', async () => {
    start('/dashboard')
    expect(await screen.findByRole('heading', { name: /welcome back/i })).toBeInTheDocument()
  })

  it('validates the form on the client before calling the API', async () => {
    const user = userEvent.setup()
    start('/login')
    await user.click(await screen.findByRole('button', { name: /^sign in$/i }))
    expect(screen.getByText('Enter a valid email address')).toBeInTheDocument()
    expect(screen.getByText('Password is required')).toBeInTheDocument()
    expect(backend.calls.filter((c) => c.path === '/api/auth/login')).toHaveLength(0)
  })

  it('shows the server message when credentials are wrong', async () => {
    const user = userEvent.setup()
    start('/login')
    await signIn(user, 'boss@vms.test', 'Wrong!Pass1')
    expect(await screen.findByText('Invalid email or password.')).toBeInTheDocument()
    expect(sessionStorage.getItem('vms.accessToken')).toBeNull()
  })

  it('signs in, stores the token and uses it as a bearer token afterwards', async () => {
    const user = userEvent.setup()
    start('/login')
    await signIn(user, 'boss@vms.test', 'Str0ng!Pass')
    expect(await screen.findByRole('heading', { name: /welcome, sam/i })).toBeInTheDocument()
    expect(sessionStorage.getItem('vms.accessToken')).toBe('token-123')
    const dashboardCall = backend.calls.find((c) => c.path === '/api/sessions/me')
    expect(dashboardCall.headers.Authorization).toBe('Bearer token-123')
    // real data from the API, not placeholders
    expect(await screen.findByText('Total users')).toBeInTheDocument()
  })

  it('completes the OTP step when one-time codes are enabled', async () => {
    const user = userEvent.setup()
    start('/login')
    await signIn(user, 'otp@vms.test', 'Str0ng!Pass')
    expect(await screen.findByText(/we sent a 6-digit code to a\*\*\*@vms\.test/i)).toBeInTheDocument()

    await user.type(screen.getByLabelText(/verification code/i), '000000')
    await user.click(screen.getByRole('button', { name: /verify and sign in/i }))
    expect(await screen.findByText('Incorrect verification code.')).toBeInTheDocument()

    await user.clear(screen.getByLabelText(/verification code/i))
    await user.type(screen.getByLabelText(/verification code/i), '123456')
    await user.click(screen.getByRole('button', { name: /verify and sign in/i }))
    expect(await screen.findByRole('heading', { name: /welcome, sam/i })).toBeInTheDocument()
  })
})

describe('role-based access', () => {
  it('shows admin menus only for permissions the user holds', async () => {
    const user = userEvent.setup()
    start('/login')
    await signIn(user, 'boss@vms.test', 'Str0ng!Pass')
    const nav = await screen.findByRole('navigation')
    for (const label of ['Users', 'Roles', 'Permissions', 'Security events']) {
      expect(within(nav).getByRole('link', { name: label })).toBeInTheDocument()
    }
  })

  it('hides admin menus and blocks admin routes for a Client user', async () => {
    currentProfile = clientProfile
    const user = userEvent.setup()
    start('/login')
    await signIn(user, 'client@acme.test', 'Str0ng!Pass')
    const nav = await screen.findByRole('navigation')
    expect(within(nav).queryByRole('link', { name: 'Users' })).not.toBeInTheDocument()
    expect(screen.getByText('Client portal')).toBeInTheDocument()

    window.history.pushState({}, '', '/users')
    window.dispatchEvent(new PopStateEvent('popstate'))
    expect(await screen.findByText(/you do not have access to this page/i)).toBeInTheDocument()
    expect(backend.calls.filter((c) => c.path === '/api/users')).toHaveLength(0)
  })
})

describe('session handling', () => {
  it('returns to the login page with a message when the session has expired on the server', async () => {
    const user = userEvent.setup()
    start('/login')
    await signIn(user, 'boss@vms.test', 'Str0ng!Pass')
    await screen.findByRole('heading', { name: /welcome, sam/i })

    backend.expireSession()
    await user.click(within(await screen.findByRole('navigation')).getByRole('link', { name: 'My login history' }))
    expect(await screen.findByText(/your session has expired/i)).toBeInTheDocument()
    expect(screen.getByRole('heading', { name: /welcome back/i })).toBeInTheDocument()
    expect(sessionStorage.getItem('vms.accessToken')).toBeNull()
  })

  it('signs out through the API and clears the token', async () => {
    const user = userEvent.setup()
    start('/login')
    await signIn(user, 'boss@vms.test', 'Str0ng!Pass')
    await screen.findByRole('heading', { name: /welcome, sam/i })
    await user.click(screen.getByRole('button', { name: /sign out/i }))
    expect(await screen.findByRole('heading', { name: /welcome back/i })).toBeInTheDocument()
    expect(backend.calls.some((c) => c.method === 'POST' && c.path === '/api/auth/logout')).toBe(true)
    expect(sessionStorage.getItem('vms.accessToken')).toBeNull()
  })

  it('forces a password change before anything else when the account requires it', async () => {
    currentProfile = { ...superAdminProfile, mustChangePassword: true }
    backend.restore()
    backend = installFakeBackend({
      accounts: { 'boss@vms.test': { password: 'Str0ng!Pass', profile: currentProfile } },
      currentProfile: () => currentProfile,
      onPasswordChanged: () => { currentProfile = { ...superAdminProfile, mustChangePassword: false } },
    })
    const user = userEvent.setup()
    start('/login')
    await signIn(user, 'boss@vms.test', 'Str0ng!Pass')
    expect(await screen.findByText(/you must set a new password/i)).toBeInTheDocument()

    window.history.pushState({}, '', '/users')
    window.dispatchEvent(new PopStateEvent('popstate'))
    // /users must bounce back to the forced password change screen
    await waitFor(() => expect(window.location.pathname).toBe('/change-password'))
    await waitFor(() => expect(screen.getByRole('heading', { name: /change password/i })).toBeInTheDocument())
    expect(backend.calls.filter((c) => c.path === '/api/users')).toHaveLength(0)

    await user.type(screen.getByLabelText(/current password/i), 'Old!Passw0rd')
    const fields = screen.getAllByLabelText(/new password/i)
    await user.type(fields[0], 'N3w!Passw0rd')
    await user.type(screen.getByLabelText(/confirm new password/i), 'N3w!Passw0rd')
    await user.click(screen.getByRole('button', { name: /update password/i }))
    expect(await screen.findByRole('heading', { name: /welcome, sam/i })).toBeInTheDocument()
  })

  it('rejects a weak new password and mismatched confirmation on the client', async () => {
    const user = userEvent.setup()
    start('/login')
    await signIn(user, 'boss@vms.test', 'Str0ng!Pass')
    await screen.findByRole('heading', { name: /welcome, sam/i })
    window.history.pushState({}, '', '/change-password')
    window.dispatchEvent(new PopStateEvent('popstate'))
    await user.type(await screen.findByLabelText(/current password/i), 'Old!Passw0rd')
    await user.type(screen.getAllByLabelText(/new password/i)[0], 'weak')
    await user.type(screen.getByLabelText(/confirm new password/i), 'different')
    await user.click(screen.getByRole('button', { name: /update password/i }))
    expect(await screen.findByText(/password must be 8-64 characters/i)).toBeInTheDocument()
    expect(screen.getByText('Passwords do not match')).toBeInTheDocument()
    expect(backend.calls.filter((c) => c.path === '/api/auth/change-password')).toHaveLength(0)
  })
})

describe('user management', () => {
  it('lists users from the API and filters them with search and status', async () => {
    const user = userEvent.setup()
    start('/login')
    await signIn(user, 'boss@vms.test', 'Str0ng!Pass')
    await screen.findByRole('heading', { name: /welcome, sam/i })
    await user.click(within(screen.getByRole('navigation')).getByRole('link', { name: 'Users' }))

    expect(await screen.findByText('Ann Admin')).toBeInTheDocument()
    const table = screen.getByRole('table')
    expect(within(table).getByText('Sam Boss')).toBeInTheDocument()
    expect(within(table).getByText('Locked')).toBeInTheDocument()

    await user.type(screen.getByLabelText(/search users/i), 'ann')
    await waitFor(() => expect(backend.calls.some((c) => c.path === '/api/users' && c.query.q === 'ann')).toBe(true))
    await waitFor(() => expect(within(screen.getByRole('table')).queryByText('Sam Boss')).not.toBeInTheDocument())

    await user.selectOptions(screen.getByLabelText(/filter by status/i), 'LOCKED')
    await waitFor(() => expect(backend.calls.some((c) => c.path === '/api/users' && c.query.status === 'LOCKED')).toBe(true))
  })

  it('validates the create-user form before submitting', async () => {
    const user = userEvent.setup()
    start('/login')
    await signIn(user, 'boss@vms.test', 'Str0ng!Pass')
    await screen.findByRole('heading', { name: /welcome, sam/i })
    await user.click(within(screen.getByRole('navigation')).getByRole('link', { name: 'Users' }))
    await user.click(await screen.findByRole('button', { name: /add team user/i }))

    const dialog = await screen.findByRole('dialog')
    await user.click(within(dialog).getByRole('button', { name: /create user/i }))
    expect(within(dialog).getByText('Full name is required')).toBeInTheDocument()
    expect(within(dialog).getByText('Enter a valid email address')).toBeInTheDocument()
    expect(within(dialog).getByText(/password must be 8-64 characters/i)).toBeInTheDocument()
    expect(backend.calls.filter((c) => c.method === 'POST' && c.path === '/api/users')).toHaveLength(0)
  })
})
