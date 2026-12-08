import { lazy, Suspense, useState } from 'react'
import { Link, useParams } from 'react-router-dom'
import { ArrowRight, BriefcaseBusiness, CircleCheck, Download, IndianRupee, Landmark, ReceiptText, Wallet } from 'lucide-react'
import { api, download } from './api'
import { currentMonth, DataState, dateLabel, Empty, ErrorNotice, Field, Head, inr, Status, useAction, useData } from './ui'

const RevenueChart = lazy(() => import('./RevenueChart'))
const downloadPdf = invoice => download(`/api/invoices/${invoice.id}/pdf`, `${invoice.invoiceNumber}.pdf`)

export function AdminDashboard() {
  const query = useData('/api/analytics/dashboard', '/api/projects')
  const action = useAction()
  const [month, setMonth] = useState(currentMonth)
  const [dashboard, projects] = query.data
  const cards = dashboard && [
    ['Revenue', inr(dashboard.totalRevenue), IndianRupee],
    ['Pending receivables', inr(dashboard.pendingReceivables), Wallet],
    ['Active projects', dashboard.activeProjects, BriefcaseBusiness],
    ['GST collected', inr(dashboard.totalGstCollected), Landmark],
  ]
  return <>
    <Head title="Overview" description="Track delivery, collections and GST across your agency."><Link className="button primary" to="/admin/proposals/new">New proposal <ArrowRight size={16} /></Link></Head>
    <DataState query={query} /><ErrorNotice error={action.error} />
    {dashboard && <>
      <div className="kpi-grid">{cards.map(([label, value, Icon]) => <section className="panel kpi" key={label}>
        <span className="kpi-icon"><Icon size={19} /></span><p>{label}</p><strong>{value}</strong></section>)}</div>
      <div className="overview-grid">
        <section className="panel chart-panel"><div className="panel-head"><div><h2>Revenue & receivables</h2><p className="muted">Last six months · INR</p></div></div>
          <div className="chart"><Suspense fallback={<p role="status" className="muted">Loading chart…</p>}><RevenueChart series={dashboard.monthlySeries} /></Suspense></div>
        </section>
        <section className="panel gst-export"><div className="kpi-icon"><ReceiptText size={20} /></div><h2>GST reporting</h2>
          <p className="muted">Download invoice-level GST figures for the selected month.</p>
          <Field label="Invoice month"><input type="month" value={month} onChange={event => setMonth(event.target.value)} /></Field>
          <button className="button secondary" disabled={!month || action.busy} onClick={() => action.run(() =>
            download('/api/analytics/gstr1-csv', `gstr1-${month}.csv`, { month }))}><Download size={17} /> Export Monthly GSTR-1 CSV</button>
        </section>
      </div>
      <ProjectTable projects={projects.slice(0, 5)} heading="Projects" />
    </>}
  </>
}

function ProjectTable({ projects, heading }) {
  return <section className="panel"><div className="panel-head"><h2>{heading}</h2>
    <Link className="text-button" to="/admin/projects">All projects <ArrowRight size={15} /></Link></div>
    {projects.length ? <div className="table-scroll"><table><thead><tr><th>Project</th><th>Deadline</th><th>Milestones</th><th>Status</th></tr></thead>
      <tbody>{projects.map(project => <tr key={project.id}><td><Link className="table-link" to={`/admin/projects/${project.id}`}>{project.projectName}</Link><small>{project.clientName}</small></td>
        <td>{dateLabel(project.deadline)}</td><td>{project.milestones.filter(item => item.status === 'COMPLETED').length} / {project.milestones.length}</td>
        <td><Status value={project.status} /></td></tr>)}</tbody></table></div> : <Empty>Approved proposals will appear here as projects.</Empty>}
  </section>
}

export function ProjectIndex() {
  const query = useData('/api/projects')
  const [projects] = query.data
  return <><Head title="Projects" description="Monitor project delivery and milestone billing." /><DataState query={query} />
    {projects && <ProjectTable projects={projects} heading="Project register" />}</>
}

function Progress({ project }) {
  const done = project.milestones.filter(item => item.status === 'COMPLETED').length
  return <div className="progress-wrap">
    <progress value={done} max={project.milestones.length || 1} aria-label="Completed milestones" />
    <span>{done} of {project.milestones.length} milestones complete</span>
  </div>
}

