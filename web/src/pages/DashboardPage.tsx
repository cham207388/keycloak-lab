import { useEffect, useState } from 'react'
import { Link } from 'react-router'
import { toast } from 'sonner'
import { api, ApiError } from '@/api/client'
import type { AccountResponse } from '@/api/types'
import { Badge } from '@/components/ui/badge'
import { Button } from '@/components/ui/button'
import { Card, CardContent, CardDescription, CardHeader, CardTitle } from '@/components/ui/card'
import { Skeleton } from '@/components/ui/skeleton'
import { formatAccountNumber, formatCurrency } from '@/lib/format'

export function DashboardPage() {
  const [accounts, setAccounts] = useState<AccountResponse[]>([])
  const [loading, setLoading] = useState(true)

  useEffect(() => {
    void api
      .listAccounts()
      .then(setAccounts)
      .catch((err: unknown) => {
        const message = err instanceof ApiError ? err.detail : 'Failed to load accounts'
        toast.error(message)
      })
      .finally(() => setLoading(false))
  }, [])

  const total = accounts.reduce((sum, a) => sum + Number(a.balance), 0)

  if (loading) {
    return (
      <div className="grid gap-4 md:grid-cols-2">
        <Skeleton className="h-32" />
        <Skeleton className="h-32" />
      </div>
    )
  }

  if (accounts.length === 0) {
    return (
      <Card>
        <CardHeader>
          <CardTitle>No accounts yet</CardTitle>
          <CardDescription>Open your first account to start banking.</CardDescription>
        </CardHeader>
        <CardContent>
          <Button asChild>
            <Link to="/accounts/new">Open account</Link>
          </Button>
        </CardContent>
      </Card>
    )
  }

  return (
    <div className="space-y-6">
      <Card>
        <CardHeader>
          <CardTitle>Total balance</CardTitle>
          <CardDescription>Across {accounts.length} account(s)</CardDescription>
        </CardHeader>
        <CardContent className="text-3xl font-semibold">{formatCurrency(total)}</CardContent>
      </Card>

      <div className="grid gap-4 md:grid-cols-2">
        {accounts.map((account) => (
          <Card key={account.accountNumber}>
            <CardHeader className="flex-row items-start justify-between">
              <div>
                <CardTitle>{formatAccountNumber(account.accountNumber)}</CardTitle>
                <CardDescription>{account.type}</CardDescription>
              </div>
              <Badge>{account.status}</Badge>
            </CardHeader>
            <CardContent className="space-y-3">
              <p className="text-2xl font-semibold">{formatCurrency(account.balance, account.currency)}</p>
              <Button asChild variant="outline" size="sm">
                <Link to={`/accounts/${account.accountNumber}`}>View details</Link>
              </Button>
            </CardContent>
          </Card>
        ))}
      </div>
    </div>
  )
}
