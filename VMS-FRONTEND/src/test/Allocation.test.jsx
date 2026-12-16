import { render, screen, waitFor, within } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { afterEach, beforeEach, describe, expect, it } from 'vitest'
import App from '../App'
import { clientProfile, fail, installFakeBackend, ok, superAdminProfile } from './fakeBackend'

const ALLOCATION_STAFF = ['ALLOCATION_VIEW', 'ALLOCATION_CREATE', 'ALLOCATION_MANAGE', 'ALLOCATION_RULE_MANAGE']
const adminUser = {
    ...superAdminProfile,
    permissions: [...superAdminProfile.permissions, ...ALLOCATION_STAFF],
}
const vendorUser = {
    id: 20, email: 'vendor@staffing.test', fullName: 'Victor Vendor', phone: null,
    role: 'VENDOR', roleDisplayName: 'Vendor',
    permissions: ['REQUIREMENT_VIEW_ALLOCATED', 'ALLOCATION_VIEW_OWN', 'ALLOCATION_RESPOND'],
    mustChangePassword: false, lastLoginAt: null,
}
const clientUser = { ...clientProfile, id: 7, email: 'owner@acme.test', fullName: 'Olivia Owner', clientId: 5, clientAdmin: true }

let backend
let currentProfile
let db

const requirement = (overrides = {}) => ({
    id: 500, requirementCode: 'REQ-2026-00500', title: 'Java Developer', clientId: 5, clientName: 'Acme Corp',
    status: 'OPEN', eligibleForAllocation: true, openings: 3, filledOpenings: 0, ...overrides,
})

const suggestion = (id, name, overrides = {}) => ({
    vendorId: id, agencyName: name, tier: 'GOLD', city: 'Bengaluru', state: 'Karnataka', matchScore: 89, skillScore: 80,
    locationScore: 100, tierScore: 100, performanceScore: 90, matchedSkills: ['Java', 'Spring Boot'],
    missingMandatorySkills: [], locationMatch: 'CONFIGURED', eligible: true, ineligibleReasons: [],
    activeAllocations: 0, existingAllocationStatus: null, ...overrides,
})

const allocation = (overrides = {}) => ({
    id: 900, requirementId: 500, requirementCode: 'REQ-2026-00500', requirementTitle: 'Java Developer', clientId: 5,
    clientName: 'Acme Corp', vendorId: 201, vendorName: 'Talent Bridge', vendorTier: 'GOLD', status: 'PENDING',
    submissionDeadline: '2099-12-10', deadlineState: 'ON_TRACK', responseDeadline: '2099-11-01T10:00:00Z',
    responseOverdue: false, slaHours: 72, slaDueAt: null, slaBreachedAt: null, slaStatus: 'NOT_STARTED',
    submissionCap: 10, submissionsCount: 0, remainingSubmissions: 10, matchScore: 89, notes: null,
    allocatedAt: '2026-11-01T10:00:00Z', allocatedBy: 3, respondedAt: null, declineReason: null, statusReason: null,
    statusChangedAt: '2026-11-01T10:00:00Z', reallocatedFromId: null, reallocatedToId: null, reallocationDepth: 0,
    canReallocate: false, ...overrides,
})

const rule = () => ({
    id: 1, ruleName: 'Default vendor matching rules', skillWeight: 50, locationWeight: 20, tierWeight: 15,
    performanceWeight: 15, minMatchScore: 50, minTier: null, minPerformanceScore: 0, requireSkillOverlap: true,
    defaultResponseHours: 48, defaultSlaHours: 72, defaultSubmissionCap: 10, maxVendorsPerRequirement: 5,
    reallocationPolicy: 'MANUAL', maxAutoReallocations: 2,
})

function newDb() {
    return {
        requirement: requirement(),
        suggestions: [
            suggestion(201, 'Talent Bridge'),
            suggestion(202, 'Bronze Staffing', {
                tier: 'BRONZE', matchScore: 17, matchedSkills: [], locationMatch: 'NONE', eligible: false,
                ineligibleReasons: ['Match score 17 is below the minimum 50'],
            }),
            suggestion(203, 'Busy Recruiters', { existingAllocationStatus: 'ACCEPTED' }),
        ],
        allocations: [allocation()],
        capabilities: [{ vendorId: 201, agencyName: 'Talent Bridge', tier: 'GOLD', status: 'APPROVED', city: 'Bengaluru', state: 'Karnataka', skills: ['Java'], locations: [] }],
        rule: rule(),
    }
}

