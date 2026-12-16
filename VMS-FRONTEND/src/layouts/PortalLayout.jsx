import { useState } from 'react'
import { NavLink, Outlet, useNavigate } from 'react-router-dom'
import ClientStatusBanner from '../components/client/ClientStatusBanner'
import Badge from '../components/common/Badge'
import NotificationBell from '../components/common/NotificationBell'
import VendorStatusBanner from '../components/vendor/VendorStatusBanner'
import { useAuth } from '../hooks/useAuth'
import { ROLE_LABELS } from '../utils/constants'
import { initials } from '../utils/format'

const ADMIN_NAV = [
  { to: '/clients', label: 'Clients', permission: 'CLIENT_VIEW' },
  { to: '/vendors', label: 'Vendors', permission: 'VENDOR_VIEW' },
  { to: '/requirements', label: 'Requirements', permission: 'REQUIREMENT_VIEW' },
  { to: '/allocations', label: 'Allocations', permission: 'ALLOCATION_VIEW' },
  { to: '/allocation-rules', label: 'Allocation rules', permission: 'ALLOCATION_RULE_MANAGE' },
  { to: '/approval-levels', label: 'Approval workflows', permission: 'APPROVAL_CONFIG_MANAGE' },
  { to: '/master-data', label: 'Master data', permission: 'MASTER_DATA_MANAGE' },
  { to: '/users', label: 'Users', permission: 'USER_VIEW' },
  { to: '/roles', label: 'Roles', permission: 'ROLE_VIEW' },
  { to: '/permissions', label: 'Permissions', permission: 'PERMISSION_VIEW' },
  { to: '/security-events', label: 'Security events', permission: 'SECURITY_EVENT_VIEW_ALL' },
]

const ACCOUNT_NAV = [
  { to: '/notifications', label: 'Notifications' },
  { to: '/profile', label: 'My profile' },
  { to: '/sessions', label: 'Sessions & devices' },
  { to: '/login-history', label: 'My login history' },
]
export default function PortalLayout({ portalName }) {
  const { user, logout, hasPermission } = useAuth()
  const navigate = useNavigate()
  const [open, setOpen] = useState(false)

  const adminItems = ADMIN_NAV.filter((item) => hasPermission(item.permission))
  const linkClass = ({ isActive }) => `nav-link ${isActive ? 'active' : ''}`

  const handleLogout = async () => {
    await logout()
    navigate('/login', { replace: true })
  }

  return (
      <div className="shell">
        <aside className={`sidebar ${open ? 'open' : ''}`}>
          <div className="brand">
            <span className="brand-mark">V</span>
            <div>
              <strong>VendorFlow</strong>
              <small>{portalName}</small>
            </div>
          </div>
          <nav onClick={() => setOpen(false)}>
            <NavLink to="/dashboard" className={linkClass}>
              Dashboard
            </NavLink>
            {user.clientId && (
                <>
                  <NavLink to="/company" className={linkClass}>
                    My company
                  </NavLink>
                  <NavLink to="/requirements" className={linkClass}>
                    Requirements
                  </NavLink>
                </>
            )}
            {!user.clientId && !hasPermission('REQUIREMENT_VIEW') && hasPermission('REQUIREMENT_VIEW_ALLOCATED') && (
                <NavLink to="/requirements" className={linkClass}>
                  Requirements
                </NavLink>
            )}
            {user.role === 'VENDOR' && (
                <NavLink to="/agency" className={linkClass}>
                  My agency
                </NavLink>
            )}


            {user.clientId && (
                <NavLink to="/allocations" className={linkClass}>Vendor allocations</NavLink>
            )}
            {user.role === 'VENDOR' && hasPermission('ALLOCATION_VIEW_OWN') && (
                <NavLink to="/allocations" className={linkClass}>My allocations</NavLink>
            )}


            {user.role === 'CLIENT' && (
                <NavLink to="/approved-vendors" className={linkClass}>
                  Approved vendors
                </NavLink>
            )}
            {adminItems.length > 0 && <div className="nav-heading">Administration</div>}
            {adminItems.map((item) => (
                <NavLink key={item.to} to={item.to} className={linkClass}>
                  {item.label}
                </NavLink>
            ))}
            <div className="nav-heading">My account</div>
            {ACCOUNT_NAV.map((item) => (
                <NavLink key={item.to} to={item.to} className={linkClass}>
                  {item.label}
                </NavLink>
            ))}
          </nav>
        </aside>
        {open && <div className="scrim" onClick={() => setOpen(false)} />}

        <div className="main">
          <header className="topbar">
            <button type="button" className="icon-btn menu-btn" onClick={() => setOpen((o) => !o)} aria-label="Toggle menu">
              ☰
            </button>
            <div className="topbar-spacer" />
            <NotificationBell />
            <div className="user-chip">
              <span className="avatar">{initials(user.fullName)}</span>
              <div className="user-meta">
                <strong>{user.fullName}</strong>
                <Badge tone="info">{ROLE_LABELS[user.role] || user.role}</Badge>
              </div>
            </div>
            <button type="button" className="btn btn-ghost btn-sm" onClick={handleLogout}>
              Sign out
            </button>
          </header>
          <main className="content">
            <ClientStatusBanner />
            <VendorStatusBanner />
            <Outlet />
          </main>
        </div>
      </div>
  )
}