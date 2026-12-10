import { useMemo, useState } from 'react'
import Alert from '../common/Alert'
import Badge from '../common/Badge'
import ConfirmDialog from '../common/ConfirmDialog'
import DataTable from '../tables/DataTable'
import ReasonDialog from './ReasonDialog'
import { SelectField } from '../forms/FormField'
import { useLoader } from '../../hooks/useLoader'
import { useToast } from '../../hooks/useToast'
import { saveBlob } from '../../services/clientService'
import { DOCUMENT_TYPES, REVIEW_STATUS } from '../../utils/constants'
import { formatBytes, formatDateTime } from '../../utils/format'

const MAX_MB = 5
const EXTENSIONS = ['pdf', 'jpg', 'jpeg', 'png']

/** KYC documents: required checklist, upload, download, delete and (VMS staff) verify / reject. */
export default function ClientDocumentsPanel({ scope, client, canEdit, canReview, staff, onChanged }) {
  const toast = useToast()
  const { data, loading, error, reload } = useLoader(() => scope.documents.list(), [scope])
  const docs = useMemo(() => data || [], [data])
  const [type, setType] = useState('OTHER')
  const [file, setFile] = useState(null)
  const [fileError, setFileError] = useState('')
  const [uploading, setUploading] = useState(false)
  const [fileKey, setFileKey] = useState(0)
  const [rejecting, setRejecting] = useState(null)
  const [deleting, setDeleting] = useState(null)
  const [busy, setBusy] = useState(false)

  const providedTypes = useMemo(() => new Set(docs.filter((d) => d.reviewStatus !== 'REJECTED').map((d) => d.documentType)), [docs])

  const refresh = () => { reload(); onChanged() }

  const chooseFile = (event) => {
    const picked = event.target.files[0] || null
    setFileError('')
    if (picked) {
      const ext = picked.name.split('.').pop().toLowerCase()
      if (!EXTENSIONS.includes(ext)) setFileError('Only PDF, JPG and PNG files are allowed')
      else if (picked.size > MAX_MB * 1024 * 1024) setFileError(`The file is larger than ${MAX_MB} MB`)
    }
    setFile(picked)
  }

  const upload = async (event) => {
    event.preventDefault()
    if (!file) { setFileError('Choose a file to upload'); return }
    if (fileError) return
    setUploading(true)
    try {
      await scope.documents.upload(file, type)
      toast.success('Document uploaded')
      setFile(null)
      setFileKey((k) => k + 1)
      refresh()
    } catch (e) {
      setFileError(e.message)
    } finally {
      setUploading(false)
    }
  }

  const download = async (doc) => {
    try {
      const result = await scope.documents.download(doc.id)
      saveBlob(result.data, result.filename || doc.fileName)
    } catch (e) {
      toast.error(e.message)
    }
  }

  const verify = async (doc) => {
    try {
      await scope.documents.review(doc.id, 'VERIFIED', null)
      toast.success('Document verified')
      refresh()
    } catch (e) {
      toast.error(e.message)
    }
  }

  const reject = async (remark) => {
    await scope.documents.review(rejecting.id, 'REJECTED', remark)
    toast.success('Document rejected')
    setRejecting(null)
    refresh()
  }

  const remove = async () => {
    setBusy(true)
    try {
      await scope.documents.remove(deleting.id)
      toast.success('Document deleted')
      setDeleting(null)
      refresh()
    } catch (e) {
      toast.error(e.message)
      setDeleting(null)
    } finally {
      setBusy(false)
    }
  }

  const ownerCanDelete = (doc) => ['PENDING', 'REJECTED'].includes(client.status) && doc.reviewStatus !== 'VERIFIED'

  const columns = [
    { key: 'documentType', header: 'Document', render: (d) => <strong>{DOCUMENT_TYPES[d.documentType] || d.documentType}</strong> },
    { key: 'fileName', header: 'File', render: (d) => <>{d.fileName}<br /><span className="muted">{formatBytes(d.sizeBytes)}</span></> },
    {
      key: 'reviewStatus',
      header: 'Review',
      render: (d) => {
        const [label, tone] = REVIEW_STATUS[d.reviewStatus] || [d.reviewStatus, 'neutral']
        return <><Badge tone={tone}>{label}</Badge>{d.reviewRemark && <><br /><span className="muted">{d.reviewRemark}</span></>}</>
      },
    },
    { key: 'uploadedAt', header: 'Uploaded', render: (d) => formatDateTime(d.uploadedAt) },
    {
      key: 'actions',
      header: 'Actions',
      render: (d) => (
        <div className="row-actions">
          <button type="button" className="btn btn-ghost btn-sm" onClick={() => download(d)}>Download</button>
          {canReview && d.reviewStatus !== 'VERIFIED' && <button type="button" className="btn btn-ghost btn-sm" onClick={() => verify(d)}>Verify</button>}
          {canReview && d.reviewStatus !== 'REJECTED' && <button type="button" className="btn btn-ghost btn-sm text-danger" onClick={() => setRejecting(d)}>Reject</button>}
          {canEdit && (staff || ownerCanDelete(d)) && <button type="button" className="btn btn-ghost btn-sm text-danger" onClick={() => setDeleting(d)}>Delete</button>}
        </div>
      ),
    },
  ]

  return (
    <>
      <Alert>{error}</Alert>
      <h3>Required documents</h3>
      <ul className="checklist">
        {client.requiredDocuments.map((t) => (
          <li key={t} className={providedTypes.has(t) ? 'ok' : 'missing'}>
            {providedTypes.has(t) ? '✓' : '✗'} {DOCUMENT_TYPES[t] || t}
            {!providedTypes.has(t) && <span className="muted"> — not uploaded yet</span>}
          </li>
        ))}
      </ul>

      <h3>Uploaded documents</h3>
      <DataTable columns={columns} rows={docs} loading={loading} emptyTitle="No documents uploaded yet" />

      {canEdit && (
        <form className="upload-form" onSubmit={upload} noValidate>
          <h3>Upload a document</h3>
          <div className="form-grid">
            <SelectField label="Document type" value={type} onChange={(e) => setType(e.target.value)}>
              {Object.entries(DOCUMENT_TYPES).map(([value, label]) => <option key={value} value={value}>{label}</option>)}
            </SelectField>
            <div className="field">
              <label htmlFor="doc-file">File (PDF, JPG or PNG, up to {MAX_MB} MB)</label>
              <input id="doc-file" key={fileKey} type="file" accept=".pdf,.jpg,.jpeg,.png" onChange={chooseFile} />
              {fileError && <small className="error-text" role="alert">{fileError}</small>}
            </div>
          </div>
          <button className="btn btn-primary" disabled={uploading}>{uploading ? 'Uploading…' : 'Upload document'}</button>
        </form>
      )}

      {rejecting && (
        <ReasonDialog
          title="Reject document"
          intro={`Tell the client what is wrong with the ${DOCUMENT_TYPES[rejecting.documentType] || 'document'} so they can upload a correct one.`}
          label="Remark"
          minLength={3}
          confirmLabel="Reject document"
          onSubmit={reject}
          onClose={() => setRejecting(null)}
        />
      )}
      {deleting && (
        <ConfirmDialog title="Delete document?" message={`${deleting.fileName} will be permanently deleted.`} confirmLabel="Delete" danger busy={busy} onConfirm={remove} onCancel={() => setDeleting(null)} />
      )}
    </>
  )
}
