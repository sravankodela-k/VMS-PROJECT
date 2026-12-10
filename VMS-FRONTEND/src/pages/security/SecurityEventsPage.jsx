import { useEffect, useState } from 'react'
import Alert from '../../components/common/Alert'
import PageHeader from '../../components/common/PageHeader'
import Pagination from '../../components/common/Pagination'
import LoginHistoryTable from '../../components/tables/LoginHistoryTable'
import { useDebounce } from '../../hooks/useDebounce'
import { securityEventService } from '../../services/securityEventService'
import { EVENT_TYPES } from '../../utils/constants'

export default function SecurityEventsPage() {
  const [filters, setFilters] = useState({ email: '', eventType: '', success: '', from: '', to: '' })
  const debouncedEmail = useDebounce(filters.email)
  const [page, setPage] = useState(0)
  const [size, setSize] = useState(10)
  const [data, setData] = useState({ content: [], totalPages: 0, totalElements: 0 })
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState('')

  useEffect(() => {
    let cancelled = false
    setLoading(true)
    securityEventService
      .search({ email: debouncedEmail, eventType: filters.eventType, success: filters.success, from: filters.from, to: filters.to, page, size })
      .then((result) => { if (!cancelled) { setData(result); setError('') } })
      .catch((e) => { if (!cancelled) setError(e.message) })
      .finally(() => { if (!cancelled) setLoading(false) })
    return () => { cancelled = true }
  }, [debouncedEmail, filters.eventType, filters.success, filters.from, filters.to, page, size])

  const setFilter = (name) => (event) => {
    setFilters((f) => ({ ...f, [name]: event.target.value }))
    setPage(0)
  }

  return (
    <>
      <PageHeader title="Security events" subtitle="Login history and security events for every account on the platform." />
      <Alert>{error}</Alert>
      <section className="card">
        <div className="toolbar">
          <input type="search" placeholder="Search by email…" value={filters.email} onChange={setFilter('email')} aria-label="Search by email" />
          <select value={filters.eventType} onChange={setFilter('eventType')} aria-label="Event type">
            <option value="">All events</option>
            {EVENT_TYPES.map(([value, label]) => <option key={value} value={value}>{label}</option>)}
          </select>
          <select value={filters.success} onChange={setFilter('success')} aria-label="Result">
            <option value="">Any result</option>
            <option value="true">Success</option>
            <option value="false">Failed</option>
          </select>
          <label className="inline-label">From <input type="date" value={filters.from} max={filters.to || undefined} onChange={setFilter('from')} /></label>
          <label className="inline-label">To <input type="date" value={filters.to} min={filters.from || undefined} onChange={setFilter('to')} /></label>
        </div>
        <LoginHistoryTable rows={data.content} loading={loading} showUser />
        <Pagination page={page} size={size} totalPages={data.totalPages} totalElements={data.totalElements} onPageChange={setPage} onSizeChange={(s) => { setSize(s); setPage(0) }} />
      </section>
    </>
  )
}
