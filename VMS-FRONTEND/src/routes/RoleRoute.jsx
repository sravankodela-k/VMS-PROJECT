import { Navigate } from 'react-router-dom'
import { useAuth } from '../hooks/useAuth'

/** Restricts a route to one role (used inside the authenticated layout; the backend enforces the same rule). */
export default function RoleRoute({ role, children }) {
  const { user } = useAuth()
  if (user.role !== role) return <Navigate to="/forbidden" replace />
  return children
}
