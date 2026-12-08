import axios from 'axios'

export const api = axios.create({
  baseURL: import.meta.env.VITE_API_BASE_URL || 'http://localhost:8080',
})

export function getSession() {
  try {
    return JSON.parse(localStorage.getItem('scopeledger.session')) || null
  } catch {
    return null
  }
}

export function saveSession(session) {
  localStorage.setItem('scopeledger.session', JSON.stringify(session))
}

export function clearSession() {
  localStorage.removeItem('scopeledger.session')
}

api.interceptors.request.use(config => {
  const session = getSession()
  if (session?.token) config.headers.Authorization = `Bearer ${session.token}`
  return config
})

api.interceptors.response.use(response => response, error => {
  if (error.response?.status === 401) {
    clearSession()
    if (window.location.pathname !== '/login') window.location.replace('/login')
  }
  return Promise.reject(error)
})

export async function download(path, filename, params) {
  const { data } = await api.get(path, { params, responseType: 'blob' })
  const url = URL.createObjectURL(data)
  const link = document.createElement('a')
  link.href = url
  link.download = filename
  document.body.append(link)
  link.click()
  link.remove()
  window.setTimeout(() => URL.revokeObjectURL(url), 1000)
}

export function errorText(error) {
  return error.response?.data?.message || (error.response?.data instanceof Blob
    ? `Download failed (HTTP ${error.response.status}).`
    : error.message || 'The request could not be completed.')
}