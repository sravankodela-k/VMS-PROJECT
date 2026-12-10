import { useState } from 'react'
import { useNavigate } from 'react-router-dom'
import Alert from '../../components/common/Alert'
import EmptyState from '../../components/common/EmptyState'
import PageHeader from '../../components/common/PageHeader'
import Pagination from '../../components/common/Pagination'
import Spinner from '../../components/common/Spinner'
import { useLoader } from '../../hooks/useLoader'
import { useToast } from '../../hooks/useToast'
import { notificationService } from '../../services/notificationService'
import { formatDateTime } from '../../utils/format'

export default function NotificationsPage() {
  const navigate = useNavigate()
  const toast = useToast()
  const [unreadOnly, setUnreadOnly] = useState(false)
  const [page, setPage] = useState(0)
  const [size, setSize] = useState(10)
  const { data, loading, error, reload } = useLoader(() => notificationService.mine({ unreadOnly, page, size }), [unreadOnly, page, size])
  const rows = data?.content || []

  const open = async (n) => {
    if (!n.read) {
      try { await notificationService.markRead(n.id) } catch { /* ignore */ }
    }
    if (n.link) navigate(n.link)
    else reload()
  }

  const markAll = async () => {
    try {
      const result = await notificationService.markAllRead()
      toast.success(`${result.updated} notification(s) marked as read`)
      reload()
    } catch (e) {
      toast.error(e.message)
    }
  }

  return (
    <>
      <PageHeader
        title="Notifications"
        subtitle="Updates about your registrations, approvals and documents."
        actions={<button type="button" className="btn btn-ghost" onClick={markAll}>Mark all as read</button>}
      />
      <Alert>{error}</Alert>
      <section className="card">
        <div className="toolbar">
          <label className="inline-label"><input type="checkbox" checked={unreadOnly} onChange={(e) => { setUnreadOnly(e.target.checked); setPage(0) }} /> Unread only</label>
        </div>
        {loading && <Spinner />}
        {!loading && rows.length === 0 && <EmptyState title="No notifications" />}
        <ul className="notification-list">
          {rows.map((n) => (
            <li key={n.id}>
              <button type="button" className={`notification ${n.read ? '' : 'unread'}`} onClick={() => open(n)}>
                <strong>{n.title}</strong>
                <span>{n.message}</span>
                <small className="muted">{formatDateTime(n.createdAt)}</small>
              </button>
            </li>
          ))}
        </ul>
        <Pagination page={page} size={size} totalPages={data?.totalPages || 0} totalElements={data?.totalElements || 0} onPageChange={setPage} onSizeChange={(s) => { setSize(s); setPage(0) }} />
      </section>
    </>
  )
}
