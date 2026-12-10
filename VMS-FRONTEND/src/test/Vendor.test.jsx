import { render, screen, waitFor, within } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { afterEach, beforeEach, describe, expect, it } from 'vitest'
import App from '../App'
import { adminProfile, clientProfile, fail, installFakeBackend, ok, superAdminProfile } from './fakeBackend'

const vendorAdmin = { ...clientProfile, id: 20, email: 'vik@tb.test', fullName: 'Vik Vendor', role: 'VENDOR', roleDisplayName: 'Vendor', clientId: null }
const vendorMember = { ...vendorAdmin, id: 21, email: 'rita@tb.test', fullName: 'Rita Recruiter' }
const clientUser = { ...clientProfile, id: 30, email: 'carl@acme.test', fullName: 'Carl Client', clientId: 5, clientAdmin: true }

const readText = (blob) => new Promise((resolve) => { const r = new FileReader(); r.onload = () => resolve(r.result); r.readAsText(blob) })
const pdf = (name) => new File(['%PDF-1.4 test'], name, { type: 'application/pdf' })

let backend
let db
let currentProfile

function newDb() {
  return {
    viewerAdmin: true,
    vendor: {
      id: 5, agencyName: 'Talent Bridge Staffing', registrationNumber: null, panNumber: 'ABCDE1234F', gstNumber: null, website: null, description: null,
      addressLine1: '12 Brigade Road', addressLine2: null, city: 'Bengaluru', state: 'Karnataka', postalCode: '560001', country: 'India',
      contactName: 'Vik Vendor', contactEmail: 'vik@tb.test', contactPhone: '9876543210', status: 'PENDING', statusReason: null,
      statusChangedAt: '2026-11-26T10:00:00Z', tier: null, tierChangedAt: null, submittedAt: '2026-11-26T10:00:00Z', reviewedAt: null,
      resubmissionCount: 0, requiredDocuments: ['AGREEMENT', 'PAN_CARD', 'BANK_PROOF'], missingDocuments: [], canResubmit: false, vendorAdmin: true,
    },
    docs: [{ id: 1, documentType: 'AGREEMENT', fileName: 'agreement.pdf', contentType: 'application/pdf', sizeBytes: 2048, reviewStatus: 'PENDING', uploadedAt: '2026-11-26T10:00:00Z' }],
    bank: { configured: true, accountHolderName: 'Talent Bridge Staffing', bankName: 'HDFC Bank', branchName: 'MG Road', accountNumberMasked: 'XXXXXXXX9012', ifscCode: 'HDFC0001234', accountType: 'CURRENT' },
    agreements: [],
    registered: null,
    revealed: false,
    savedBank: null,
  }
}

