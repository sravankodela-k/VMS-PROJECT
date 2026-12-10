import { Link } from 'react-router-dom'

export default function ForbiddenPage() {
  return (
    <div className="center-page">
      <h1>403</h1>
      <h2>You do not have access to this page</h2>
      <p className="muted">Your role does not include the permission required for this screen.</p>
      <Link className="btn btn-primary" to="/dashboard">Back to dashboard</Link>
    </div>
  )
}
