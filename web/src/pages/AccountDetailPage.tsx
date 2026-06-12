import { useEffect, useState } from 'react'
import { useParams } from 'react-router'
import { useForm } from 'react-hook-form'
import { zodResolver } from '@hookform/resolvers/zod'
import { z } from 'zod'
import { toast } from 'sonner'
import { api, ApiError } from '@/api/client'
import type { AccountResponse, TransactionResponse } from '@/api/types'
import { MoneyConfirmDialog } from '@/components/MoneyConfirmDialog'
import { Badge } from '@/components/ui/badge'
import { Button } from '@/components/ui/button'
import { Card, CardContent, CardDescription, CardHeader, CardTitle } from '@/components/ui/card'
import { Input } from '@/components/ui/input'
import { Label } from '@/components/ui/label'
import { Skeleton } from '@/components/ui/skeleton'
import { Table, TableBody, TableCell, TableHead, TableHeader, TableRow } from '@/components/ui/table'
import { formatAccountNumber, formatCurrency, formatDateTime } from '@/lib/format'

const amountSchema = z.object({
  amount: z.number({ error: 'Amount is required' }).positive('Amount must be positive').multipleOf(0.01),
})

type AmountForm = z.infer<typeof amountSchema>

type PendingAction = 'deposit' | 'withdraw' | 'close' | null

export function AccountDetailPage() {
  const { accountNumber = '' } = useParams()
  const [account, setAccount] = useState<AccountResponse | null>(null)
  const [transactions, setTransactions] = useState<TransactionResponse[]>([])
  const [loading, setLoading] = useState(true)
  const [pending, setPending] = useState<PendingAction>(null)
  const [submitting, setSubmitting] = useState(false)

  const form = useForm<AmountForm>({
    resolver: zodResolver(amountSchema),
    defaultValues: { amount: 0 },
  })

  async function load() {
    setLoading(true)
    try {
      const [acct, txPage] = await Promise.all([
        api.getAccount(accountNumber),
        api.listTransactions(accountNumber),
      ])
      setAccount(acct)
      setTransactions(txPage.content)
    } catch (err) {
      const message = err instanceof ApiError ? err.detail : 'Account not found'
      toast.error(message)
      setAccount(null)
    } finally {
      setLoading(false)
    }
  }

  useEffect(() => {
    void load()
  }, [accountNumber])

  async function executeAction() {
    if (!account || !pending) return
    setSubmitting(true)
    try {
      if (pending === 'close') {
        await api.closeAccount(account.accountNumber)
        toast.success('Account closed')
      } else {
        const amount = form.getValues('amount')
        const updated =
          pending === 'deposit'
            ? await api.deposit(account.accountNumber, { amount })
            : await api.withdraw(account.accountNumber, { amount })
        setAccount(updated)
        toast.success(pending === 'deposit' ? 'Deposit successful' : 'Withdrawal successful')
      }
      setPending(null)
      await load()
    } catch (err) {
      const message = err instanceof ApiError ? err.detail : 'Operation failed'
      toast.error(message)
    } finally {
      setSubmitting(false)
    }
  }

  if (loading) return <Skeleton className="h-64" />
  if (!account) {
    return (
      <Card>
        <CardHeader>
          <CardTitle>Account not found</CardTitle>
        </CardHeader>
      </Card>
    )
  }

  const amount = form.watch('amount')
  const confirmDescription =
    pending === 'close'
      ? `Close account ${formatAccountNumber(account.accountNumber)}? This cannot be undone.`
      : pending === 'deposit'
        ? `Deposit ${formatCurrency(amount)} to account ${formatAccountNumber(account.accountNumber)}?`
        : `Withdraw ${formatCurrency(amount)} from account ${formatAccountNumber(account.accountNumber)}?`

  return (
    <div className="space-y-6">
      <Card>
        <CardHeader className="flex-row items-start justify-between">
          <div>
            <CardTitle>{formatAccountNumber(account.accountNumber)}</CardTitle>
            <CardDescription>{account.type} account</CardDescription>
          </div>
          <Badge>{account.status}</Badge>
        </CardHeader>
        <CardContent className="space-y-4">
          <p className="text-3xl font-semibold">{formatCurrency(account.balance, account.currency)}</p>

          {account.status === 'ACTIVE' && (
            <div className="grid gap-4 md:grid-cols-2">
              <div className="space-y-2">
                <Label htmlFor="amount">Amount</Label>
                <Input id="amount" type="number" step="0.01" min="0.01" {...form.register('amount')} />
                {form.formState.errors.amount && (
                  <p className="text-xs text-[var(--color-destructive)]">
                    {form.formState.errors.amount.message}
                  </p>
                )}
              </div>
              <div className="flex flex-wrap items-end gap-2">
                <Button
                  type="button"
                  onClick={async () => {
                    const valid = await form.trigger('amount')
                    if (valid) setPending('deposit')
                  }}
                >
                  Deposit
                </Button>
                <Button
                  type="button"
                  variant="outline"
                  onClick={async () => {
                    const valid = await form.trigger('amount')
                    if (valid) setPending('withdraw')
                  }}
                >
                  Withdraw
                </Button>
                {Number(account.balance) === 0 && (
                  <Button type="button" variant="destructive" onClick={() => setPending('close')}>
                    Close account
                  </Button>
                )}
              </div>
            </div>
          )}
        </CardContent>
      </Card>

      <Card>
        <CardHeader>
          <CardTitle>Transaction history</CardTitle>
        </CardHeader>
        <CardContent>
          <Table>
            <TableHeader>
              <TableRow>
                <TableHead>Date</TableHead>
                <TableHead>Type</TableHead>
                <TableHead>Amount</TableHead>
                <TableHead>Balance</TableHead>
              </TableRow>
            </TableHeader>
            <TableBody>
              {transactions.map((tx) => (
                <TableRow key={tx.id}>
                  <TableCell>{formatDateTime(tx.createdAt)}</TableCell>
                  <TableCell>{tx.type}</TableCell>
                  <TableCell>{formatCurrency(tx.amount)}</TableCell>
                  <TableCell>{formatCurrency(tx.balanceAfter)}</TableCell>
                </TableRow>
              ))}
            </TableBody>
          </Table>
        </CardContent>
      </Card>

      <MoneyConfirmDialog
        open={pending !== null}
        onOpenChange={(open) => !open && setPending(null)}
        title="Confirm transaction"
        description={confirmDescription}
        onConfirm={executeAction}
        loading={submitting}
      />
    </div>
  )
}
