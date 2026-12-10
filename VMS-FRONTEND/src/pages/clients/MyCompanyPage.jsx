import ClientWorkspace from '../../components/client/ClientWorkspace'
import PageHeader from '../../components/common/PageHeader'

export default function MyCompanyPage() {
  return (
    <>
      <PageHeader title="My company" subtitle="Your company profile, KYC documents, contacts, billing details and users." />
      <ClientWorkspace clientRef="me" staff={false} />
    </>
  )
}
