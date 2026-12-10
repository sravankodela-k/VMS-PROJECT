import { useState } from 'react'
import { Link, useSearchParams } from 'react-router-dom'
import Alert from '../../components/common/Alert'
import PageHeader from '../../components/common/PageHeader'
import Pagination from '../../components/common/Pagination'
import ClientStatusBadge from '../../components/client/ClientStatusBadge'
import DataTable from '../../components/tables/DataTable'
import { useDebounce } from '../../hooks/useDebounce'
import { useLoader } from '../../hooks/useLoader'
import { clientService } from '../../services/clientService'
import { CLIENT_STATUS } from '../../utils/constants'
import { formatDateTime } from '../../utils/format'

export default function ClientsPage() {
  const [params, setParams] = useSearchParams()
  const status = params.get('status') || ''
  const [q, setQ] = useState('')
  const debounced = useDebounce(q)
  const [sort, setSort] = useState({ field: 'submittedAt', dir: 'desc' })
  const [page, setPage] = useState(0)
  const [size, setSize] = useState(10)

  const { data, loading, error } = useLoader(
    () => clientService.search({ q: debounced, status, page, size, sort: `${sort.field},${sort.dir}` }),
    [debounced, status, page, size, sort],
  )

  const onSort = (field) => {
    setSort((s) => (s.field === field ? { field, dir: s.dir === 'asc' ? 'desc' : 'asc' } : { field, dir: 'asc' }))
    setPage(0)
  }

  const setStatus = (value) => {
    setParams(value ? { status: value } : {})
    setPage(0)
  }

  const columns = [
    { key: 'companyName', header: 'Company', sortField: 'companyName', render: (c) => <><strong>{c.companyName}</strong><br /><span className="muted">{[c.city, c.country].filter(Boolean).join(', ')}</span></> },
    { key: 'contact', header: 'Primary contact', render: (c) => (c.contactName ? <>{c.contactName}<br /><span className="muted">{c.contactEmail}</span></> : '—') },
    { key: 'status', header: 'Status', sortField: 'status', render: (c) => <ClientStatusBadge status={c.status} /> },
    { key: 'submittedAt', header: 'Submitted', sortField: 'submittedAt', render: (c) => formatDateTime(c.submittedAt) },
    { key: 'actions', header: '', render: (c) => <Link className="btn btn-ghost btn-sm" to={`/clients/${c.id}`}>{c.status === 'PENDING' ? 'Review' : 'Open'}</Link> },
  ]

  return (
    <>
      <PageHeader title="Clients" subtitle="Client companies: verify registrations and manage accounts." />
      <Alert>{error}</Alert>
      <section className="card">
        <div className="toolbar">
          <input type="search" placeholder="Search company, city, PAN, GSTIN or registration no.…" value={q} onChange={(e) => { setQ(e.target.value); setPage(0) }} aria-label="Search clients" />
          <select value={status} onChange={(e) => setStatus(e.target.value)} aria-label="Filter by status">
            <option value="">All statuses</option>
            {Object.entries(CLIENT_STATUS).map(([value, [label]]) => <option key={value} value={value}>{label}</option>)}
          </select>
        </div>
        <DataTable columns={columns} rows={data?.content || []} loading={loading} sort={sort} onSort={onSort} emptyTitle="No clients match your filters" />
        <Pagination page={page} size={size} totalPages={data?.totalPages || 0} totalElements={data?.totalElements || 0} onPageChange={setPage} onSizeChange={(s) => { setSize(s); setPage(0) }} />
      </section>
    </>
  )
}