async function allocationApi(method, url, body) {
    const path = url.pathname
    const key = `${method} ${path}`
    if (key === 'GET /api/notifications/me/unread-count') return ok({ count: 0 })
    if (key === 'GET /api/clients/me') return ok({ id: 5, companyName: 'Acme Corp', status: 'APPROVED', requiredDocuments: [], missingDocuments: [], canResubmit: false })
    if (key === 'GET /api/vendors/me') return ok({ id: 201, agencyName: 'Talent Bridge', status: 'APPROVED' })
    if (key === 'GET /api/master-data/grouped') {
        return ok({ SKILL: [{ id: 1, category: 'SKILL', code: 'JAVA', label: 'Java' }, { id: 2, category: 'SKILL', code: 'REACT', label: 'React' }], LOCATION: [{ id: 3, category: 'LOCATION', code: 'BLR', label: 'Bengaluru' }] })
    }
    if (key === 'GET /api/requirements/500') return ok(db.requirement)
    if (key === 'GET /api/requirements/500/vendor-suggestions') return ok(db.suggestions)
    if (key === 'POST /api/requirements/500/allocations') {
        return ok(body.vendorIds.map((vendorId, i) => allocation({ id: 950 + i, vendorId })), 'Requirement allocated')
    }
    if (key === 'GET /api/allocation-rules') return ok(db.rule)
    if (key === 'PUT /api/allocation-rules') {
        db.rule = { ...db.rule, ...body }
        return ok(db.rule)
    }
    if (key === 'GET /api/allocation-rules/vendors') return ok(db.capabilities)
    const caps = /^PUT \/api\/allocation-rules\/vendors\/(\d+)\/capabilities$/.exec(key)
    if (caps) {
        const row = db.capabilities.find((v) => String(v.vendorId) === caps[1])
        Object.assign(row, body)
        return ok(row)
    }
    if (key === 'GET /api/allocations/stats') {
        const count = (s) => db.allocations.filter((a) => a.status === s).length
        return ok({ total: db.allocations.length, pending: count('PENDING'), accepted: count('ACCEPTED'), declined: count('DECLINED'), expired: count('EXPIRED'), revoked: count('REVOKED'), overdue: 0 })
    }
    if (key === 'GET /api/allocations') {
        const status = url.searchParams.get('status')
        const rows = status ? db.allocations.filter((a) => a.status === status) : db.allocations
        return ok({ content: rows, page: 0, size: 10, totalElements: rows.length, totalPages: 1 })
    }
    const one = /^(GET|POST|PUT) \/api\/allocations\/(\d+)(?:\/(\w+))?$/.exec(key)
    if (one) {
        const [, verb, id, action] = one
        const found = db.allocations.find((a) => String(a.id) === id)
        if (!found) return fail(404, 'ALLOCATION_NOT_FOUND', 'Allocation not found.')
        if (verb === 'GET' && !action) return ok(found)
        if (verb === 'GET' && action === 'history') return ok([{ id: 1, action: 'ALLOCATED', oldStatus: null, newStatus: 'PENDING', comments: 'Allocated to Talent Bridge', performedByName: 'Olga Ops', createdAt: '2026-11-01T10:00:00Z' }])
        if (verb === 'GET' && action === 'eligibility') return ok({ eligible: true, remainingSubmissions: 10, submissionCap: 10, submissionDeadline: found.submissionDeadline })
        if (verb === 'POST' && action === 'accept') {
            Object.assign(found, { status: 'ACCEPTED', slaStatus: 'ON_TRACK' })
            return ok(found)
        }
        if (verb === 'POST' && action === 'decline') {
            Object.assign(found, { status: 'DECLINED', declineReason: body.reason, canReallocate: true })
            return ok(found)
        }
        if (verb === 'POST' && action === 'reallocate') {
            Object.assign(found, { canReallocate: false, reallocatedToId: 960 })
            return ok(allocation({ id: 960, vendorId: body.vendorId, reallocatedFromId: found.id }))
        }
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

const posts = (path) => backend.calls.filter((c) => c.method === 'POST' && c.path === path)

beforeEach(() => {
    db = newDb()
    currentProfile = adminUser
    backend = installFakeBackend({
        accounts: {
            'boss@vms.test': { password: 'Str0ng!Pass', profile: adminUser },
            'vendor@staffing.test': { password: 'Str0ng!Pass', profile: vendorUser },
            'owner@acme.test': { password: 'Str0ng!Pass', profile: clientUser },
        },
        currentProfile: () => currentProfile,
        extra: allocationApi,
    })
})

afterEach(() => backend.restore())

describe('M5 Vendor Allocation - staff', () => {
    it('allocates an open requirement to a suggested vendor with deadline, SLA and cap', async () => {
        const user = userEvent.setup()
        start('/requirements/500/allocate')
        await signIn(user, 'boss@vms.test')

        expect(await screen.findByRole('heading', { name: /allocate vendors/i })).toBeInTheDocument()
        expect(screen.getByText('Talent Bridge')).toBeInTheDocument()
        // the vendor that misses the matching rules stays hidden until asked for
        expect(screen.queryByText('Bronze Staffing')).not.toBeInTheDocument()
        // a vendor that already holds a live allocation cannot be picked twice
        expect(screen.getByLabelText('Select Busy Recruiters')).toBeDisabled()

        await user.click(screen.getByLabelText('Select Talent Bridge'))
        await user.type(screen.getByLabelText(/submission deadline/i), '2099-12-10')
        await user.type(screen.getByLabelText(/sla \(hours/i), '48')
        await user.type(screen.getByLabelText(/submission cap/i), '5')
        await user.click(screen.getByRole('button', { name: /^allocate$/i }))

        await waitFor(() => expect(posts('/api/requirements/500/allocations')).toHaveLength(1))
        expect(posts('/api/requirements/500/allocations')[0].body).toMatchObject({
            vendorIds: [201], submissionDeadline: '2099-12-10', slaHours: 48, submissionCap: 5, responseHours: null,
        })
        expect(await screen.findByText(/requirement allocated to 1 vendor/i)).toBeInTheDocument()
    })

    it('allocates to several vendors at once, including a manual match below the rules', async () => {
        const user = userEvent.setup()
        start('/requirements/500/allocate')
        await signIn(user, 'boss@vms.test')
        await screen.findByRole('heading', { name: /allocate vendors/i })

        await user.click(screen.getByLabelText(/also show vendors that miss the matching rules/i))
        expect(await screen.findByText('Bronze Staffing')).toBeInTheDocument()
        expect(screen.getByText(/match score 17 is below the minimum 50/i)).toBeInTheDocument()

        await user.click(screen.getByLabelText('Select Talent Bridge'))
        await user.click(screen.getByLabelText('Select Bronze Staffing'))
        await user.type(screen.getByLabelText(/submission deadline/i), '2099-12-10')
        await user.click(screen.getByRole('button', { name: /allocate to 2 vendors/i }))

        await waitFor(() => expect(posts('/api/requirements/500/allocations')).toHaveLength(1))
        expect(posts('/api/requirements/500/allocations')[0].body.vendorIds).toEqual([201, 202])
    })

    it('validates the allocation form before calling the API', async () => {
        const user = userEvent.setup()
        start('/requirements/500/allocate')
        await signIn(user, 'boss@vms.test')
        await screen.findByRole('heading', { name: /allocate vendors/i })

        await user.click(screen.getByRole('button', { name: /^allocate$/i }))

        expect(await screen.findByText(/select at least one vendor/i)).toBeInTheDocument()
        expect(screen.getByText(/choose the last day vendors can submit candidates/i)).toBeInTheDocument()
        expect(posts('/api/requirements/500/allocations')).toHaveLength(0)
    })

    it('refuses allocation for a requirement that has not completed approval', async () => {
        db.requirement = requirement({ status: 'PENDING_APPROVAL', eligibleForAllocation: false })
        const user = userEvent.setup()
        start('/requirements/500/allocate')
        await signIn(user, 'boss@vms.test')

        expect(await screen.findByText(/has not completed approval yet/i)).toBeInTheDocument()
        expect(screen.getByRole('button', { name: /^allocate$/i })).toBeDisabled()
    })

    it('reassigns a declined allocation to another vendor', async () => {
        db.allocations = [allocation({ status: 'DECLINED', declineReason: 'No bench capacity', canReallocate: true })]
        const user = userEvent.setup()
        start('/allocations/900')
        await signIn(user, 'boss@vms.test')

        expect(await screen.findByText(/decline reason:/i)).toBeInTheDocument()
        await user.click(screen.getByRole('button', { name: /reassign to another vendor/i }))

        const dialog = await screen.findByRole('dialog', { name: /reassign to another vendor/i })
        const vendorSelect = await within(dialog).findByLabelText(/^vendor/i)
        // the vendor that declined, and vendors with a live allocation, are not offered
        expect(within(vendorSelect).queryByText(/talent bridge/i)).not.toBeInTheDocument()
        expect(within(vendorSelect).queryByText(/busy recruiters/i)).not.toBeInTheDocument()
        await user.selectOptions(vendorSelect, '202')
        await user.type(within(dialog).getByLabelText(/reason for reassigning/i), 'First vendor declined')
        await user.click(within(dialog).getByRole('button', { name: /^reassign$/i }))

        await waitFor(() => expect(posts('/api/allocations/900/reallocate')).toHaveLength(1))
        expect(posts('/api/allocations/900/reallocate')[0].body).toMatchObject({ vendorId: 202, reason: 'First vendor declined' })
    })

    it('shows allocation history', async () => {
        const user = userEvent.setup()
        start('/allocations/900')
        await signIn(user, 'boss@vms.test')

        await user.click(await screen.findByRole('tab', { name: /history/i }))
        expect(await screen.findByText('Allocated to vendor')).toBeInTheDocument()
        expect(screen.getByText(/allocated to talent bridge/i)).toBeInTheDocument()
    })

    it('saves matching rules', async () => {
        const user = userEvent.setup()
        start('/allocation-rules')
        await signIn(user, 'boss@vms.test')

        const minScore = await screen.findByLabelText(/minimum match score/i)
        await user.clear(minScore)
        await user.type(minScore, '65')
        await user.selectOptions(screen.getByLabelText(/reallocation policy/i), 'AUTO')
        await user.click(screen.getByRole('button', { name: /save rules/i }))

        await waitFor(() => expect(backend.calls.some((c) => c.method === 'PUT' && c.path === '/api/allocation-rules')).toBe(true))
        const put = backend.calls.find((c) => c.method === 'PUT' && c.path === '/api/allocation-rules')
        expect(put.body).toMatchObject({ minMatchScore: 65, reallocationPolicy: 'AUTO', skillWeight: 50, minTier: null })
    })

    it('rejects rule weights that are all zero without calling the API', async () => {
        const user = userEvent.setup()
        start('/allocation-rules')
        await signIn(user, 'boss@vms.test')

        for (const name of [/skills weight/i, /location weight/i, /tier weight/i, /performance weight/i]) {
            const field = await screen.findByLabelText(name)
            await user.clear(field)
            await user.type(field, '0')
        }
        await user.click(screen.getByRole('button', { name: /save rules/i }))

        expect(await screen.findByText(/at least one weight must be above zero/i)).toBeInTheDocument()
        expect(backend.calls.some((c) => c.method === 'PUT' && c.path === '/api/allocation-rules')).toBe(false)
    })

    it('configures the skills and locations a vendor serves', async () => {
        const user = userEvent.setup()
        start('/allocation-rules')
        await signIn(user, 'boss@vms.test')

        await user.click(await screen.findByRole('tab', { name: /vendor skills and locations/i }))
        await user.click(await screen.findByRole('button', { name: /edit talent bridge/i }))
        const dialog = await screen.findByRole('dialog')
        await user.type(within(dialog).getByLabelText(/^skills/i), 'React')
        await user.click(within(dialog).getAllByRole('button', { name: /^add$/i })[0])
        await user.type(within(dialog).getByLabelText(/locations served/i), 'Bengaluru{Enter}')
        await user.click(within(dialog).getByRole('button', { name: /^save$/i }))

        await waitFor(() => expect(backend.calls.some((c) => c.method === 'PUT' && c.path === '/api/allocation-rules/vendors/201/capabilities')).toBe(true))
        const put = backend.calls.find((c) => c.method === 'PUT' && c.path.endsWith('/capabilities'))
        expect(put.body).toEqual({ skills: ['Java', 'React'], locations: ['Bengaluru'] })
    })
})

describe('M5 Vendor Allocation - vendor', () => {
    beforeEach(() => {
        currentProfile = vendorUser
    })

    it('shows only My allocations in the menu and no allocation administration', async () => {
        const user = userEvent.setup()
        start('/login')
        await signIn(user, 'vendor@staffing.test')

        expect(await screen.findByRole('link', { name: 'My allocations' })).toBeInTheDocument()
        expect(screen.queryByRole('link', { name: 'Allocation rules' })).not.toBeInTheDocument()
        expect(screen.queryByRole('link', { name: 'Allocations' })).not.toBeInTheDocument()
    })

    it('vendor accepts an allocation: it becomes accepted', async () => {
        const user = userEvent.setup()
        start('/allocations')
        await signIn(user, 'vendor@staffing.test')

        expect(await screen.findByText('Java Developer')).toBeInTheDocument()
        await user.click(screen.getByRole('button', { name: /accept req-2026-00500/i }))
        await user.click(await screen.findByRole('button', { name: /accept allocation/i }))

        await waitFor(() => expect(posts('/api/allocations/900/accept')).toHaveLength(1))
        expect(await screen.findByText('Allocation accepted')).toBeInTheDocument()
        expect(db.allocations[0].status).toBe('ACCEPTED')
        await waitFor(() => expect(screen.queryByRole('button', { name: /accept req-2026-00500/i })).not.toBeInTheDocument())
    })

    it('a decline needs a reason', async () => {
        const user = userEvent.setup()
        start('/allocations/900')
        await signIn(user, 'vendor@staffing.test')

        await user.click(await screen.findByRole('button', { name: /^decline$/i }))
        const dialog = await screen.findByRole('dialog')
        await user.type(within(dialog).getByLabelText(/reason for declining/i), 'no')
        await user.click(within(dialog).getByRole('button', { name: /decline allocation/i }))
        expect(await within(dialog).findByText(/enter at least 3 characters/i)).toBeInTheDocument()
        expect(posts('/api/allocations/900/decline')).toHaveLength(0)

        await user.clear(within(dialog).getByLabelText(/reason for declining/i))
        await user.type(within(dialog).getByLabelText(/reason for declining/i), 'Not our domain')
        await user.click(within(dialog).getByRole('button', { name: /decline allocation/i }))

        await waitFor(() => expect(posts('/api/allocations/900/decline')).toHaveLength(1))
        expect(posts('/api/allocations/900/decline')[0].body).toEqual({ reason: 'Not our domain' })
    })

    it('does not offer accept or decline once the response window has elapsed', async () => {
        db.allocations = [allocation({ responseOverdue: true, responseDeadline: '2020-01-01T00:00:00Z' })]
        const user = userEvent.setup()
        start('/allocations')
        await signIn(user, 'vendor@staffing.test')

        expect(await screen.findByText(/response overdue/i)).toBeInTheDocument()
        expect(screen.queryByRole('button', { name: /accept req-2026-00500/i })).not.toBeInTheDocument()
        expect(screen.queryByRole('button', { name: /decline req-2026-00500/i })).not.toBeInTheDocument()
    })

    it('keeps vendors out of staff-only allocation screens', async () => {
        const user = userEvent.setup()
        start('/allocation-rules')
        await signIn(user, 'vendor@staffing.test')

        expect(await screen.findByRole('heading', { name: '403' })).toBeInTheDocument()
        expect(screen.queryByRole('heading', { name: /allocation rules/i })).not.toBeInTheDocument()
    })
})

describe('M5 Vendor Allocation - client', () => {
    it('lets a client follow allocations of their requirements without management actions', async () => {
        currentProfile = clientUser
        db.allocations = [allocation({ status: 'ACCEPTED', matchScore: null, notes: null })]
        const user = userEvent.setup()
        start('/allocations')
        await signIn(user, 'owner@acme.test')

        expect(await screen.findByText('Talent Bridge')).toBeInTheDocument()
        expect(screen.getByText('Accepted', { selector: '.badge' })).toBeInTheDocument()
        expect(screen.queryByRole('button', { name: /accept req-2026-00500/i })).not.toBeInTheDocument()
        expect(screen.getByRole('link', { name: 'Vendor allocations' })).toBeInTheDocument()
    })
})
