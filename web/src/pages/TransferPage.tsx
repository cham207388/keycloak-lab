import { useEffect, useState } from 'react'
import { useForm } from 'react-hook-form'
import { zodResolver } from '@hookform/resolvers/zod'
import { z } from 'zod'
import { toast } from 'sonner'
import { api, ApiError } from '@/api/client'
import type { AccountResponse, TransferResponse } from '@/api/types'
import { MoneyConfirmDialog } from '@/components/MoneyConfirmDialog'
import { Button } from '@/components/ui/button'
import { Card, CardContent, CardDescription, CardHeader, CardTitle } from '@/components/ui/card'
import { Input } from '@/components/ui/input'
import { Label } from '@/components/ui/label'
import { Select, SelectContent, SelectItem, SelectTrigger, SelectValue } from '@/components/ui/select'
import { formatAccountNumber, formatCurrency } from '@/lib/format'

const schema = z.object({
  fromAccountNumber: z.string().min(10),
  recipient: z.string().min(1, 'Recipient is required'),
  amount: z.number({ error: 'Amount is required' }).positive().multipleOf(0.01),
  memo: z.string().optional(),
})

type TransferForm = z.infer<typeof schema>

export function TransferPage() {
  const [accounts, setAccounts] = useState<AccountResponse[]>([])
  const [confirmOpen, setConfirmOpen] = useState(false)
  const [submitting, setSubmitting] = useState(false)
  const [result, setResult] = useState<TransferResponse | null>(null)

  const form = useForm<TransferForm>({
    resolver: zodResolver(schema),
    defaultValues: { memo: '' },
  })

  useEffect(() => {
    void api
      .listAccounts()
      .then((list) => {
        const active = list.filter((a) => a.status === 'ACTIVE')
        setAccounts(active)
        if (active[0]) form.setValue('fromAccountNumber', active[0].accountNumber)
      })
      .catch(() => toast.error('Failed to load accounts'))
  }, [form])

  async function onSubmit() {
    setSubmitting(true)
    try {
      const values = form.getValues()
      const response = await api.transfer(values)
      setResult(response)
      toast.success('Transfer completed')
      setConfirmOpen(false)
    } catch (err) {
      const message = err instanceof ApiError ? err.detail : 'Transfer failed'
      toast.error(message)
    } finally {
      setSubmitting(false)
    }
  }

  const values = form.watch()

  return (
    <div className="space-y-6">
      <Card className="max-w-xl">
        <CardHeader>
          <CardTitle>Send money</CardTitle>
          <CardDescription>Transfer to a username or 10-digit account number (Zelle-style).</CardDescription>
        </CardHeader>
        <CardContent>
          <form
            className="space-y-4"
            onSubmit={(e) => {
              e.preventDefault()
              void form.handleSubmit(() => setConfirmOpen(true))()
            }}
          >
            <div className="space-y-2">
              <Label>From account</Label>
              <Select
                value={values.fromAccountNumber}
                onValueChange={(v) => form.setValue('fromAccountNumber', v)}
              >
                <SelectTrigger>
                  <SelectValue placeholder="Select account" />
                </SelectTrigger>
                <SelectContent>
                  {accounts.map((a) => (
                    <SelectItem key={a.accountNumber} value={a.accountNumber}>
                      {formatAccountNumber(a.accountNumber)} — {formatCurrency(a.balance)}
                    </SelectItem>
                  ))}
                </SelectContent>
              </Select>
            </div>

            <div className="space-y-2">
              <Label htmlFor="recipient">Recipient</Label>
              <Input id="recipient" placeholder="username or account number" {...form.register('recipient')} />
            </div>

            <div className="space-y-2">
              <Label htmlFor="amount">Amount</Label>
              <Input id="amount" type="number" step="0.01" {...form.register('amount')} />
            </div>

            <div className="space-y-2">
              <Label htmlFor="memo">Memo (optional)</Label>
              <Input id="memo" {...form.register('memo')} />
            </div>

            <Button type="submit">Review transfer</Button>
          </form>
        </CardContent>
      </Card>

      {result && (
        <Card>
          <CardHeader>
            <CardTitle>Transfer sent</CardTitle>
          </CardHeader>
          <CardContent className="text-sm">
            <p>Reference: {result.referenceId}</p>
            <p>
              {formatAccountNumber(result.fromAccountNumber)} → {formatAccountNumber(result.toAccountNumber)}
            </p>
            <p>{formatCurrency(result.amount, result.currency)}</p>
          </CardContent>
        </Card>
      )}

      <MoneyConfirmDialog
        open={confirmOpen}
        onOpenChange={setConfirmOpen}
        title="Confirm transfer"
        description={`Send ${formatCurrency(values.amount)} to ${values.recipient}?`}
        onConfirm={onSubmit}
        loading={submitting}
      />
    </div>
  )
}
