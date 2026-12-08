import { useState } from 'react'
import { Link, useNavigate } from 'react-router-dom'
import { ArrowRight, Plus, Sparkles, Trash2, Users } from 'lucide-react'
import { api } from './api'
import { DataState, dateLabel, Empty, ErrorNotice, Field, Head, inr, Modal, Status, useAction, useData } from './ui'

const gstinPattern = '[0-9]{2}[A-Z]{5}[0-9]{4}[A-Z][1-9A-Z]Z[0-9A-Z]'
const validGstin = new RegExp(`^${gstinPattern}$`)

function ClientForm({ onClose, onCreated }) {
  const action = useAction()
  const [gstin, setGstin] = useState('')
  const state = validGstin.test(gstin) ? gstin.slice(0, 2) : null
  function submit(event) {
    event.preventDefault()
    const fields = Object.fromEntries(new FormData(event.currentTarget))
    for (const key of ['gstin', 'phone', 'billingAddress', 'stateCode']) if (!fields[key]) delete fields[key]
    action.run(async () => { await api.post('/api/clients', fields); onCreated() })
  }
  return <Modal title="Add client" onClose={onClose}><form className="form" onSubmit={submit}>
    <ErrorNotice error={action.error} />
    <div className="form-grid">
      <Field label="Company name"><input name="companyName" required maxLength={255} /></Field>
      <Field label="Contact person"><input name="contactPerson" required maxLength={255} /></Field>
      <Field label="Portal email"><input name="email" type="email" required maxLength={255} /></Field>
      <Field label="Portal password"><input name="password" type="password" autoComplete="new-password" minLength={8} maxLength={72} required /></Field>
      <Field label="Phone"><input name="phone" type="tel" pattern={'[+0-9\\(\\) .\\-]{7,25}'} /></Field>
      <Field label="GSTIN"><input name="gstin" value={gstin} onChange={event => setGstin(event.target.value.toUpperCase())} maxLength={15} pattern={gstinPattern} /></Field>
      <Field label="Billing state code"><input name="stateCode" inputMode="numeric" pattern="[0-9]{2}" maxLength={2} placeholder="36" value={state || undefined} readOnly={Boolean(state)} key={state || 'editable'} /></Field>
      <div className="route-preview" aria-live="polite">{state && (state === '36' ? 'Telangana (36) — CGST + SGST' : `Inter-State (${state}) — IGST`)}</div>
      <Field label="Billing address" className="wide"><textarea name="billingAddress" rows={2} maxLength={12000} /></Field>
    </div>
    <div className="actions end"><button type="button" className="button secondary" onClick={onClose}>Cancel</button><button className="button primary" disabled={action.busy}>Create client</button></div>
  </form></Modal>
}

export function ClientsPage() {
  const query = useData('/api/clients')
  const [open, setOpen] = useState(false)
  const [clients] = query.data
  return <>
    <Head title="Clients" description="Manage leads, billing details and client portal access."><button className="button primary" onClick={() => setOpen(true)}><Plus size={17} /> Add client</button></Head>
    <DataState query={query} />
    {clients && <section className="panel">
      <div className="panel-head"><h2><Users size={18} /> Client directory</h2><span className="muted">{clients.length} clients</span></div>
      {clients.length ? <div className="table-scroll"><table><thead><tr><th>Company</th><th>Contact</th><th>GSTIN</th><th>State</th><th>Status</th></tr></thead>
        <tbody>{clients.map(client => <tr key={client.id}><td><strong>{client.companyName}</strong></td>
          <td>{client.contactPerson}<small>{client.email}</small></td><td>{client.gstin || '—'}</td>
          <td>{client.stateCode}</td><td><Status value={client.leadStatus} /></td></tr>)}</tbody></table></div> : <Empty>Add a client to start a proposal.</Empty>}
    </section>}
    {open && <ClientForm onClose={() => setOpen(false)} onCreated={() => { setOpen(false); query.reload() }} />}
  </>
}

export function ProposalsPage() {
  const query = useData('/api/proposals')
  const action = useAction()
  const [proposals] = query.data
  return <>
    <Head title="Proposals" description="Prepare scopes and track client decisions."><Link className="button primary" to="new"><Plus size={17} /> New proposal</Link></Head>
    <DataState query={query} /><ErrorNotice error={action.error} />
    {proposals && <section className="panel">
      <div className="panel-head"><h2>Proposal register</h2></div>
      {proposals.length ? <div className="table-scroll"><table><thead><tr><th>Proposal</th><th>Estimate</th><th>Valid until</th><th>Status</th><th>Action</th></tr></thead>
        <tbody>{proposals.map(proposal => <tr key={proposal.id}><td><strong>{proposal.title}</strong><small>{proposal.clientName}</small>
          <details><summary>View scope</summary><p className="scope-text">{proposal.aiGeneratedScope}</p></details></td>
          <td>{inr(proposal.estimatedAmount)}</td><td>{dateLabel(proposal.validUntil)}</td><td><Status value={proposal.status} /></td>
          <td>{proposal.status === 'DRAFT' && <button className="button secondary" disabled={action.busy}
            onClick={() => action.run(async () => { await api.post(`/api/proposals/${proposal.id}/send`); await query.reload() })}>Send to client</button>}</td></tr>)}</tbody></table></div>
        : <Empty>No proposals yet.</Empty>}
    </section>}
  </>
}

