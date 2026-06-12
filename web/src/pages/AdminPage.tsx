import { useEffect, useState } from 'react'
import { toast } from 'sonner'
import { api, ApiError } from '@/api/client'
import type { AdminAccountResponse, DashboardResponse } from '@/api/types'
import { Card, CardContent, CardDescription, CardHeader, CardTitle } from '@/components/ui/card'
import { Skeleton } from '@/components/ui/skeleton'
import { Table, TableBody, TableCell, TableHead, TableHeader, TableRow } from '@/components/ui/table'
import { formatCurrency } from '@/lib/format'

export function AdminPage() {
  const [dashboard, setDashboard] = useState<DashboardResponse | null>(null)
  const [accounts, setAccounts] = useState<AdminAccountResponse[]>([])
  const [loading, setLoading] = useState(true)

  useEffect(() => {
    void Promise.all([api.getAdminDashboard(), api.listAdminAccounts()])
      .then(([dash, page]) => {
        setDashboard(dash)
        setAccounts(page.content)
      })
      .catch((err: unknown) => {
        const message = err instanceof ApiError ? err.detail : 'Admin access denied'
        toast.error(message)
      })
      .finally(() => setLoading(false))
  }, [])

  if (loading) return <Skeleton className="h-64" />

  return (
    <div className="space-y-6">
      <Card>
        <CardHeader>
          <CardTitle>Admin dashboard</CardTitle>
          <CardDescription>{dashboard?.message}</CardDescription>
        </CardHeader>
        <CardContent className="text-sm text-[var(--color-muted-foreground)]">
          Signed in as {dashboard?.requestedBy}
        </CardContent>
      </Card>

      <Card>
        <CardHeader>
          <CardTitle>All accounts</CardTitle>
          <CardDescription>Read-only oversight across the bank</CardDescription>
        </CardHeader>
        <CardContent>
          <Table>
            <TableHeader>
              <TableRow>
                <TableHead>Owner</TableHead>
                <TableHead>Account</TableHead>
                <TableHead>Type</TableHead>
                <TableHead>Status</TableHead>
                <TableHead>Balance</TableHead>
              </TableRow>
            </TableHeader>
            <TableBody>
              {accounts.map((account) => (
                <TableRow key={account.accountNumber}>
                  <TableCell>{account.ownerUsername}</TableCell>
                  <TableCell>{account.accountNumber}</TableCell>
                  <TableCell>{account.type}</TableCell>
                  <TableCell>{account.status}</TableCell>
                  <TableCell>{formatCurrency(account.balance, account.currency)}</TableCell>
                </TableRow>
              ))}
            </TableBody>
          </Table>
        </CardContent>
      </Card>
    </div>
  )
}
