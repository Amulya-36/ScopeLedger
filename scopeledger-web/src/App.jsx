import { useState } from 'react'
import { Link, Navigate, NavLink, Outlet, Route, Routes, useNavigate } from 'react-router-dom'
import { ArrowRight, BriefcaseBusiness, ChartNoAxesColumn, FilePlus2, Layers3, LogOut, ReceiptText, Users } from 'lucide-react'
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
const home = session => session?.role === 'AGENCY_ADMIN' ? '/admin/dashboard' : session?.role === 'CLIENT' ? '/portal/dashboard' : '/login'

function Brand() {
  return <div className="brand"><span className="mark"><Layers3 size={22} /></span>ScopeLedger</div>
}

function LoginPage({ session, onLogin }) {
  const action = useAction()
  const [signup, setSignup] = useState(false)
  if (session) return <Navigate to={home(session)} replace />
  function submit(event) {
    event.preventDefault()
    const values = Object.fromEntries(new FormData(event.currentTarget))
    action.run(async () => {
      const { data } = await api.post(signup ? '/api/auth/register' : '/api/auth/login', values)
      onLogin(data)
    })
  }
  return <main className="login">
    <section className="login-cover">
      <Brand />
      <div><p className="eyebrow">Client operations for IT agencies</p>
        <h1>From first proposal to final payment.</h1>
        <p>Manage scope, milestone delivery and GST invoices from one workspace.</p></div>
      <div className="cover-lines" aria-hidden="true"><span /><span /><span /></div>
    </section>
    <section className="login-form">
      <form className="login-card" onSubmit={submit}>
        <h2>{signup ? 'Create an agency account' : 'Sign in to ScopeLedger'}</h2>
        <p>{signup ? 'Set up your administrator account.' : 'Access your agency workspace or client portal.'}</p>
        <ErrorNotice error={action.error} />
        {signup && <Field label="Full name"><input name="fullName" autoComplete="name" required maxLength={255} /></Field>}
        <Field label="Email address"><input name="email" type="email" autoComplete="username" required placeholder="you@company.com" /></Field>
        <Field label="Password"><input name="password" type="password" autoComplete={signup ? 'new-password' : 'current-password'} required minLength={signup ? 8 : undefined} maxLength={72} /></Field>
        <button className="button primary login-submit" disabled={action.busy}>{signup ? 'Create account' : 'Sign in'}<ArrowRight size={17} /></button>
        <button type="button" className="text-button" onClick={() => setSignup(!signup)}>{signup ? 'Back to sign in' : 'Create agency account'}</button>
      </form>
    </section>
  </main>
}

function Workspace({ session, role, onLogout }) {
  if (session?.role !== role) return <Navigate to={home(session)} replace />
  const links = role === 'AGENCY_ADMIN' ? adminLinks : [['/portal/dashboard', 'Overview', ChartNoAxesColumn]]
  return <div className="workspace">
    <aside className="sidebar">
      <Link to={home(session)}><Brand /></Link>
      <span className="eyebrow sidebar-label">{role === 'AGENCY_ADMIN' ? 'Agency workspace' : 'Client portal'}</span>
      <nav aria-label="Workspace">{links.map(([url, title, Icon]) =>
        <NavLink key={url} to={url}><Icon size={18} />{title}</NavLink>)}</nav>
      <div className="sidebar-footer"><div className="avatar">{session.fullName.slice(0, 1).toUpperCase()}</div>
        <span>{session.fullName}</span><button aria-label="Sign out" title="Sign out" className="icon-button" onClick={onLogout}><LogOut size={18} /></button></div>
    </aside>
    <main className="workspace-content"><Outlet /></main>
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