function ProjectPanel({ project, renderAction }) {
  return <section className="panel project-panel">
    <div className="panel-head"><div><h2>{project.projectName}</h2><p className="muted">Due {dateLabel(project.deadline)}</p></div><Status value={project.status} /></div>
    <Progress project={project} />
    <div className="milestone-list">{project.milestones.map(item => <article className="milestone-row" key={item.id}>
      <div className={`milestone-icon ${item.status === 'COMPLETED' ? 'done' : ''}`}><CircleCheck size={19} /></div>
      <div className="milestone-detail"><h3>{item.title}</h3><p>{item.description}</p><span className="muted">Due {dateLabel(item.dueDate)} · {inr(item.amount)}</span>
        {item.deliverableUrl && /^https?:\/\//i.test(item.deliverableUrl) && <a className="table-link" href={item.deliverableUrl}>View deliverable</a>}</div>
      <Status value={item.status} />{renderAction?.(item)}
    </article>)}</div>
  </section>
}

export function ProjectMilestonesView() {
  const { id } = useParams()
  const query = useData(`/api/projects/${id}`, '/api/invoices')
  const action = useAction()
  const [project, invoices] = query.data
  return <>
    <Head title={project?.projectName || 'Project milestones'} description={project?.clientName}><Link className="button secondary" to="/admin/projects">All projects</Link></Head>
    <DataState query={query} /><ErrorNotice error={action.error} />
    {project && <ProjectPanel project={project} renderAction={item => {
      const invoice = invoices.find(invoice => invoice.milestoneId === item.id)
      if (invoice) return <button className="button secondary" disabled={action.busy} onClick={() => action.run(() => downloadPdf(invoice))}><Download size={16} />{invoice.invoiceNumber}</button>
      if (item.status === 'COMPLETED') return null
      return <button className="button primary" disabled={action.busy} onClick={() => action.run(async () => {
        await api.patch(`/api/milestones/${item.id}/complete`); await query.reload()
      })}>Mark Completed & Generate GST Invoice</button>
    }} />}
  </>
}

function InvoiceTable({ invoices, admin, reload }) {
  const action = useAction()
  return <section className="panel"><div className="panel-head"><h2>GST invoices</h2></div>
    <ErrorNotice error={action.error} />
    {invoices.length ? <div className="table-scroll"><table><thead><tr><th>Invoice</th><th>Due date</th><th>Total</th><th>Status</th><th>Actions</th></tr></thead>
      <tbody>{invoices.map(invoice => <tr key={invoice.id}><td><strong>{invoice.invoiceNumber}</strong><small>{invoice.clientName}</small></td>
        <td>{dateLabel(invoice.dueDate)}</td><td>{inr(invoice.grandTotal)}</td><td><Status value={invoice.status} /></td>
        <td><div className="actions"><button className="button secondary" disabled={action.busy} onClick={() => action.run(() => downloadPdf(invoice))}><Download size={16} /> Download GST PDF</button>
          {admin && invoice.status !== 'PAID' && <button className="button secondary" disabled={action.busy} onClick={() => action.run(async () => {
            await api.patch(`/api/invoices/${invoice.id}/mark-paid`); await reload()
          })}>Mark paid</button>}</div></td></tr>)}</tbody></table></div> : <Empty>No GST invoices yet.</Empty>}
  </section>
}

export function InvoicesPage() {
  const query = useData('/api/invoices')
  return <><Head title="Invoices" description="Download GST invoices and record payments." /><DataState query={query} />
    {query.data[0] && <InvoiceTable invoices={query.data[0]} admin reload={query.reload} />}</>
}

export function ClientPortalDashboard() {
  const query = useData('/api/proposals', '/api/projects', '/api/invoices')
  const action = useAction()
  const [proposals, projects, invoices] = query.data
  function decide(proposal, decision) {
    action.run(async () => { await api.post(`/api/proposals/${proposal.id}/${decision}`); await query.reload() })
  }
  return <>
    <Head title="Client portal" description="Review proposals, follow project milestones and download GST invoices." />
    <DataState query={query} /><ErrorNotice error={action.error} />
    {proposals && <div className="portal-grid">
      <section className="panel"><div className="panel-head"><h2>Proposals</h2></div>
        {proposals.length ? proposals.map(proposal => <article className="proposal-row" key={proposal.id}>
          <div className="section-title"><h3>{proposal.title}</h3><Status value={proposal.status} /></div>
          <p className="muted">{inr(proposal.estimatedAmount)} before GST · Valid until {dateLabel(proposal.validUntil)}</p>
          <details><summary>Review scope and milestones</summary><p className="scope-text">{proposal.aiGeneratedScope}</p>
            <ul className="proposal-plan">{proposal.milestones.map(item => <li key={item.id}>
              <strong>{item.title}</strong><span>{inr(item.amount)}</span><p>{item.description}</p></li>)}</ul></details>
          {proposal.status === 'SENT_TO_CLIENT' && <div className="actions">
            <button className="button primary" disabled={action.busy} onClick={() => decide(proposal, 'approve')}>Approve Proposal</button>
            <button className="button secondary" disabled={action.busy} onClick={() => decide(proposal, 'reject')}>Reject</button>
          </div>}
        </article>) : <Empty>No proposals have been sent to you.</Empty>}
      </section>
      <section className="stack" aria-label="Projects">{projects.length ? projects.map(project =>
        <ProjectPanel key={project.id} project={project} />) : <div className="panel"><div className="panel-head"><h2>Projects</h2></div><Empty>Project milestones appear after you approve a proposal.</Empty></div>}</section>
      <InvoiceTable invoices={invoices} />
    </div>}
  </>
}