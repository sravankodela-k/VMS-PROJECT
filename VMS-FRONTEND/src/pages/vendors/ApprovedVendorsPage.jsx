import { useState } from 'react'
import Alert from '../../components/common/Alert'
import PageHeader from '../../components/common/PageHeader'
import Pagination from '../../components/common/Pagination'
import DataTable from '../../components/tables/DataTable'
import { VendorTierBadge } from '../../components/vendor/VendorBadges'
import { useDebounce } from '../../hooks/useDebounce'
import { useLoader } from '../../hooks/useLoader'
import { vendorService } from '../../services/vendorService'

/** "Client: view approved vendors": approved agencies only, with public fields (no KYC, bank or contact data). */
export default function ApprovedVendorsPage() {
  const [q, setQ] = useState('')
  const debounced = useDebounce(q)
  const [sort, setSort] = useState({ field: 'agencyName', dir: 'asc' })
  const [page, setPage] = useState(0)
  const [size, setSize] = useState(10)
  const { data, loading, error } = useLoader(
    () => vendorService.approved({ q: debounced, page, size, sort: `${sort.field},${sort.dir}` }),
    [debounced, page, size, sort],
  )

  const onSort = (field) => {
    setSort((s) => (s.field === field ? { field, dir: s.dir === 'asc' ? 'desc' : 'asc' } : { field, dir: 'asc' }))
    setPage(0)
  }

  const columns = [
    { key: 'agencyName', header: 'Agency', sortField: 'agencyName', render: (v) => <strong>{v.agencyName}</strong> },
    { key: 'tier', header: 'Tier', sortField: 'tier', render: (v) => <VendorTierBadge tier={v.tier} /> },
    { key: 'city', header: 'Location', sortField: 'city', render: (v) => [v.city, v.state, v.country].filter(Boolean).join(', ') },
    { key: 'website', header: 'Website', render: (v) => (v.website ? <a href={v.website} target="_blank" rel="noopener noreferrer">{v.website}</a> : '—') },
    { key: 'description', header: 'About' },
  ]

  return (
    <>
      <PageHeader title="Approved vendors" subtitle="Staffing agencies verified and empanelled by the VMS team." />
      <Alert>{error}</Alert>
      <section className="card">
        <div className="toolbar">
          <input type="search" placeholder="Search by agency name or city…" value={q} onChange={(e) => { setQ(e.target.value); setPage(0) }} aria-label="Search approved vendors" />
        </div>
        <DataTable columns={columns} rows={data?.content || []} loading={loading} sort={sort} onSort={onSort} emptyTitle="No approved vendors yet" />
        <Pagination page={page} size={size} totalPages={data?.totalPages || 0} totalElements={data?.totalElements || 0} onPageChange={setPage} onSizeChange={(s) => { setSize(s); setPage(0) }} />
      </section>
    </>
  )
}