async function vendorApi(method, url, body) {
  const path = url.pathname
  const key = `${method} ${path}`
  if (key === 'GET /api/vendors/registration-config') {
    return ok({ requiredDocuments: ['AGREEMENT'], conditionalDocuments: { panNumber: 'PAN_CARD', gstNumber: 'GST_CERTIFICATE', bank: 'BANK_PROOF' }, documentTypes: [], maxFileSizeMb: 5, allowedExtensions: ['pdf', 'jpg', 'jpeg', 'png'], allowResubmission: true })
  }
  if (key === 'POST /api/vendors/register') {
    db.registered = { data: JSON.parse(await readText(body.get('data'))), files: body.getAll('files').map((f) => f.name), types: body.getAll('documentTypes') }
    return { status: 201, body: { success: true, message: 'ok', data: { vendorId: 21, agencyName: db.registered.data.agency.agencyName, status: 'PENDING' } } }
  }
  if (key === 'GET /api/notifications/me/unread-count') return ok({ count: 0 })
  if (key === 'GET /api/clients/me') return ok({ id: 5, companyName: 'Acme Corp', status: 'APPROVED', requiredDocuments: [], missingDocuments: [] })
  if (key === 'GET /api/vendors') {
    const status = url.searchParams.get('status'); const tier = url.searchParams.get('tier')
    const rows = [{ id: 5, agencyName: db.vendor.agencyName, city: 'Bengaluru', country: 'India', status: db.vendor.status, tier: db.vendor.tier, contactName: 'Vik Vendor', contactEmail: 'vik@tb.test', submittedAt: db.vendor.submittedAt }]
      .filter((r) => (!status || r.status === status) && (!tier || r.tier === tier))
    return ok({ content: rows, page: 0, size: 10, totalElements: rows.length, totalPages: 1 })
  }
  if (key === 'GET /api/vendors/approved') {
    return ok({ content: [{ id: 5, agencyName: 'Talent Bridge Staffing', tier: 'GOLD', city: 'Bengaluru', state: 'Karnataka', country: 'India', website: 'https://tb.example', description: 'Staffing partner' }], page: 0, size: 10, totalElements: 1, totalPages: 1 })
  }
  const m = /^\/api\/vendors\/(me|5)(\/.*)?$/.exec(path)
  if (m) {
    const sub = m[2] || ''
    const asOwner = m[1] === 'me'
    if (method === 'GET' && sub === '') return ok({ ...db.vendor, vendorAdmin: asOwner ? db.viewerAdmin : false })
    if (method === 'GET' && sub === '/documents') return ok(db.docs)
    if (method === 'GET' && sub === '/bank-details') return ok(db.bank)
    if (method === 'PUT' && sub === '/bank-details') { db.savedBank = body; return ok({ ...db.bank, bankName: body.bankName }) }
    if (method === 'GET' && sub === '/bank-details/reveal') { db.revealed = true; return ok({ accountHolderName: 'Talent Bridge Staffing', bankName: 'HDFC Bank', branchName: 'MG Road', accountNumber: '123456789012', ifscCode: 'HDFC0001234', accountType: 'CURRENT' }) }
    if (method === 'GET' && sub === '/agreements') return ok(db.agreements)
    if (method === 'POST' && sub === '/agreements') {
      db.lastAgreement = body
      db.agreements = [{ id: 1, agreementNumber: body.agreementNumber.toUpperCase(), title: body.title, effectiveDate: body.effectiveDate, expiryDate: body.expiryDate, replacementGuaranteeDays: body.replacementGuaranteeDays, status: 'ACTIVE' }]
      return { status: 201, body: { success: true, message: 'ok', data: db.agreements[0] } }
    }
    if (method === 'GET' && ['/users', '/status-history'].includes(sub)) return ok([])
  }
  if (key === 'POST /api/vendors/5/approve') {
    if (!body.tier) return fail(400, 'VALIDATION_FAILED', 'Validation failed', { tier: 'Choose an empanelment tier' })
    db.vendor = { ...db.vendor, status: 'APPROVED', tier: body.tier }
    db.lastApproval = body
    return ok({ ...db.vendor })
  }
  if (key === 'POST /api/vendors/5/reject') { db.vendor = { ...db.vendor, status: 'REJECTED', statusReason: body.reason }; return ok({ ...db.vendor }) }
  if (key === 'POST /api/vendors/5/blacklist') { db.vendor = { ...db.vendor, status: 'BLACKLISTED', statusReason: body.reason }; return ok({ ...db.vendor }) }
  if (key === 'POST /api/vendors/5/lift-blacklist') { db.vendor = { ...db.vendor, status: 'SUSPENDED', statusReason: body.reason }; return ok({ ...db.vendor }) }
  if (key === 'POST /api/vendors/5/tier') { db.vendor = { ...db.vendor, tier: body.tier }; db.lastTierChange = body; return ok({ ...db.vendor }) }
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
const nav = () => within(screen.getByRole('navigation'))

beforeEach(() => {
  db = newDb()
  currentProfile = superAdminProfile
  backend = installFakeBackend({
    accounts: {
      'boss@vms.test': { password: 'Str0ng!Pass', profile: superAdminProfile },
      'ops@vms.test': { password: 'Str0ng!Pass', profile: adminProfile },
      'vik@tb.test': { password: 'Str0ng!Pass', profile: vendorAdmin },
      'rita@tb.test': { password: 'Str0ng!Pass', profile: vendorMember },
      'carl@acme.test': { password: 'Str0ng!Pass', profile: clientUser },
    },
    currentProfile: () => currentProfile,
    extra: vendorApi,
  })
})
afterEach(() => backend.restore())

async function openVendorAsStaff(email = 'boss@vms.test') {
  const user = userEvent.setup()
  start('/login')
  await signIn(user, email)
  await screen.findByRole('heading', { name: /welcome/i })
  await user.click(nav().getByRole('link', { name: 'Vendors' }))
  await user.click(await screen.findByRole('link', { name: /review/i }))
  await screen.findByRole('heading', { name: 'Talent Bridge Staffing' })
  return user
}

describe('vendor registration (public)', () => {
  it('requires the documents that apply to the identifiers and bank details entered', async () => {
    const user = userEvent.setup()
    start('/register-vendor')
    expect(await screen.findByRole('heading', { name: /register your staffing agency/i })).toBeInTheDocument()
    expect(screen.getByLabelText(/signed agreement/i)).toBeInTheDocument()
    expect(screen.queryByLabelText(/pan card/i)).not.toBeInTheDocument()
    expect(screen.queryByLabelText(/bank proof/i)).not.toBeInTheDocument()

    await user.type(screen.getByLabelText(/^pan$/i), 'abcde1234f')
    expect(await screen.findByLabelText(/pan card/i)).toBeInTheDocument()
    await user.click(screen.getByLabelText(/add bank details now/i))
    expect(await screen.findByLabelText(/bank proof/i)).toBeInTheDocument()

    await user.click(screen.getByRole('button', { name: /submit registration/i }))
    expect(screen.getByText('Agency name is required')).toBeInTheDocument()
    expect(screen.getByText('Signed agreement is required')).toBeInTheDocument()
    expect(screen.getByText('PAN card is required')).toBeInTheDocument()
    expect(screen.getByText('IFSC must look like HDFC0001234')).toBeInTheDocument()
    expect(backend.calls.filter((c) => c.path === '/api/vendors/register')).toHaveLength(0)
  })

  it('submits a multipart registration with agency, account, bank details and documents', async () => {
    const user = userEvent.setup()
    start('/register-vendor')
    await user.type(await screen.findByLabelText(/agency name/i), 'Globex Staffing')
    await user.type(screen.getByLabelText(/^gstin$/i), '29abcde1234f1z5')
    await user.type(screen.getByLabelText(/address line 1/i), '5 Park Street')
    await user.type(screen.getByLabelText(/^city/i), 'Mumbai')
    await user.type(screen.getByLabelText(/your full name/i), 'Gita Founder')
    await user.type(screen.getByLabelText(/work email/i), 'gita@globex.test')
    await user.type(screen.getByLabelText(/^phone/i), '+91 98765 43210')
    await user.type(screen.getByLabelText(/^password\b/i), 'Str0ng!Pass')
    await user.type(screen.getByLabelText(/confirm password/i), 'Str0ng!Pass')
    await user.click(screen.getByLabelText(/add bank details now/i))
    await user.type(await screen.findByLabelText(/account holder name/i), 'Globex Staffing')
    await user.type(screen.getByLabelText(/^bank name/i), 'HDFC Bank')
    await user.type(screen.getByLabelText(/account number/i), '1234-5678-9012')
    await user.type(screen.getByLabelText(/ifsc code/i), 'hdfc0001234')
    await user.upload(screen.getByLabelText(/signed agreement/i), pdf('agreement.pdf'))
    await user.upload(screen.getByLabelText(/gst certificate/i), pdf('gst.pdf'))
    await user.upload(screen.getByLabelText(/bank proof/i), pdf('cheque.pdf'))
    await user.click(screen.getByRole('button', { name: /submit registration/i }))

    expect(await screen.findByText(/pending verification/i)).toBeInTheDocument()
    expect(db.registered.files).toEqual(['agreement.pdf', 'gst.pdf', 'cheque.pdf'])
    expect(db.registered.types).toEqual(['AGREEMENT', 'GST_CERTIFICATE', 'BANK_PROOF'])
    const { agency, admin, bank } = db.registered.data
    expect(agency).toMatchObject({ agencyName: 'Globex Staffing', gstNumber: '29ABCDE1234F1Z5', city: 'Mumbai' })
    expect(agency).toMatchObject({ contactName: 'Gita Founder', contactEmail: 'gita@globex.test' }) // "same as my account"
    expect(admin).toMatchObject({ fullName: 'Gita Founder', email: 'gita@globex.test' })
    expect(bank).toMatchObject({ accountNumber: '123456789012', ifscCode: 'HDFC0001234', accountType: 'CURRENT' })
    expect(backend.calls.find((c) => c.path === '/api/vendors/register').headers.Authorization).toBeUndefined()
  })
})

describe('VMS staff: vendor review', () => {
  it('lists vendors and filters them by status and tier', async () => {
    const user = userEvent.setup()
    start('/login')
    await signIn(user, 'boss@vms.test')
    await screen.findByRole('heading', { name: /welcome/i })
    expect(await screen.findByText('Vendors awaiting review')).toBeInTheDocument()
    await user.click(nav().getByRole('link', { name: 'Vendors' }))
    expect(await screen.findByText('Talent Bridge Staffing')).toBeInTheDocument()

    await user.selectOptions(screen.getByLabelText(/filter by tier/i), 'GOLD')
    await waitFor(() => expect(backend.calls.some((c) => c.path === '/api/vendors' && c.query.tier === 'GOLD')).toBe(true))
    expect(await screen.findByText('No vendors match your filters')).toBeInTheDocument()
    await user.selectOptions(screen.getByLabelText(/filter by tier/i), '')
    await user.selectOptions(screen.getByLabelText(/filter by status/i), 'PENDING')
    await waitFor(() => expect(backend.calls.some((c) => c.path === '/api/vendors' && c.query.status === 'PENDING')).toBe(true))
    expect(await screen.findByText('Talent Bridge Staffing')).toBeInTheDocument()
  })

  it('approves a vendor and assigns the chosen empanelment tier', async () => {
    const user = await openVendorAsStaff()
    await user.click(screen.getByRole('button', { name: /^approve$/i }))
    const dialog = await screen.findByRole('dialog')
    await user.selectOptions(within(dialog).getByLabelText(/empanelment tier/i), 'GOLD')
    await user.click(within(dialog).getByRole('button', { name: /approve vendor/i }))
    await waitFor(() => expect(screen.getByText('Approved', { selector: '.badge' })).toBeInTheDocument())
    expect(screen.getByText('Gold', { selector: '.badge' })).toBeInTheDocument()
    expect(db.lastApproval).toEqual({ tier: 'GOLD' })
  })

  it('requires a written reason to reject, blacklist or change the tier', async () => {
    const user = await openVendorAsStaff()
    await user.click(screen.getByRole('button', { name: /^reject$/i }))
    let dialog = await screen.findByRole('dialog')
    await user.click(within(dialog).getByRole('button', { name: /reject registration/i }))
    expect(within(dialog).getByText('Enter at least 5 characters')).toBeInTheDocument()
    expect(backend.calls.filter((c) => c.path === '/api/vendors/5/reject')).toHaveLength(0)
    await user.click(within(dialog).getByRole('button', { name: /cancel/i }))

    await user.click(screen.getByRole('button', { name: /^blacklist$/i }))
    dialog = await screen.findByRole('dialog')
    await user.type(within(dialog).getByLabelText(/reason/i), 'Submitted forged profiles')
    await user.click(within(dialog).getByRole('button', { name: /blacklist vendor/i }))
    await waitFor(() => expect(screen.getAllByText('Blacklisted').length).toBeGreaterThan(0))
    expect(backend.calls.find((c) => c.path === '/api/vendors/5/blacklist').body).toEqual({ reason: 'Submitted forged profiles' })
    expect(screen.getByRole('button', { name: /lift blacklist/i })).toBeInTheDocument()
    expect(screen.queryByRole('button', { name: /^approve$/i })).not.toBeInTheDocument()
  })

  it('shows the masked account number and reveals the full number only to staff allowed to', async () => {
    const user = await openVendorAsStaff()
    await user.click(screen.getByRole('tab', { name: /bank details/i }))
    expect(await screen.findByText('XXXXXXXX9012')).toBeInTheDocument()
    expect(screen.queryByText('123456789012')).not.toBeInTheDocument()
    await user.click(screen.getByRole('button', { name: /reveal full number/i }))
    expect(await within(await screen.findByRole('dialog')).findByText('123456789012')).toBeInTheDocument()
    expect(db.revealed).toBe(true)
  })

  it('hides decision buttons and the reveal action from an Admin who can only view', async () => {
    const user = await openVendorAsStaff('ops@vms.test')
    expect(screen.queryByRole('button', { name: /^approve$/i })).not.toBeInTheDocument()
    expect(screen.queryByRole('button', { name: /^blacklist$/i })).not.toBeInTheDocument()
    await user.click(screen.getByRole('tab', { name: /bank details/i }))
    expect(await screen.findByText('XXXXXXXX9012')).toBeInTheDocument()
    expect(screen.queryByRole('button', { name: /reveal full number/i })).not.toBeInTheDocument()
    expect(screen.queryByRole('button', { name: /save bank details/i })).not.toBeInTheDocument()
    await user.click(screen.getByRole('tab', { name: /agreements/i }))
    expect(await screen.findByText('No agreements yet')).toBeInTheDocument()
    expect(screen.queryByRole('button', { name: /add agreement/i })).not.toBeInTheDocument()
  })

  it('lets Super Admin add an agreement with the replacement guarantee period', async () => {
    const user = await openVendorAsStaff()
    await user.click(screen.getByRole('tab', { name: /agreements/i }))
    await user.click(await screen.findByRole('button', { name: /add agreement/i }))
    const dialog = await screen.findByRole('dialog')
    await user.click(within(dialog).getByRole('button', { name: /save agreement/i }))
    expect(within(dialog).getByText('Use 3-50 letters, digits or / - _ .')).toBeInTheDocument()
    await user.type(within(dialog).getByLabelText(/agreement number/i), 'ag/2026/001')
    await user.type(within(dialog).getByLabelText(/^title/i), 'Empanelment Agreement 2026')
    await user.type(within(dialog).getByLabelText(/effective date/i), '2026-01-01')
    await user.click(within(dialog).getByRole('button', { name: /save agreement/i }))
    expect(await screen.findByText('AG/2026/001')).toBeInTheDocument()
    expect(db.lastAgreement).toMatchObject({ agreementNumber: 'ag/2026/001', replacementGuaranteeDays: 90, effectiveDate: '2026-01-01', expiryDate: null })
  })
})

describe('vendor agency (own data)', () => {
  async function signInAs(profile, email) {
    currentProfile = profile
    const user = userEvent.setup()
    start('/login')
    await signIn(user, email)
    return user
  }

  it('shows the pending banner and the agency workspace, and saves bank details without resending the number', async () => {
    const user = await signInAs(vendorAdmin, 'vik@tb.test')
    expect(await screen.findByText(/your agency registration is under review/i)).toBeInTheDocument()
    expect(screen.getByText('Agency status')).toBeInTheDocument()
    expect(within(screen.getByRole('navigation')).queryByRole('link', { name: 'Vendors' })).not.toBeInTheDocument()

    await user.click(nav().getByRole('link', { name: 'My agency' }))
    expect(await screen.findByRole('heading', { name: 'Talent Bridge Staffing' })).toBeInTheDocument()
    expect(screen.queryByRole('button', { name: /^approve$/i })).not.toBeInTheDocument()

    await user.click(screen.getByRole('tab', { name: /bank details/i }))
    expect(await screen.findByText('XXXXXXXX9012')).toBeInTheDocument()
    expect(screen.queryByRole('button', { name: /reveal full number/i })).not.toBeInTheDocument()
    const bankName = screen.getByLabelText(/^bank name/i)
    await user.clear(bankName)
    await user.type(bankName, 'ICICI Bank')
    await user.click(screen.getByRole('button', { name: /save bank details/i }))
    await waitFor(() => expect(db.savedBank).not.toBeNull())
    expect(db.savedBank).toMatchObject({ bankName: 'ICICI Bank', accountNumber: '', ifscCode: 'HDFC0001234' })
  })

  it('shows a read-only workspace without user management to a non-administrator', async () => {
    db.viewerAdmin = false
    const user = await signInAs(vendorMember, 'rita@tb.test')
    await screen.findByText(/your agency registration is under review/i)
    await user.click(nav().getByRole('link', { name: 'My agency' }))
    await screen.findByRole('heading', { name: 'Talent Bridge Staffing' })
    expect(screen.queryByRole('tab', { name: /^users$/i })).not.toBeInTheDocument()
    expect(screen.queryByRole('button', { name: /save agency profile/i })).not.toBeInTheDocument()
    expect(screen.getByLabelText(/^agency name/i)).toBeDisabled()
  })

  it('lets a client user browse approved vendors but not the vendor administration', async () => {
    const user = await signInAs(clientUser, 'carl@acme.test')
    await screen.findByRole('heading', { name: /welcome, carl/i })
    expect(nav().queryByRole('link', { name: 'Vendors' })).not.toBeInTheDocument()
    await user.click(nav().getByRole('link', { name: 'Approved vendors' }))
    expect(await screen.findByText('Talent Bridge Staffing')).toBeInTheDocument()
    expect(screen.getByText('Gold', { selector: '.badge' })).toBeInTheDocument()
    expect(screen.queryByText(/ABCDE1234F/)).not.toBeInTheDocument() // no KYC data in the directory

    window.history.pushState({}, '', '/vendors')
    window.dispatchEvent(new PopStateEvent('popstate'))
    expect(await screen.findByText(/you do not have access to this page/i)).toBeInTheDocument()
  })
})
