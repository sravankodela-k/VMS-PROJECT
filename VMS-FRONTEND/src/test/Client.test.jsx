import { render, screen, waitFor, within } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { afterEach, beforeEach, describe, expect, it } from 'vitest'
import App from '../App'
import { clientProfile, fail, installFakeBackend, ok, superAdminProfile } from './fakeBackend'

const owner = { ...clientProfile, id: 7, email: 'owner@acme.test', fullName: 'Olivia Owner', clientId: 5, clientAdmin: true }
const member = { ...clientProfile, id: 8, email: 'member@acme.test', fullName: 'Mark Member', clientId: 5, clientAdmin: false }

const REQUIRED = ['INCORPORATION_CERTIFICATE']
const readText = (blob) => new Promise((resolve) => { const r = new FileReader(); r.onload = () => resolve(r.result); r.readAsText(blob) })
const pdf = (name) => new File(['%PDF-1.4 test'], name, { type: 'application/pdf' })

let backend
let db
let currentProfile

function newDb() {
  return {
    client: {
      id: 5, companyName: 'Acme Corp', registrationNumber: null, panNumber: 'ABCDE1234F', gstNumber: null, industry: 'IT', website: null,
      description: null, addressLine1: '1 Main Road', addressLine2: null, city: 'Bengaluru', state: 'Karnataka', postalCode: '560001', country: 'India',
      status: 'PENDING', statusReason: null, statusChangedAt: '2026-11-26T10:00:00Z', submittedAt: '2026-11-26T10:00:00Z', reviewedAt: null,
      resubmissionCount: 0, requiredDocuments: ['INCORPORATION_CERTIFICATE', 'PAN_CARD'], missingDocuments: [], canResubmit: false,
    },
    docs: [
      { id: 1, documentType: 'INCORPORATION_CERTIFICATE', fileName: 'inc.pdf', contentType: 'application/pdf', sizeBytes: 2048, reviewStatus: 'PENDING', uploadedAt: '2026-11-26T10:00:00Z' },
      { id: 2, documentType: 'PAN_CARD', fileName: 'pan.pdf', contentType: 'application/pdf', sizeBytes: 1024, reviewStatus: 'PENDING', uploadedAt: '2026-11-26T10:00:00Z' },
    ],
    registered: null,
    notificationsRead: [],
  }
}

async function clientApi(method, url, body) {
  const path = url.pathname
  const key = `${method} ${path}`
  if (key === 'GET /api/clients/registration-config') {
    return ok({ requiredDocuments: REQUIRED, conditionalDocuments: { panNumber: 'PAN_CARD', gstNumber: 'GST_CERTIFICATE' }, documentTypes: [], maxFileSizeMb: 5, allowedExtensions: ['pdf', 'jpg', 'jpeg', 'png'], allowResubmission: true })
  }
  if (key === 'POST /api/clients/register') {
    db.registered = { data: JSON.parse(await readText(body.get('data'))), files: body.getAll('files').map((f) => f.name), types: body.getAll('documentTypes') }
    return { status: 201, body: { success: true, message: 'Registration received.', data: { clientId: 21, companyName: db.registered.data.company.companyName, status: 'PENDING' } } }
  }
  if (key === 'GET /api/notifications/me/unread-count') return ok({ count: 2 - db.notificationsRead.length })
  if (key === 'GET /api/notifications/me') {
    return ok({ content: [{ id: 91, type: 'CLIENT_REGISTERED', title: 'New client registration', message: 'Acme Corp has registered.', link: '/clients/5', read: db.notificationsRead.includes(91), createdAt: '2026-11-26T10:00:00Z' }], page: 0, size: 6, totalElements: 1, totalPages: 1 })
  }
  if (key === 'POST /api/notifications/91/read') { db.notificationsRead.push(91); return ok(null) }

  if (key === 'GET /api/clients') {
    const status = url.searchParams.get('status')
    const rows = [{ id: 5, companyName: db.client.companyName, industry: 'IT', city: 'Bengaluru', country: 'India', status: db.client.status, contactName: 'Olivia Owner', contactEmail: 'owner@acme.test', submittedAt: db.client.submittedAt }]
    const filtered = status ? rows.filter((r) => r.status === status) : rows
    return ok({ content: filtered, page: 0, size: 10, totalElements: filtered.length, totalPages: 1 })
  }
  const m = /^\/api\/clients\/(me|5)(\/.*)?$/.exec(path)
  if (m) {
    const sub = m[2] || ''
    if (method === 'GET' && sub === '') return ok({ ...db.client })
    if (method === 'GET' && sub === '/documents') return ok(db.docs)
    if (method === 'POST' && sub === '/documents') {
      db.docs.push({ id: 10 + db.docs.length, documentType: body.get('documentType'), fileName: body.get('file').name, contentType: 'application/pdf', sizeBytes: 100, reviewStatus: 'PENDING', uploadedAt: '2026-11-27T10:00:00Z' })
      db.lastUpload = { type: body.get('documentType'), name: body.get('file').name }
      return { status: 201, body: { success: true, message: 'Document uploaded', data: db.docs[db.docs.length - 1] } }
    }
    if (method === 'GET' && sub === '/documents/1/download') return { status: 200, body: null, blobContent: '%PDF-1.4', headers: { 'Content-Disposition': 'attachment; filename*=UTF-8\'\'inc.pdf' } }
    if (method === 'GET' && ['/contacts', '/users', '/status-history'].includes(sub)) return ok([])
    if (method === 'GET' && sub === '/billing') return ok({ configured: false, paymentTermsDays: 30, currency: 'INR' })
  }
  if (key === 'POST /api/clients/5/approve') { db.client = { ...db.client, status: 'APPROVED', reviewedAt: '2026-11-27T10:00:00Z' }; return ok({ ...db.client }) }
  if (key === 'POST /api/clients/5/reject') {
    if ((body.reason || '').length < 5) return fail(400, 'VALIDATION_FAILED', 'Validation failed', { reason: 'Reason must be 5-500 characters' })
    db.client = { ...db.client, status: 'REJECTED', statusReason: body.reason }
    return ok({ ...db.client })
  }
  return undefined
}

