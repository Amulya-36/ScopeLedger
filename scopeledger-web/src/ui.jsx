import { useCallback, useEffect, useRef, useState } from 'react'
import { CircleAlert, X } from 'lucide-react'
import { api, errorText } from './api'

const currency = new Intl.NumberFormat('en-IN', { style: 'currency', currency: 'INR' })
export const inr = value => currency.format(value)
export const dateLabel = value => value
  ? new Intl.DateTimeFormat('en-IN', { dateStyle: 'medium', timeZone: 'UTC' }).format(new Date(value))
  : '—'
export function currentMonth() {
  const parts = new Intl.DateTimeFormat('en-IN', {
    timeZone: 'Asia/Kolkata', year: 'numeric', month: '2-digit',
  }).formatToParts(new Date())
  const year = parts.find(part => part.type === 'year').value
  const month = parts.find(part => part.type === 'month').value
  return `${year}-${month}`
}

export function useData(...paths) {
  const [state, setState] = useState({ data: [], error: '', loading: true })
  const key = paths.join('|')
  const requestId = useRef(0)
  const reload = useCallback(async () => {
    const id = ++requestId.current
    setState(previous => ({ ...previous, error: '', loading: true }))
    try {
      const results = await Promise.all(key.split('|').map(path => api.get(path)))
      if (id === requestId.current) setState({ data: results.map(result => result.data), error: '', loading: false })
    } catch (error) {
      if (id === requestId.current) setState({ data: [], error: errorText(error), loading: false })
    }
  }, [key])
  useEffect(() => {
    reload()
    return () => { requestId.current++ }
  }, [reload])
  return { ...state, reload }
}

export function useAction() {
  const [busy, setBusy] = useState(false)
  const [error, setError] = useState('')
  const running = useRef(false)
  async function run(action) {
    if (running.current) return
    running.current = true
    setBusy(true)
    setError('')
    try {
      return await action()
    } catch (err) {
      setError(errorText(err))
    } finally {
      running.current = false
      setBusy(false)
    }
  }
  return { run, busy, error }
}

export function Head({ title, description, children }) {
  return <header className="page-head"><div><h1>{title}</h1>{description && <p>{description}</p>}</div>{children}</header>
}
export function ErrorNotice({ error }) {
  return error && <div className="notice" role="alert"><CircleAlert size={17} />{error}</div>
}
export function DataState({ query }) {
  return <><ErrorNotice error={query.error} />{query.loading && <p role="status" className="muted">Loading…</p>}
    {query.error && <button className="button secondary" onClick={query.reload}>Try again</button>}</>
}
export function Empty({ children }) { return <p className="empty">{children}</p> }
export function Status({ value }) { return <span className={`status ${value.toLowerCase()}`}>{value.replaceAll('_', ' ')}</span> }
export function Field({ label, children, className = '' }) { return <label className={`field ${className}`}><span>{label}</span>{children}</label> }
export function Modal({ title, onClose, children }) {
  const ref = useRef(null)
  useEffect(() => { ref.current.showModal() }, [])
  return <dialog ref={ref} onCancel={onClose} aria-labelledby="modal-title">
    <div className="panel-head"><h2 id="modal-title">{title}</h2><button type="button" aria-label="Close" className="icon-button" onClick={onClose}><X size={20} /></button></div>
    {children}
  </dialog>
}