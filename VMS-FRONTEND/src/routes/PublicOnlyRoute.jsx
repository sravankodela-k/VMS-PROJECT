import { Navigate } from 'react-router-dom'
import Spinner from '../components/common/Spinner'
import { useAuth } from '../hooks/useAuth'

/** Login / forgot / reset pages: signed-in users are sent to the dashboard instead. */
export default function PublicOnlyRoute({ children }) {
  const { user, loading } = useAuth()
  if (loading) return <Spinner fullPage label="Loading…" />
  if (user) return <Navigate to="/dashboard" replace />
  return children
}
