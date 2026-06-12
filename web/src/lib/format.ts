export function formatCurrency(amount: number | string, currency = 'USD'): string {
  const value = typeof amount === 'string' ? Number(amount) : amount
  return new Intl.NumberFormat('en-US', { style: 'currency', currency }).format(value)
}

export function formatAccountNumber(accountNumber: string): string {
  if (accountNumber.length <= 4) return accountNumber
  return `••••${accountNumber.slice(-4)}`
}

export function formatDateTime(iso: string): string {
  return new Intl.DateTimeFormat('en-US', {
    dateStyle: 'medium',
    timeStyle: 'short',
  }).format(new Date(iso))
}
