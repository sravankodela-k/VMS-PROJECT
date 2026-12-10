import { useEffect, useState } from 'react'
import { Link, useLocation } from 'react-router-dom'
import Alert from '../common/Alert'
import { useAuth } from '../../hooks/useAuth'
import { vendorScope } from '../../services/vendorService'

/** Shown to vendor users while their agency is not approved. */
export default function VendorStatusBanner() {
  const { user } = useAuth()
  const location = useLocation()
  const [vendor, setVendor] = useState(null)
  const isVendorUser = user.role === 'VENDOR'

  useEffect(() => {
    if (!isVendorUser) return undefined
    let alive = true
    vendorScope('me').get().then((v) => { if (alive) setVendor(v) }).catch(() => {})
    return () => { alive = false }
  }, [isVendorUser, location.pathname])

  if (!isVendorUser || !vendor || vendor.status === 'APPROVED') return null
  const messages = {
    PENDING: ['info', 'Your agency registration is under review. You will be notified once it is approved. Meanwhile you can complete your profile, documents and bank details.'],
    REJECTED: ['error', `Your agency registration was rejected${vendor.statusReason ? `: ${vendor.statusReason}` : '.'} Update your details and resubmit.`],
    SUSPENDED: ['warning', 'Your agency account is suspended. Please contact the VMS team.'],
    BLACKLISTED: ['error', 'Your agency has been blacklisted. Please contact the VMS team.'],
  }
  const [type, text] = messages[vendor.status] || ['info', '']
  return <Alert type={type}>{text} <Link to="/agency">Open agency page</Link></Alert>
}
