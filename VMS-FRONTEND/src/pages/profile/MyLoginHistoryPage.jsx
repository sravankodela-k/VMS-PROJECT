import { useEffect, useState } from 'react'
import Alert from '../../components/common/Alert'
import PageHeader from '../../components/common/PageHeader'
import Pagination from '../../components/common/Pagination'
import LoginHistoryTable from '../../components/tables/LoginHistoryTable'
import { securityEventService } from '../../services/securityEventService'

export default function MyLoginHistoryPage() {
  const [page, setPage] = useState(0)
  const [size, setSize] = useState(10)
  const [data, setData] = useState({ content: [], totalPages: 0, totalElements: 0 })
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState('')

  useEffect(() => {
    let cancelled = false
    setLoading(true)
    securityEventService
      .mine({ page, size })
      .then((result) => { if (!cancelled) { setData(result); setError('') } })
      .catch((e) => { if (!cancelled) setError(e.message) })
      .finally(() => { if (!cancelled) setLoading(false) })
    return () => { cancelled = true }
  }, [page, size])

  return (
    <>
      <PageHeader title="My login history" subtitle="Sign-ins and security events on your account. Report anything you do not recognise." />
      <Alert>{error}</Alert>
      <section className="card">
        <LoginHistoryTable rows={data.content} loading={loading} />
        <Pagination page={page} size={size} totalPages={data.totalPages} totalElements={data.totalElements} onPageChange={setPage} onSizeChange={(s) => { setSize(s); setPage(0) }} />
      </section>
    </>
  )
}
