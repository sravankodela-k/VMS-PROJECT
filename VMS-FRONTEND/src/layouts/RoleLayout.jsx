import { useAuth } from '../hooks/useAuth'
import AdminLayout from './AdminLayout'
import ClientLayout from './ClientLayout'
import VendorLayout from './VendorLayout'

/** Chooses the portal layout for the signed-in role. Custom roles use the admin layout. */
export default function RoleLayout() {
  const { user } = useAuth()
  if (user.role === 'CLIENT') return <ClientLayout />
  if (user.role === 'VENDOR') return <VendorLayout />
  return <AdminLayout />
}
