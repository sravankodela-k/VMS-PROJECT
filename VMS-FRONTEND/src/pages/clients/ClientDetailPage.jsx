import { Link, useParams } from 'react-router-dom'
import ClientWorkspace from '../../components/client/ClientWorkspace'
import PageHeader from '../../components/common/PageHeader'

export default function ClientDetailPage() {
  const { id } = useParams()
  return (
    <>
      <PageHeader title="Client" subtitle="Review the registration, verify documents and manage the account." actions={<Link className="btn btn-ghost" to="/clients">← All clients</Link>} />
      <ClientWorkspace key={id} clientRef={id} staff />
    </>
  )
}