let nextMilestoneKey = 0
const milestone = values => ({ title: '', description: '', percentageSplit: '', ...values, key: ++nextMilestoneKey })

export function AiProposalBuilder() {
  const navigate = useNavigate()
  const query = useData('/api/clients')
  const action = useAction()
  const [notes, setNotes] = useState('')
  const [scope, setScope] = useState('')
  const [days, setDays] = useState(30)
  const [rows, setRows] = useState(() => [milestone({ percentageSplit: 100 })])
  const [savedDraft, setSavedDraft] = useState(null)
  const [clients] = query.data
  const total = rows.reduce((sum, row) => sum + Math.round(Number(row.percentageSplit) * 100), 0) / 100
  function update(key, field, value) {
    setRows(current => current.map(row => row.key === key ? { ...row, [field]: value } : row))
  }
  function generate() {
    action.run(async () => {
      const { data } = await api.post('/api/proposals/generate-ai', { rawRequirementNotes: notes })
      setScope([data.executiveSummary, ...data.deliverablesList.map(item => `• ${item}`)].join('\n'))
      setDays(data.estimatedDays)
      setRows(data.suggestedMilestones.map(milestone))
    })
  }
  function save(event) {
    event.preventDefault()
    const send = event.nativeEvent.submitter?.value === 'send'
    const fields = Object.fromEntries(new FormData(event.currentTarget))
    action.run(async () => {
      const { data } = await api.post('/api/proposals', {
        ...fields, rawRequirementNotes: notes, aiGeneratedScope: scope, estimatedDays: days,
        milestones: rows.map(({ key, ...item }) => item),
      })
      if (send) {
        setSavedDraft(data)
        await api.post(`/api/proposals/${data.id}/send`)
      }
      navigate('/admin/proposals')
    })
  }
  return <>
    <Head title="New proposal" description="Turn requirement notes into a scoped engagement with a milestone plan." />
    <DataState query={query} /><ErrorNotice error={action.error} />
    {savedDraft ? <section className="panel form"><p>Draft saved. Retry sending it from the proposal register.</p><Link className="button secondary" to="/admin/proposals">Open proposal register</Link></section> :
      <form className="builder" onSubmit={save}>
        <section className="panel form">
          <h2>Engagement details</h2>
          <div className="form-grid">
            <Field label="Client"><select name="clientId" required defaultValue=""><option value="" disabled>Select a client</option>
              {clients?.map(client => <option key={client.id} value={client.id}>{client.companyName}</option>)}</select></Field>
            <Field label="Proposal title"><input name="title" required maxLength={255} /></Field>
            <Field label="Estimate before GST (INR)"><input name="estimatedAmount" type="number" min="0.01" max="999999999999999.99" step="0.01" required /></Field>
            <Field label="Valid until"><input name="validUntil" type="date" required /></Field>
          </div>
        </section>
        <section className="panel form">
          <div className="section-title"><h2>Scope of work</h2><button type="button" className="button secondary" onClick={generate} disabled={!notes.trim() || action.busy}><Sparkles size={17} /> Generate with AI</button></div>
          <Field label="Requirement notes"><textarea value={notes} onChange={event => setNotes(event.target.value)} rows={4} required maxLength={10000} placeholder="Describe goals, deliverables and constraints…" /></Field>
          <Field label="Proposal scope"><textarea value={scope} onChange={event => setScope(event.target.value)} rows={6} required maxLength={20000} /></Field>
          <Field label="Estimated delivery days"><input type="number" min="1" max="3650" value={days} onChange={event => setDays(event.target.value)} required /></Field>
        </section>
        <section className="panel form">
          <div className="section-title"><h2>Milestone plan</h2><span className="muted" aria-live="polite">{total}% allocated</span></div>
          {rows.map(row => <div className="milestone-form" key={row.key}>
            <Field label="Milestone title"><input value={row.title} onChange={event => update(row.key, 'title', event.target.value)} required maxLength={255} /></Field>
            <Field label="Description"><input value={row.description} onChange={event => update(row.key, 'description', event.target.value)} required maxLength={2000} /></Field>
            <Field label="Split (%)"><input type="number" min="0.01" max="100" step="0.01" required value={row.percentageSplit} onChange={event => update(row.key, 'percentageSplit', event.target.value)} /></Field>
            <button className="icon-button" type="button" aria-label={`Remove ${row.title || 'milestone'}`} disabled={rows.length === 1} onClick={() => setRows(rows.filter(item => item.key !== row.key))}><Trash2 size={17} /></button>
          </div>)}
          <button type="button" className="button secondary self-start" disabled={rows.length === 30} onClick={() => setRows([...rows, milestone()])}><Plus size={17} /> Add milestone</button>
        </section>
        <div className="actions end"><button name="intent" value="draft" className="button secondary" disabled={action.busy || total !== 100}>Save draft</button>
          <button name="intent" value="send" className="button primary" disabled={action.busy || total !== 100}>Save and send <ArrowRight size={16} /></button></div>
      </form>}
  </>
}