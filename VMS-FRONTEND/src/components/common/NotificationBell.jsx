import { useCallback, useEffect, useState } from 'react'
import { Link, useLocation, useNavigate } from 'react-router-dom'
import { notificationService } from '../../services/notificationService'
import { formatRelative } from '../../utils/format'

export default function NotificationBell() {
  const navigate = useNavigate()
  const location = useLocation()
  const [count, setCount] = useState(0)
  const [open, setOpen] = useState(false)
  const [items, setItems] = useState([])

  const loadCount = useCallback(() => notificationService.unreadCount().then(setCount).catch(() => {}), [])

  useEffect(() => {
    loadCount()
    const timer = setInterval(loadCount, 60000)
    return () => clearInterval(timer)
  }, [loadCount, location.pathname])

  const toggle = async () => {
    const next = !open
    setOpen(next)
    if (next) {
      try {
        setItems((await notificationService.mine({ page: 0, size: 6 })).content)
      } catch {
        setItems([])
      }
    }
  }

  const openItem = async (item) => {
    setOpen(false)
    if (!item.read) {
      try {
        await notificationService.markRead(item.id)
        loadCount()
      } catch {
        // navigation still works
      }
    }
    if (item.link) navigate(item.link)
  }

  return (
    <div className="bell">
      <button type="button" className="icon-btn bell-btn" onClick={toggle} aria-label={`Notifications (${count} unread)`} aria-expanded={open}>
        🔔{count > 0 && <span className="bell-count">{count > 99 ? '99+' : count}</span>}
      </button>
      {open && (
        <div className="dropdown" role="menu">
          <div className="dropdown-head"><strong>Notifications</strong><Link to="/notifications" onClick={() => setOpen(false)}>View all</Link></div>
          {items.length === 0 && <p className="muted dropdown-empty">You are all caught up.</p>}
          {items.map((n) => (
            <button key={n.id} type="button" className={`dropdown-item ${n.read ? '' : 'unread'}`} onClick={() => openItem(n)}>
              <strong>{n.title}</strong>
              <span>{n.message}</span>
              <small className="muted">{formatRelative(n.createdAt)}</small>
            </button>
          ))}
        </div>
      )}
    </div>
  )
}
