import { useState } from 'react'
import { Link, useSearchParams } from 'react-router-dom'
import Alert from '../../components/common/Alert'
import PageHeader from '../../components/common/PageHeader'
import Pagination from '../../components/common/Pagination'
import RequirementStatusBadge from '../../components/requirement/RequirementStatusBadge'
import Badge from '../../components/common/Badge'
import DataTable from '../../components/tables/DataTable'
import { useAuth } from '../../hooks/useAuth'
import { useDebounce } from '../../hooks/useDebounce'
import { useLoader } from '../../hooks/useLoader'
import { requirementService } from '../../services/requirementService'
import { EMPLOYMENT_TYPES, REQUIREMENT_PRIORITIES, REQUIREMENT_STATUS, WORK_MODES } from '../../utils/constants'
import { formatDateTime } from '../../utils/format'

export default function RequirementsPage() {
    const { user, hasPermission } = useAuth()
    const [params, setParams] = useSearchParams()
    const status = params.get('status') || ''
    const pendingMyApproval = params.get('pendingMyApproval') === 'true'
    const [q, setQ] = useState('')
    const [workMode, setWorkMode] = useState('')
    const [employmentType, setEmploymentType] = useState('')
    const [skill, setSkill] = useState('')
    const debouncedQ = useDebounce(q)
    const debouncedSkill = useDebounce(skill)
    const [sort, setSort] = useState({ field: 'createdAt', dir: 'desc' })
    const [page, setPage] = useState(0)
    const [size, setSize] = useState(10)

    const canCreate = Boolean(user.clientId) || hasPermission('REQUIREMENT_CREATE')
    const isVendor = user.role === 'VENDOR'

    const { data: stats } = useLoader(() => requirementService.stats(), [])
    const { data, loading, error } = useLoader(
        () =>
            requirementService.search({
                q: debouncedQ,
                status,
                workMode,
                employmentType,
                skill: debouncedSkill,
                pendingMyApproval: pendingMyApproval ? 'true' : undefined,
                page,
                size,
                sort: `${sort.field},${sort.dir}`,
            }),
        [debouncedQ, status, workMode, employmentType, debouncedSkill, pendingMyApproval, page, size, sort],
    )

    const onSort = (field) => {
        setSort((s) => (s.field === field ? { field, dir: s.dir === 'asc' ? 'desc' : 'asc' } : { field, dir: 'asc' }))
        setPage(0)
    }

    const updateFilter = (nextStatus, nextPending = false) => {
        const next = {}
        if (nextStatus) next.status = nextStatus
        if (nextPending) next.pendingMyApproval = 'true'
        setParams(next)
        setPage(0)
    }

    const columns = [
        {
            key: 'title',
            header: 'Requirement',
            sortField: 'title',
            render: (r) => (
                <>
                    <strong>{r.title}</strong>
                    <br />
                    <span className="muted">
            {r.requirementCode} · {r.clientName}
          </span>
                </>
            ),
        },
        {
            key: 'skills',
            header: 'Mandatory skills',
            render: (r) => (
                <div className="chips">
                    {(r.mandatorySkills || []).slice(0, 4).map((s) => (
                        <span key={s} className="chip">
              {s}
            </span>
                    ))}
                    {(r.mandatorySkills || []).length > 4 && <span className="muted">+{r.mandatorySkills.length - 4}</span>}
                </div>
            ),
        },
        {
            key: 'location',
            header: 'Location & mode',
            render: (r) => (
                <>
                    {r.location}
                    <br />
                    <span className="muted">
            {WORK_MODES[r.workMode] || r.workMode} · {EMPLOYMENT_TYPES[r.employmentType] || r.employmentType}
          </span>
                </>
            ),
        },
        {
            key: 'range',
            header: 'Exp & CTC',
            render: (r) => (
                <>
                    {r.minExperienceYears}–{r.maxExperienceYears} yrs
                    <br />
                    <span className="muted">
            {r.currency} {Number(r.minCtc).toLocaleString()}–{Number(r.maxCtc).toLocaleString()}
          </span>
                </>
            ),
        },
        {
            key: 'openings',
            header: 'Openings',
            sortField: 'openings',
            render: (r) => {
                const [pLabel, pTone] = REQUIREMENT_PRIORITIES[r.priority] || [r.priority, 'neutral']
                return (
                    <>
                        <strong>{r.openings}</strong> <span className="muted">({r.filledOpenings} filled)</span>
                        <br />
                        <Badge tone={pTone}>{pLabel}</Badge>
                    </>
                )
            },
        },
        {
            key: 'status',
            header: 'Status',
            sortField: 'status',
            render: (r) => (
                <>
                    <RequirementStatusBadge status={r.status} />
                    {r.status === 'PENDING_APPROVAL' && r.totalApprovalLevels && (
                        <>
                            <br />
                            <span className="muted">
                Level {r.currentApprovalLevel}/{r.totalApprovalLevels}
              </span>
                        </>
                    )}
                </>
            ),
        },
        {
            key: 'createdAt',
            header: 'Created',
            sortField: 'createdAt',
            render: (r) => formatDateTime(r.createdAt),
        },
        {
            key: 'actions',
            header: '',
            render: (r) => (
                <div className="row-actions">
                    <Link className="btn btn-ghost btn-sm" to={`/requirements/${r.id}`}>
                        {r.status === 'PENDING_APPROVAL' ? 'Review' : 'Open'}
                    </Link>
                </div>
            ),
        },
    ]

    return (
        <>
            <PageHeader
                title="Requirements"
                subtitle={
                    isVendor
                        ? 'Hiring requirements allocated to your organization.'
                        : 'Create, submit, approve and manage hiring requirements.'
                }
                actions={
                    <div className="row-actions">
                        {hasPermission('APPROVAL_CONFIG_MANAGE') && (
                            <Link className="btn btn-ghost" to="/approval-levels">
                                Approval workflows
                            </Link>
                        )}
                        {canCreate && (
                            <Link className="btn btn-primary" to="/requirements/new">
                                New requirement
                            </Link>
                        )}
                    </div>
                }
            />

            {stats && (
                <div className="stat-grid">
                    <div className="stat-card">
                        <span>Total</span>
                        <strong>{stats.total}</strong>
                        <button type="button" className="link-btn" onClick={() => updateFilter('', false)}>
                            View all
                        </button>
                    </div>
                    {!isVendor && (
                        <div className="stat-card">
                            <span>Awaiting my approval</span>
                            <strong>{stats.awaitingMyApproval}</strong>
                            <button type="button" className="link-btn" onClick={() => updateFilter('PENDING_APPROVAL', true)}>
                                Review queue
                            </button>
                        </div>
                    )}
                    <div className="stat-card">
                        <span>Open (allocatable)</span>
                        <strong>{stats.open}</strong>
                        <button type="button" className="link-btn" onClick={() => updateFilter('OPEN', false)}>
                            Filter open
                        </button>
                    </div>
                    {!isVendor && (
                        <div className="stat-card">
                            <span>Drafts</span>
                            <strong>{stats.draft}</strong>
                            <button type="button" className="link-btn" onClick={() => updateFilter('DRAFT', false)}>
                                Filter drafts
                            </button>
                        </div>
                    )}
                    <div className="stat-card">
                        <span>On hold</span>
                        <strong>{stats.onHold}</strong>
                        <button type="button" className="link-btn" onClick={() => updateFilter('ON_HOLD', false)}>
                            Filter on hold
                        </button>
                    </div>
                </div>
            )}

            <Alert>{error}</Alert>

            <section className="card">
                <div className="toolbar">
                    <input
                        type="search"
                        placeholder="Search title, code, location or client…"
                        value={q}
                        onChange={(e) => {
                            setQ(e.target.value)
                            setPage(0)
                        }}
                        aria-label="Search requirements"
                    />
                    <input
                        type="search"
                        placeholder="Filter by skill…"
                        value={skill}
                        onChange={(e) => {
                            setSkill(e.target.value)
                            setPage(0)
                        }}
                        aria-label="Filter by skill"
                    />
                    <select value={status} onChange={(e) => updateFilter(e.target.value, false)} aria-label="Filter by status">
                        <option value="">All statuses</option>
                        {Object.entries(REQUIREMENT_STATUS)
                            .filter(([key]) => !isVendor || ['OPEN', 'ON_HOLD', 'CLOSED'].includes(key))
                            .map(([value, [label]]) => (
                                <option key={value} value={value}>
                                    {label}
                                </option>
                            ))}
                    </select>
                    <select
                        value={workMode}
                        onChange={(e) => {
                            setWorkMode(e.target.value)
                            setPage(0)
                        }}
                        aria-label="Filter by work mode"
                    >
                        <option value="">All work modes</option>
                        {Object.entries(WORK_MODES).map(([value, label]) => (
                            <option key={value} value={value}>
                                {label}
                            </option>
                        ))}
                    </select>
                    <select
                        value={employmentType}
                        onChange={(e) => {
                            setEmploymentType(e.target.value)
                            setPage(0)
                        }}
                        aria-label="Filter by employment type"
                    >
                        <option value="">All employment types</option>
                        {Object.entries(EMPLOYMENT_TYPES).map(([value, label]) => (
                            <option key={value} value={value}>
                                {label}
                            </option>
                        ))}
                    </select>
                    {!isVendor && (
                        <label className="inline-label">
                            <input
                                type="checkbox"
                                checked={pendingMyApproval}
                                onChange={(e) => updateFilter(e.target.checked ? 'PENDING_APPROVAL' : '', e.target.checked)}
                            />
                            Awaiting my approval
                        </label>
                    )}
                </div>

                <DataTable
                    columns={columns}
                    rows={data?.content || []}
                    loading={loading}
                    sort={sort}
                    onSort={onSort}
                    emptyTitle="No requirements match your filters"
                />
                <Pagination
                    page={page}
                    size={size}
                    totalPages={data?.totalPages || 0}
                    totalElements={data?.totalElements || 0}
                    onPageChange={setPage}
                    onSizeChange={(s) => {
                        setSize(s)
                        setPage(0)
                    }}
                />
            </section>
        </>
    )
}