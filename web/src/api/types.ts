export type AccountType = 'CHECKING' | 'SAVINGS'
export type AccountStatus = 'ACTIVE' | 'CLOSED'
export type TransactionType = 'DEPOSIT' | 'WITHDRAWAL' | 'TRANSFER_IN' | 'TRANSFER_OUT'

export interface AccountResponse {
  accountNumber: string
  type: AccountType
  status: AccountStatus
  balance: number
  currency: string
  createdAt: string
}

export interface AdminAccountResponse extends AccountResponse {
  ownerUsername: string
}

export interface OpenAccountRequest {
  type: AccountType
}

export interface AmountRequest {
  amount: number
}

export interface TransferRequest {
  fromAccountNumber: string
  recipient: string
  amount: number
  memo?: string
}

export interface TransferResponse {
  referenceId: string
  fromAccountNumber: string
  toAccountNumber: string
  amount: number
  currency: string
  transferredAt: string
}

export interface TransactionResponse {
  id: string
  type: TransactionType
  amount: number
  balanceAfter: number
  counterparty: string | null
  referenceId: string | null
  memo: string | null
  createdAt: string
}

export interface PageResponse<T> {
  content: T[]
  totalElements: number
  totalPages: number
  number: number
  size: number
}

export interface UserProfileResponse {
  username: string
  email: string
  roles: string[]
  claims: Record<string, unknown>
}

export interface InfoResponse {
  application: string
  message: string
  timestamp: string
}

export interface DashboardResponse {
  message: string
  requestedBy: string
  generatedAt: string
}

export interface ProblemDetail {
  type?: string
  title?: string
  status?: number
  detail?: string
}
