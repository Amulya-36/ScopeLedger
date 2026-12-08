import { useState } from 'react'
import { Link, Navigate, NavLink, Outlet, Route, Routes, useNavigate } from 'react-router-dom'
import { ArrowRight, BriefcaseBusiness, ChartNoAxesColumn, CircleCheck, FilePlus2, Layers3, LogOut, ReceiptText, Users } from 'lucide-react'
import { api, clearSession, getSession, saveSession } from './api'
import { ErrorNotice, Field, useAction } from './ui'
import { AdminDashboard, InvoicesPage, ProjectIndex, ProjectMilestonesView, ClientPortalDashboard } from './Operations'
import { ClientsPage, AiProposalBuilder, ProposalsPage } from './Sales'

const adminLinks = [
  ['/admin/dashboard', 'Overview', ChartNoAxesColumn],
  ['/admin/clients', 'Clients', Users],
  ['/admin/proposals', 'Proposals', FilePlus2],
  ['/admin/projects', 'Projects', BriefcaseBusiness],
  ['/admin/invoices', 'Invoices', ReceiptText],
]
const handoffSteps = [
  ['Proposal', 'AI draft', FilePlus2],
  ['Client sign-off', 'Client portal', CircleCheck],
  ['Milestone', 'Completion trigger', BriefcaseBusiness],
  ['GST invoice', 'SL-YYYY-XXXX PDF', ReceiptText],
]
const home = session => session?.role === 'AGENCY_ADMIN' ? '/admin/dashboard' : session?.role === 'CLIENT' ? '/portal/dashboard' : '/login'

function Brand() {
  return <div className="brand"><span className="mark"><Layers3 size={22} /></span>ScopeLedger</div>
}

function LoginPage({ session, onLogin }) {
  const action = useAction()
  const [signup, setSignup] = useState(false)
  const [email, setEmail] = useState('')
  const [password, setPassword] = useState('')
  if (session) return <Navigate to={home(session)} replace />
  function submit(event) {
    event.preventDefault()
    const values = Object.fromEntries(new FormData(event.currentTarget))
    action.run(async () => {
      const { data } = await api.post(signup ? '/api/auth/register' : '/api/auth/login', values)
      onLogin(data)
    })
  }
  return <div>
    <header className="login-header">
      <div className="topbar-inner max-w-6xl">
        <Brand />
        <span className="login-gst">India GST · SAC 998314</span>
      </div>
    </header>
    <main className="login-content max-w-6xl gap-8 py-10 lg:grid-cols-12 lg:gap-10 lg:py-12">
      <section className="login-ledger lg:col-span-7" aria-labelledby="handoff-title">
        <div>
          <h1 id="handoff-title">From proposal to invoice</h1>
          <p className="login-subtitle">Draft, approve, deliver, and bill in one flow.</p>
        </div>
        <ol className="handoff-ledger" aria-label="Client workflow">
          {handoffSteps.map(([label, note, Icon], index) => <li className="whitespace-nowrap" key={label}>
            <span className="handoff-number">{String(index + 1).padStart(2, '0')}</span>
            <span>{label}</span>
            <span className="handoff-note">{note}</span>
            <Icon size={17} aria-hidden="true" />
          </li>)}
        </ol>
        <ul className="gst-rules" aria-label="GST rules">
          <li className="whitespace-nowrap">State 36 → CGST + SGST</li>
          <li className="whitespace-nowrap">Other states → IGST</li>
        </ul>
        <section className="login-example" aria-labelledby="invoice-example-title">
          <div className="example-heading">
            <h2 id="invoice-example-title">Example · State 36</h2>
            <span>SL-2026-0001</span>
          </div>
          <dl className="example-amounts">
            <dt>Subtotal</dt><dd>INR 1,00,000.00</dd>
            <dt>GST</dt><dd>CGST 9% + SGST 9%</dd>
            <dt>Total</dt><dd>INR 1,18,000.00</dd>
          </dl>
        </section>
      </section>
      <form className="login-card lg:col-span-5" onSubmit={submit}>
        <h2>{signup ? 'Create an agency account' : 'Sign in to ScopeLedger'}</h2>
        <p>{signup ? 'Set up your administrator account.' : 'Access your agency workspace or client portal.'}</p>
        <ErrorNotice error={action.error} />
        {signup && <Field label="Full name"><input name="fullName" autoComplete="name" required maxLength={255} /></Field>}
        <Field label="Email address"><input name="email" type="email" autoComplete="username" required placeholder="you@company.com" value={email} onChange={event => setEmail(event.target.value)} /></Field>
        <Field label="Password"><input name="password" type="password" autoComplete={signup ? 'new-password' : 'current-password'} required minLength={signup ? 8 : undefined} maxLength={72} value={password} onChange={event => setPassword(event.target.value)} /></Field>
        <button className="button primary login-submit" disabled={action.busy}>{signup ? 'Create account' : 'Sign in'}<ArrowRight size={17} /></button>
        {import.meta.env.VITE_SHOW_DEMO_CREDENTIALS === 'true' && !signup && (
          <div className="actions" role="group" aria-label="Fill demo credentials">
            {[
              ['Agency Admin', 'admin@scopeledger.test'],
              ['Client (Telangana)', 'telangana@scopeledger.test'],
            ].map(([label, demoEmail]) => (
              <button key={demoEmail} type="button" className="button secondary" onClick={() => {
                setEmail(demoEmail)
                setPassword('ScopeDemo2026!')
              }}>{label}</button>
            ))}
          </div>
        )}
        <button type="button" className="text-button" onClick={() => setSignup(!signup)}>{signup ? 'Back to sign in' : 'Create agency account'}</button>
      </form>
    </main>
  </div>
}

