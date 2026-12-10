import { Navigate, useLocation } from 'react-router-dom'
import Spinner from '../components/common/Spinner'
import { useAuth } from '../hooks/useAuth'

/**
 * Guards a route. Without a user -> login. With a forced password change -> change-password.
 * With a missing permission -> 403 page. (The backend enforces the same rules on every API call.)
 */
export default function ProtectedRoute({ permission, anyPermission, clientOnly, allowClient = false, children }) {
  const { user, loading, hasPermission, hasAnyPermission } = useAuth()
  const location = useLocation()

  if (loading) return <Spinner fullPage label="Loading your session…" />
  if (!user) return <Navigate to="/login" replace state={{ from: location }} />
  if (user.mustChangePassword && location.pathname !== '/change-password') {
    return <Navigate to="/change-password" replace />
  }
  if (clientOnly && !user.clientId) return <Navigate to="/forbidden" replace />
  if (allowClient && user.clientId) return children
  if (permission && !hasPermission(permission)) return <Navigate to="/forbidden" replace />
  if (anyPermission && !hasAnyPermission(anyPermission)) return <Navigate to="/forbidden" replace />
  return children
}
