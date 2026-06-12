import keycloak from '@/auth/keycloak'
import type {
  AccountResponse,
  AdminAccountResponse,
  AmountRequest,
  DashboardResponse,
  InfoResponse,
  OpenAccountRequest,
  PageResponse,
  ProblemDetail,
  TransactionResponse,
  TransferRequest,
  TransferResponse,
  UserProfileResponse,
} from '@/api/types'

const API_BASE = import.meta.env.VITE_API_URL ?? ''

export class ApiError extends Error {
  readonly status: number
  readonly title: string
  readonly detail: string

  constructor(status: number, title: string, detail: string) {
    super(detail || title)
    this.name = 'ApiError'
    this.status = status
    this.title = title
    this.detail = detail
  }
}

async function apiFetch<T>(path: string, options: RequestInit = {}): Promise<T> {
  if (keycloak.authenticated) {
    await keycloak.updateToken(30)
  }

  const headers: HeadersInit = {
    'Content-Type': 'application/json',
    ...(options.headers ?? {}),
  }

  if (keycloak.token) {
    ;(headers as Record<string, string>)['Authorization'] = `Bearer ${keycloak.token}`
  }

  const res = await fetch(`${API_BASE}${path}`, { ...options, headers })

  if (!res.ok) {
    let problem: ProblemDetail = {}
    try {
      problem = (await res.json()) as ProblemDetail
    } catch {
      /* empty */
    }
    throw new ApiError(
      res.status,
      problem.title ?? 'Request failed',
      problem.detail ?? res.statusText,
    )
  }

  if (res.status === 204) {
    return undefined as T
  }

  return (await res.json()) as T
}

export const api = {
  getPublicInfo: () => apiFetch<InfoResponse>('/api/public/info'),
  getProfile: () => apiFetch<UserProfileResponse>('/api/user/me'),
  listAccounts: () => apiFetch<AccountResponse[]>('/api/accounts'),
  getAccount: (accountNumber: string) =>
    apiFetch<AccountResponse>(`/api/accounts/${accountNumber}`),
  openAccount: (body: OpenAccountRequest) =>
    apiFetch<AccountResponse>('/api/accounts', { method: 'POST', body: JSON.stringify(body) }),
  deposit: (accountNumber: string, body: AmountRequest) =>
    apiFetch<AccountResponse>(`/api/accounts/${accountNumber}/deposit`, {
      method: 'POST',
      body: JSON.stringify(body),
    }),
  withdraw: (accountNumber: string, body: AmountRequest) =>
    apiFetch<AccountResponse>(`/api/accounts/${accountNumber}/withdraw`, {
      method: 'POST',
      body: JSON.stringify(body),
    }),
  closeAccount: (accountNumber: string) =>
    apiFetch<AccountResponse>(`/api/accounts/${accountNumber}`, { method: 'DELETE' }),
  listTransactions: (accountNumber: string, page = 0, size = 10) =>
    apiFetch<PageResponse<TransactionResponse>>(
      `/api/accounts/${accountNumber}/transactions?page=${page}&size=${size}`,
    ),
  transfer: (body: TransferRequest) =>
    apiFetch<TransferResponse>('/api/transfers', { method: 'POST', body: JSON.stringify(body) }),
  getAdminDashboard: () => apiFetch<DashboardResponse>('/api/admin/dashboard'),
  listAdminAccounts: (page = 0, size = 20) =>
    apiFetch<PageResponse<AdminAccountResponse>>(`/api/admin/accounts?page=${page}&size=${size}`),
}
