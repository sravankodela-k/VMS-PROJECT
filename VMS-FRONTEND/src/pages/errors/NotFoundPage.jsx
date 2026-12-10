import { Link } from 'react-router-dom'

export default function NotFoundPage() {
  return (
    <div className="center-page">
      <h1>404</h1>
      <h2>Page not found</h2>
      <p className="muted">The page you are looking for does not exist.</p>
      <Link className="btn btn-primary" to="/dashboard">Back to dashboard</Link>
    </div>
  )
}
