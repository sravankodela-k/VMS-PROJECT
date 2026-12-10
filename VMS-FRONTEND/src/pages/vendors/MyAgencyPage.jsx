import PageHeader from '../../components/common/PageHeader'
import VendorWorkspace from '../../components/vendor/VendorWorkspace'

export default function MyAgencyPage() {
  return (
    <>
      <PageHeader title="My agency" subtitle="Your agency profile, documents, bank details, agreements and users." />
      <VendorWorkspace vendorRef="me" staff={false} />
    </>
  )
}
