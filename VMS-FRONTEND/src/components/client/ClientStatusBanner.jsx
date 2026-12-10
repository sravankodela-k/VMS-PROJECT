import { useEffect, useState } from 'react'
import { Link, useLocation } from 'react-router-dom'
import Alert from '../common/Alert'
import { useAuth } from '../../hooks/useAuth'
import { clientScope } from '../../services/clientService'

/** Shown to client users while their company is not approved. */
export default function ClientStatusBanner() {
  const { user } = useAuth()
  const location = useLocation()
  const [client, setClient] = useState(null)

  useEffect(() => {
    if (!user.clientId) return undefined
    let alive = true
    clientScope('me').get().then((c) => { if (alive) setClient(c) }).catch(() => {})
    return () => { alive = false }
  }, [user.clientId, location.pathname])

  if (!user.clientId || !client || client.status === 'APPROVED') return null
  const messages = {
    PENDING: ['info', 'Your company registration is under review. You will be notified once it is approved. Meanwhile you can complete your profile and documents.'],
    REJECTED: ['error', `Your company registration was rejected${client.statusReason ? `: ${client.statusReason}` : '.'} Update your details and resubmit.`],
    SUSPENDED: ['warning', 'Your company account is suspended. Please contact the VMS team.'],
  }
  const [type, text] = messages[client.status] || ['info', '']
  return (
    <Alert type={type}>
      {text} <Link to="/company">Open company page</Link>
    </Alert>
  )
}