function start(path) {
  window.history.pushState({}, '', path)
  return render(<App />)
}

async function signIn(user, email) {
  await user.type(await screen.findByLabelText(/^email/i), email)
  await user.type(screen.getByLabelText(/^password/i), 'Str0ng!Pass')
  await user.click(screen.getByRole('button', { name: /^sign in$/i }))
}

function go(path) {
  window.history.pushState({}, '', path)
  window.dispatchEvent(new PopStateEvent('popstate'))
}

beforeEach(() => {
  db = newDb()
  currentProfile = superAdminProfile
  backend = installFakeBackend({
    accounts: {
      'boss@vms.test': { password: 'Str0ng!Pass', profile: superAdminProfile },
      'owner@acme.test': { password: 'Str0ng!Pass', profile: owner },
      'member@acme.test': { password: 'Str0ng!Pass', profile: member },
    },
    currentProfile: () => currentProfile,
    extra: clientApi,
  })
})

afterEach(() => backend.restore())

describe('company registration (public)', () => {
  it('validates the form and requires the documents that apply to the identifiers entered', async () => {
    const user = userEvent.setup()
    start('/register')
    expect(await screen.findByRole('heading', { name: /register your company/i })).toBeInTheDocument()
    expect(screen.queryByLabelText(/pan card/i)).not.toBeInTheDocument()

    await user.type(screen.getByLabelText(/^pan$/i), 'abcde1234f')
    expect(await screen.findByLabelText(/pan card/i)).toBeInTheDocument() // PAN given -> PAN card document required

    await user.click(screen.getByRole('button', { name: /submit registration/i }))
    expect(screen.getByText('Company name is required')).toBeInTheDocument()
    expect(screen.getByText('Address is required')).toBeInTheDocument()
    expect(screen.getByText('Enter a valid email address')).toBeInTheDocument()
    expect(screen.getAllByText(/password must be 8-64 characters/i).length).toBeGreaterThan(0)
    expect(screen.getByText('Certificate of incorporation is required')).toBeInTheDocument()
    expect(screen.getByText('PAN card is required')).toBeInTheDocument()
    expect(backend.calls.filter((c) => c.path === '/api/clients/register')).toHaveLength(0)
  })

  it('rejects an invalid PAN, a wrong file type and mismatching passwords before calling the API', async () => {
    const user = userEvent.setup({ applyAccept: false })
    start('/register')
    await user.type(await screen.findByLabelText(/^pan$/i), 'BAD')
    await user.type(screen.getByLabelText(/^password\b/i), 'Str0ng!Pass')
    await user.type(screen.getByLabelText(/confirm password/i), 'Different1!')
    await user.upload(screen.getByLabelText(/certificate of incorporation/i), new File(['x'], 'notes.txt', { type: 'text/plain' }))
    await user.click(screen.getByRole('button', { name: /submit registration/i }))
    expect(screen.getByText('PAN must look like ABCDE1234F')).toBeInTheDocument()
    expect(screen.getByText('Passwords do not match')).toBeInTheDocument()
    expect(screen.getByText('Only PDF, JPG and PNG files are allowed')).toBeInTheDocument()
    expect(backend.calls.filter((c) => c.path === '/api/clients/register')).toHaveLength(0)
  })

  it('submits a multipart registration with the documents and shows the pending confirmation', async () => {
    const user = userEvent.setup()
    start('/register')
    await user.type(await screen.findByLabelText(/company name/i), 'Globex Pvt Ltd')
    await user.type(screen.getByLabelText(/^gstin$/i), '29abcde1234f1z5')
    await user.type(screen.getByLabelText(/address line 1/i), '5 Park Street')
    await user.type(screen.getByLabelText(/^city/i), 'Mumbai')
    await user.type(screen.getByLabelText(/your full name/i), 'Gita Founder')
    await user.type(screen.getByLabelText(/work email/i), 'gita@globex.test')
    await user.type(screen.getByLabelText(/^phone/i), '+91 98765 43210')
    await user.type(screen.getByLabelText(/^password\b/i), 'Str0ng!Pass')
    await user.type(screen.getByLabelText(/confirm password/i), 'Str0ng!Pass')
    await user.upload(screen.getByLabelText(/certificate of incorporation/i), pdf('inc.pdf'))
    await user.upload(await screen.findByLabelText(/gst certificate/i), pdf('gst.pdf'))
    await user.click(screen.getByRole('button', { name: /submit registration/i }))

    expect(await screen.findByText(/pending verification/i)).toBeInTheDocument()
    expect(screen.getByText('Globex Pvt Ltd')).toBeInTheDocument()
    const call = backend.calls.find((c) => c.path === '/api/clients/register')
    expect(call.isForm).toBe(true)
    expect(call.headers.Authorization).toBeUndefined() // public endpoint: no token sent
    expect(db.registered.files).toEqual(['inc.pdf', 'gst.pdf'])
    expect(db.registered.types).toEqual(['INCORPORATION_CERTIFICATE', 'GST_CERTIFICATE'])
    expect(db.registered.data.company).toMatchObject({ companyName: 'Globex Pvt Ltd', gstNumber: '29ABCDE1234F1Z5', city: 'Mumbai' })
    expect(db.registered.data.admin).toMatchObject({ fullName: 'Gita Founder', email: 'gita@globex.test' })
    expect(db.registered.data.admin.confirm).toBeUndefined()
  })
})