function Workspace({ session, role, onLogout }) {
  if (session?.role !== role) return <Navigate to={home(session)} replace />
  const agency = role === 'AGENCY_ADMIN'
  const links = agency ? adminLinks : [['/portal/dashboard', 'Overview', ChartNoAxesColumn]]
  return <div className="workspace">
    <header className="workspace-header">
      <div className="topbar-inner workspace-topbar max-w-6xl">
        <div className="workspace-identity">
          <Link to={home(session)}><Brand /></Link>
          <span className={`role-pill ${agency ? 'agency' : 'client'}`}>{agency ? 'Agency' : 'Client'}</span>
        </div>
        <nav className="workspace-nav" aria-label="Workspace">{links.map(([url, title, Icon]) =>
          <NavLink key={url} to={url}><Icon size={17} aria-hidden="true" />{title}</NavLink>)}</nav>
        <div className="workspace-account">
          <div className="avatar" aria-hidden="true">{session.fullName.slice(0, 1).toUpperCase()}</div>
          <span className="account-name">{session.fullName}</span>
          <button aria-label="Sign out" title="Sign out" className="icon-button" onClick={onLogout}><LogOut size={18} /></button>
        </div>
      </div>
    </header>
    <main className="workspace-content max-w-6xl"><Outlet /></main>
  </div>
}

export default function App() {
  const [session, setSession] = useState(getSession)
  const navigate = useNavigate()
  const onLogin = data => { saveSession(data); setSession(data); navigate(home(data), { replace: true }) }
  const onLogout = () => { clearSession(); setSession(null); navigate('/login', { replace: true }) }
  return <Routes>
    <Route path="/login" element={<LoginPage session={session} onLogin={onLogin} />} />
    <Route path="/admin" element={<Workspace session={session} role="AGENCY_ADMIN" onLogout={onLogout} />}>
      <Route index element={<Navigate to="dashboard" replace />} />
      <Route path="dashboard" element={<AdminDashboard />} />
      <Route path="clients" element={<ClientsPage />} />
      <Route path="proposals" element={<ProposalsPage />} />
      <Route path="proposals/new" element={<AiProposalBuilder />} />
      <Route path="projects" element={<ProjectIndex />} />
      <Route path="projects/:id" element={<ProjectMilestonesView />} />
      <Route path="invoices" element={<InvoicesPage />} />
    </Route>
    <Route path="/portal" element={<Workspace session={session} role="CLIENT" onLogout={onLogout} />}>
      <Route index element={<Navigate to="dashboard" replace />} />
      <Route path="dashboard" element={<ClientPortalDashboard />} />
    </Route>
    <Route path="*" element={<Navigate to={home(session)} replace />} />
  </Routes>
}
