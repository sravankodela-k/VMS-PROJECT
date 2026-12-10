import { Link, useParams } from 'react-router-dom'
import PageHeader from '../../components/common/PageHeader'
import VendorWorkspace from '../../components/vendor/VendorWorkspace'

export default function VendorDetailPage() {
  const { id } = useParams()
  return (
    <>
      <PageHeader title="Vendor" subtitle="Review the registration, verify documents, assign the tier and manage the account." actions={<Link className="btn btn-ghost" to="/vendors">← All vendors</Link>} />
      <VendorWorkspace key={id} vendorRef={id} staff />
    </>
  )
}
