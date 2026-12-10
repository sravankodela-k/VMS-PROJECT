import { render, screen, waitFor } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { afterEach, beforeEach, describe, expect, it } from 'vitest'
import App from '../App'
import { clientProfile, fail, installFakeBackend, ok, superAdminProfile } from './fakeBackend'

const approvedClientUser = { ...clientProfile, id: 7, email: 'owner@acme.test', fullName: 'Olivia Owner', clientId: 5, clientAdmin: true }
const vendorUser = {
    id: 20, email: 'vendor@staffing.test', fullName: 'Victor Vendor', phone: null,
    role: 'VENDOR', roleDisplayName: 'Vendor', permissions: ['REQUIREMENT_VIEW_ALLOCATED'],
    mustChangePassword: false, lastLoginAt: null,
}

let backend
let currentProfile
let db

function newDb() {
    return {
        requirements: [],
        history: {},
    }
}

async function requirementApi(method, url, body) {
    const path = url.pathname
    const key = `${method} ${path}`

    if (key === 'GET /api/clients/me') {
        return ok({ id: 5, companyName: 'Acme Corp', status: 'APPROVED', requiredDocuments: [], missingDocuments: [], canResubmit: false })
    }
    if (key === 'GET /api/notifications/me/unread-count') return ok({ count: 0 })
    if (key === 'GET /api/master-data/grouped') {
        return ok({
            SKILL: [{ id: 1, category: 'SKILL', code: 'JAVA', label: 'Java' }],
            LOCATION: [{ id: 2, category: 'LOCATION', code: 'BENGALURU', label: 'Bengaluru' }],
            EDUCATION: [{ id: 3, category: 'EDUCATION', code: 'BTECH', label: 'B.Tech / B.E.' }],
            NOTICE_PERIOD: [{ id: 4, category: 'NOTICE_PERIOD', code: '30', label: '30 Days' }],
        })
    }
    if (key === 'GET /api/approval-levels/effective') {
        return ok([{ id: 1, levelOrder: 1, levelName: 'Super Admin Approval', approverType: 'SUPER_ADMIN', active: true }])
    }
    if (key === 'GET /api/requirements/stats') {
        const reqs = db.requirements
        return ok({
            total: reqs.length,
            draft: reqs.filter((r) => r.status === 'DRAFT').length,
            pendingApproval: reqs.filter((r) => r.status === 'PENDING_APPROVAL').length,
            open: reqs.filter((r) => r.status === 'OPEN').length,
            onHold: reqs.filter((r) => r.status === 'ON_HOLD').length,
            closed: reqs.filter((r) => r.status === 'CLOSED').length,
            rejected: reqs.filter((r) => r.status === 'REJECTED').length,
            awaitingMyApproval: reqs.filter((r) => r.status === 'PENDING_APPROVAL').length,
        })
    }
    if (key === 'GET /api/requirements') {
        const status = url.searchParams.get('status')
        let rows = db.requirements
        if (status) rows = rows.filter((r) => r.status === status)
        return ok({ content: rows, page: 0, size: 10, totalElements: rows.length, totalPages: 1 })
    }
    if (key === 'POST /api/requirements') {
        if (Number(body.minCtc) > Number(body.maxCtc)) {
            return fail(400, 'VALIDATION_FAILED', 'Validation failed', { minCtc: 'Minimum budget must not be greater than maximum budget' })
        }
        const id = 101 + db.requirements.length
        const isSubmit = Boolean(body.submit)
        const req = {
            id,
            requirementCode: `REQ-2026-00${id}`,
            clientId: 5,
            clientName: 'Acme Corp',
            title: body.title,
            department: body.department,
            jobDescription: body.jobDescription,
            responsibilities: body.responsibilities,
            educationRequirement: body.educationRequirement,
            certifications: body.certifications,
            minExperienceYears: body.minExperienceYears,
            maxExperienceYears: body.maxExperienceYears,
            location: body.location,
            workMode: body.workMode,
            employmentType: body.employmentType,
            minCtc: body.minCtc,
            maxCtc: body.maxCtc,
            currency: body.currency || 'INR',
            openings: body.openings,
            filledOpenings: 0,
            noticePeriodDays: body.noticePeriodDays,
            priority: body.priority || 'MEDIUM',
            status: isSubmit ? 'PENDING_APPROVAL' : 'DRAFT',
            statusReason: null,
            currentApprovalLevel: isSubmit ? 1 : null,
            totalApprovalLevels: isSubmit ? 1 : null,
            approvalCycle: isSubmit ? 1 : 0,
            eligibleForAllocation: false,
            mandatorySkills: body.skills.filter((s) => s.skillType === 'MANDATORY').map((s) => s.skillName),
            skills: body.skills.map((s, idx) => ({ id: idx + 1, ...s })),
            approvals: isSubmit
                ? [{ id: 1, approvalCycle: 1, levelOrder: 1, levelName: 'Super Admin Approval', approverType: 'SUPER_ADMIN', status: 'PENDING', createdAt: '2026-12-07T10:00:00Z' }]
                : [],
            attachments: [],
            createdAt: '2026-12-07T10:00:00Z',
        }
        db.requirements.push(req)
        db.history[id] = [{ id: 1, action: isSubmit ? 'SUBMITTED' : 'CREATED', oldStatus: null, newStatus: req.status, createdAt: '2026-12-07T10:00:00Z', performedByName: 'Olivia Owner' }]
        return { status: 201, body: { success: true, message: 'Created', data: req } }
    }

    const m = /^\/api\/requirements\/(\d+)(\/.*)?$/.exec(path)
    if (m) {
        const id = Number(m[1])
        const sub = m[2] || ''
        const req = db.requirements.find((r) => r.id === id)
        if (!req) return fail(404, 'REQUIREMENT_NOT_FOUND', 'Requirement not found.')
        const isAdmin = currentProfile.role === 'SUPER_ADMIN'
        const isVendor = currentProfile.role === 'VENDOR'

        if (method === 'GET' && sub === '') {
            return ok({
                ...req,
                canEdit: !isVendor && ['DRAFT', 'REJECTED'].includes(req.status),
                canSubmit: !isVendor && ['DRAFT', 'REJECTED'].includes(req.status),
                canApproveCurrentLevel: isAdmin && req.status === 'PENDING_APPROVAL',
                canHold: !isVendor && req.status === 'OPEN',
                canReopen: !isVendor && ['ON_HOLD', 'CLOSED'].includes(req.status),
                canClose: !isVendor && ['OPEN', 'ON_HOLD'].includes(req.status),
            })
        }
        if (method === 'GET' && sub === '/history') return ok(db.history[id] || [])
        if (method === 'POST' && sub === '/approve') {
            req.status = 'OPEN'
            req.eligibleForAllocation = true
            req.currentApprovalLevel = null
            req.approvals = [{ ...req.approvals[0], status: 'APPROVED', comments: body.comments || null, decidedByName: 'Sam Boss', decidedAt: '2026-12-07T10:05:00Z' }]
            db.history[id].unshift({ id: 2, action: 'APPROVED', oldStatus: 'PENDING_APPROVAL', newStatus: 'OPEN', comments: body.comments, createdAt: '2026-12-07T10:05:00Z', performedByName: 'Sam Boss' })
            return ok({ ...req, canApproveCurrentLevel: false, canHold: true, canClose: true })
        }
        if (method === 'POST' && sub === '/hold') {
            req.status = 'ON_HOLD'
            req.eligibleForAllocation = false
            req.statusReason = body.reason
            return ok({ ...req, canHold: false, canReopen: true, canClose: true })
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

beforeEach(() => {
    db = newDb()
    currentProfile = approvedClientUser
    backend = installFakeBackend({
        accounts: {
            'owner@acme.test': { password: 'Str0ng!Pass', profile: approvedClientUser },
            'boss@vms.test': { password: 'Str0ng!Pass', profile: superAdminProfile },
            'vendor@staffing.test': { password: 'Str0ng!Pass', profile: vendorUser },
        },
        currentProfile: () => currentProfile,
        extra: requirementApi,
    })
})

afterEach(() => backend.restore())

describe('M4 Requirement Management', () => {
    it('validates invalid budget on requirement creation before calling API', async () => {
        const user = userEvent.setup()
        start('/login')
        await signIn(user, 'owner@acme.test')
        await user.click(await screen.findByRole('link', { name: 'Requirements' }))
        await user.click(await screen.findByRole('link', { name: /new requirement/i }))

        await user.type(await screen.findByLabelText(/requirement title/i), 'Java Developer')
        await user.type(screen.getByLabelText(/job description/i), 'Build Spring Boot services')
        await user.type(screen.getByLabelText(/skill 1/i), 'Java')
        await user.type(screen.getByLabelText(/^location/i), 'Bengaluru')
        await user.type(screen.getByLabelText(/minimum ctc budget/i), '2500000')
        await user.type(screen.getByLabelText(/maximum ctc budget/i), '1500000')

        await user.click(screen.getByRole('button', { name: /submit for approval/i }))
        expect(await screen.findByText(/minimum budget must not be greater than maximum budget/i)).toBeInTheDocument()
        expect(backend.calls.filter((c) => c.method === 'POST' && c.path === '/api/requirements')).toHaveLength(0)
    })

    it('acceptance scenario: client submits Java Developer requirement and Super Admin approves it to Open', async () => {
        const user = userEvent.setup()
        start('/login')
        await signIn(user, 'owner@acme.test')
        await user.click(await screen.findByRole('link', { name: 'Requirements' }))
        await user.click(await screen.findByRole('link', { name: /new requirement/i }))

        await user.type(await screen.findByLabelText(/requirement title/i), 'Java Developer')
        await user.type(screen.getByLabelText(/job description/i), 'Build scalable REST microservices in Java and Spring Boot.')
        await user.type(screen.getByLabelText(/skill 1/i), 'Java')
        await user.type(screen.getByLabelText(/^location/i), 'Bengaluru')
        await user.type(screen.getByLabelText(/minimum ctc budget/i), '1200000')
        await user.type(screen.getByLabelText(/maximum ctc budget/i), '1800000')

        await user.click(screen.getByRole('button', { name: /submit for approval/i }))
        expect(await screen.findByText(/REQ-2026-00101 · Java Developer/i)).toBeInTheDocument()
        expect(screen.getByText('Pending approval')).toBeInTheDocument()

        // Sign out and sign in as Super Admin to approve
        await user.click(screen.getByRole('button', { name: /sign out/i }))
        currentProfile = superAdminProfile
        await signIn(user, 'boss@vms.test')
        await user.click(await screen.findByRole('link', { name: 'Requirements' }))
        await user.click(await screen.findByRole('link', { name: /review/i }))

        await user.click(await screen.findByRole('button', { name: /^approve$/i }))
        await user.type(await screen.findByLabelText(/approval comments/i), 'Approved for vendor allocation')
        await user.click(screen.getByRole('button', { name: /confirm approval/i }))

        await waitFor(() => expect(screen.getByText('Open')).toBeInTheDocument())
        expect(screen.getByText('Eligible for vendor allocation')).toBeInTheDocument()
    })

    it('hides create and management actions from Vendor users', async () => {
        const user = userEvent.setup()
        currentProfile = vendorUser
        start('/login')
        await signIn(user, 'vendor@staffing.test')
        await user.click(await screen.findByRole('link', { name: 'Requirements' }))
        expect(await screen.findByText(/hiring requirements allocated to your organization/i)).toBeInTheDocument()
        expect(screen.queryByRole('link', { name: /new requirement/i })).not.toBeInTheDocument()
    })
})