describe('VMS staff: client review', () => {
  async function openClient() {
    const user = userEvent.setup()
    start('/login')
    await signIn(user, 'boss@vms.test')
    await screen.findByRole('heading', { name: /welcome, sam/i })
    expect(await screen.findByText('Clients awaiting review')).toBeInTheDocument()
    await user.click(within(screen.getByRole('navigation')).getByRole('link', { name: 'Clients' }))
    return user
  }

  it('lists clients, filters by status and opens the review page', async () => {
    const user = await openClient()
    expect(await screen.findByText('Acme Corp')).toBeInTheDocument()
    expect(screen.getByText('Pending review', { selector: '.badge' })).toBeInTheDocument()

    await user.selectOptions(screen.getByLabelText(/filter by status/i), 'APPROVED')
    await waitFor(() => expect(backend.calls.some((c) => c.path === '/api/clients' && c.query.status === 'APPROVED')).toBe(true))
    expect(await screen.findByText('No clients match your filters')).toBeInTheDocument()

    await user.selectOptions(screen.getByLabelText(/filter by status/i), 'PENDING')
    await user.click(await screen.findByRole('link', { name: /review/i }))
    expect(await screen.findByRole('heading', { name: 'Acme Corp' })).toBeInTheDocument()
  })

  it('approves a pending client after confirmation', async () => {
    const user = await openClient()
    await user.click(await screen.findByRole('link', { name: /review/i }))
    await screen.findByRole('heading', { name: 'Acme Corp' })
    await user.click(screen.getByRole('button', { name: /^approve$/i }))
    const dialog = await screen.findByRole('dialog')
    await user.click(within(dialog).getByRole('button', { name: /^approve$/i }))
    await waitFor(() => expect(screen.getByText('Approved', { selector: '.badge' })).toBeInTheDocument())
    expect(backend.calls.some((c) => c.method === 'POST' && c.path === '/api/clients/5/approve')).toBe(true)
    expect(screen.queryByRole('button', { name: /^approve$/i })).not.toBeInTheDocument()
  })

  it('requires a written reason to reject and then shows it', async () => {
    const user = await openClient()
    await user.click(await screen.findByRole('link', { name: /review/i }))
    await screen.findByRole('heading', { name: 'Acme Corp' })
    await user.click(screen.getByRole('button', { name: /^reject$/i }))
    const dialog = await screen.findByRole('dialog')
    await user.click(within(dialog).getByRole('button', { name: /reject registration/i }))
    expect(within(dialog).getByText('Enter at least 5 characters')).toBeInTheDocument()
    expect(backend.calls.filter((c) => c.path === '/api/clients/5/reject')).toHaveLength(0)

    await user.type(within(dialog).getByLabelText(/reason/i), 'PAN does not match')
    await user.click(within(dialog).getByRole('button', { name: /reject registration/i }))
    expect(await screen.findByText(/PAN does not match/)).toBeInTheDocument()
    expect(backend.calls.find((c) => c.path === '/api/clients/5/reject').body).toEqual({ reason: 'PAN does not match' })
  })

  it('downloads a KYC document through the authorized API', async () => {
    const user = await openClient()
    await user.click(await screen.findByRole('link', { name: /review/i }))
    await screen.findByRole('heading', { name: 'Acme Corp' })
    await user.click(screen.getByRole('tab', { name: /kyc documents/i }))
    expect(await screen.findByText('inc.pdf')).toBeInTheDocument()
    const originalCreate = URL.createObjectURL
    URL.createObjectURL = () => 'blob:test'
    URL.revokeObjectURL = () => {}
    try {
      await user.click(screen.getAllByRole('button', { name: /download/i })[0])
      await waitFor(() => expect(backend.calls.some((c) => c.path === '/api/clients/5/documents/1/download')).toBe(true))
      expect(backend.calls.find((c) => c.path.endsWith('/download')).headers.Authorization).toBe('Bearer token-123')
    } finally {
      URL.createObjectURL = originalCreate
    }
  })
})

