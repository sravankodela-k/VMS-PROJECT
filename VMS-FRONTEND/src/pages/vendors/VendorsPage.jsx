import { useState } from 'react'
import { Link, useSearchParams } from 'react-router-dom'
import Alert from '../../components/common/Alert'
import PageHeader from '../../components/common/PageHeader'
import Pagination from '../../components/common/Pagination'
import DataTable from '../../components/tables/DataTable'
import { VendorStatusBadge, VendorTierBadge } from '../../components/vendor/VendorBadges'
import { useDebounce } from '../../hooks/useDebounce'
import { useLoader } from '../../hooks/useLoader'
import { vendorService } from '../../services/vendorService'
import { formatDateTime } from '../../utils/format'
import { VENDOR_STATUS, VENDOR_TIERS } from '../../utils/vendorConstants'

export default function VendorsPage() {
  const [params, setParams] = useSearchParams()
  const status = params.get('status') || ''
  const tier = params.get('tier') || ''
  const [q, setQ] = useState('')
  const debounced = useDebounce(q)
  const [sort, setSort] = useState({ field: 'submittedAt', dir: 'desc' })
  const [page, setPage] = useState(0)
  const [size, setSize] = useState(10)

  const { data, loading, error } = useLoader(
    () => vendorService.search({ q: debounced, status, tier, page, size, sort: `${sort.field},${sort.dir}` }),
    [debounced, status, tier, page, size, sort],
  )

  const onSort = (field) => {
    setSort((s) => (s.field === field ? { field, dir: s.dir === 'asc' ? 'desc' : 'asc' } : { field, dir: 'asc' }))
    setPage(0)
  }
  const setFilter = (name) => (event) => {
    const next = new URLSearchParams(params)
    if (event.target.value) next.set(name, event.target.value)
    else next.delete(name)
    setParams(next)
    setPage(0)
  }

  const columns = [
    { key: 'agencyName', header: 'Agency', sortField: 'agencyName', render: (v) => <><strong>{v.agencyName}</strong><br /><span className="muted">{[v.city, v.country].filter(Boolean).join(', ')}</span></> },
    { key: 'contact', header: 'Contact', render: (v) => <>{v.contactName}<br /><span className="muted">{v.contactEmail}</span></> },
    { key: 'status', header: 'Status', sortField: 'status', render: (v) => <VendorStatusBadge status={v.status} /> },
    { key: 'tier', header: 'Tier', sortField: 'tier', render: (v) => <VendorTierBadge tier={v.tier} /> },
    { key: 'submittedAt', header: 'Submitted', sortField: 'submittedAt', render: (v) => formatDateTime(v.submittedAt) },
    { key: 'actions', header: '', render: (v) => <Link className="btn btn-ghost btn-sm" to={`/vendors/${v.id}`}>{v.status === 'PENDING' ? 'Review' : 'Open'}</Link> },
  ]

  return (
    <>
      <PageHeader title="Vendors" subtitle="Staffing agencies: verify registrations, assign tiers and manage accounts." />
      <Alert>{error}</Alert>
      <section className="card">
        <div className="toolbar">
          <input type="search" placeholder="Search agency, city, contact, PAN, GSTIN or registration no.…" value={q} onChange={(e) => { setQ(e.target.value); setPage(0) }} aria-label="Search vendors" />
          <select value={status} onChange={setFilter('status')} aria-label="Filter by status">
            <option value="">All statuses</option>
            {Object.entries(VENDOR_STATUS).map(([value, [label]]) => <option key={value} value={value}>{label}</option>)}
          </select>
          <select value={tier} onChange={setFilter('tier')} aria-label="Filter by tier">
            <option value="">All tiers</option>
            {Object.entries(VENDOR_TIERS).map(([value, [label]]) => <option key={value} value={value}>{label}</option>)}
          </select>
        </div>
        <DataTable columns={columns} rows={data?.content || []} loading={loading} sort={sort} onSort={onSort} emptyTitle="No vendors match your filters" />
        <Pagination page={page} size={size} totalPages={data?.totalPages || 0} totalElements={data?.totalElements || 0} onPageChange={setPage} onSizeChange={(s) => { setSize(s); setPage(0) }} />
      </section>
    </>
  )
}