describe('client company (own data)', () => {
  it('shows the pending banner and uploads an additional document for the own company', async () => {
    currentProfile = owner
    const user = userEvent.setup()
    start('/login')
    await signIn(user, 'owner@acme.test')
    expect(await screen.findByText(/your company registration is under review/i)).toBeInTheDocument()
    expect(screen.getByText('Company status')).toBeInTheDocument()

    await user.click(within(screen.getByRole('navigation')).getByRole('link', { name: 'My company' }))
    expect(await screen.findByRole('heading', { name: 'Acme Corp' })).toBeInTheDocument()
    expect(screen.queryByRole('button', { name: /^approve$/i })).not.toBeInTheDocument() // staff-only actions are hidden

    await user.click(screen.getByRole('tab', { name: /kyc documents/i }))
    expect(await screen.findByText('Required documents')).toBeInTheDocument()
    await user.selectOptions(screen.getByLabelText(/document type/i), 'ADDRESS_PROOF')
    await user.upload(screen.getByLabelText(/^file/i), pdf('address.pdf'))
    await user.click(screen.getByRole('button', { name: /upload document/i }))
    expect(await screen.findByText('address.pdf')).toBeInTheDocument()
    expect(db.lastUpload).toEqual({ type: 'ADDRESS_PROOF', name: 'address.pdf' })
    expect(backend.calls.find((c) => c.method === 'POST' && c.path === '/api/clients/me/documents').isForm).toBe(true)
  })

  it('shows a read-only company workspace without user management to a non-administrator', async () => {
    currentProfile = member
    const user = userEvent.setup()
    start('/login')
    await signIn(user, 'member@acme.test')
    await screen.findByText(/your company registration is under review/i)
    await user.click(within(screen.getByRole('navigation')).getByRole('link', { name: 'My company' }))
    await screen.findByRole('heading', { name: 'Acme Corp' })
    expect(screen.queryByRole('tab', { name: /^users$/i })).not.toBeInTheDocument()
    expect(screen.queryByRole('button', { name: /save company profile/i })).not.toBeInTheDocument()
    expect(screen.getByLabelText(/company name/i)).toBeDisabled()
  })

  it('keeps client users out of the staff client pages', async () => {
    currentProfile = owner
    const user = userEvent.setup()
    start('/login')
    await signIn(user, 'owner@acme.test')
    await screen.findByText(/your company registration is under review/i)
    go('/clients')
    expect(await screen.findByText(/you do not have access to this page/i)).toBeInTheDocument()
    expect(within(screen.getByRole('navigation')).queryByRole('link', { name: 'Clients' })).not.toBeInTheDocument()
  })
})

describe('notifications', () => {
  it('shows the unread count, opens the item and marks it as read', async () => {
    const user = userEvent.setup()
    start('/login')
    await signIn(user, 'boss@vms.test')
    const bell = await screen.findByRole('button', { name: /notifications \(2 unread\)/i })
    await user.click(bell)
    await user.click(await screen.findByRole('button', { name: /new client registration/i }))
    await waitFor(() => expect(backend.calls.some((c) => c.method === 'POST' && c.path === '/api/notifications/91/read')).toBe(true))
    expect(await screen.findByRole('heading', { name: 'Acme Corp' })).toBeInTheDocument() // navigated to /clients/5
  })
})
