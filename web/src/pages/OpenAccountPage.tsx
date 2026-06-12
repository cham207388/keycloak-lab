import { useState } from 'react'
import { useNavigate } from 'react-router'
import { toast } from 'sonner'
import { api, ApiError } from '@/api/client'
import type { AccountType } from '@/api/types'
import { Button } from '@/components/ui/button'
import { Card, CardContent, CardDescription, CardHeader, CardTitle } from '@/components/ui/card'
import { Label } from '@/components/ui/label'
import { Select, SelectContent, SelectItem, SelectTrigger, SelectValue } from '@/components/ui/select'

export function OpenAccountPage() {
  const navigate = useNavigate()
  const [type, setType] = useState<AccountType>('CHECKING')
  const [loading, setLoading] = useState(false)

  async function handleSubmit(e: React.FormEvent) {
    e.preventDefault()
    setLoading(true)
    try {
      const account = await api.openAccount({ type })
      toast.success('Account opened')
      navigate(`/accounts/${account.accountNumber}`)
    } catch (err) {
      const message = err instanceof ApiError ? err.detail : 'Failed to open account'
      toast.error(message)
    } finally {
      setLoading(false)
    }
  }

  return (
    <Card className="max-w-lg">
      <CardHeader>
        <CardTitle>Open a new account</CardTitle>
        <CardDescription>Choose checking or savings. Your account number is generated automatically.</CardDescription>
      </CardHeader>
      <CardContent>
        <form onSubmit={(e) => void handleSubmit(e)} className="space-y-4">
          <div className="space-y-2">
            <Label>Account type</Label>
            <Select value={type} onValueChange={(v) => setType(v as AccountType)}>
              <SelectTrigger>
                <SelectValue />
              </SelectTrigger>
              <SelectContent>
                <SelectItem value="CHECKING">Checking</SelectItem>
                <SelectItem value="SAVINGS">Savings</SelectItem>
              </SelectContent>
            </Select>
          </div>
          <Button type="submit" disabled={loading}>
            {loading ? 'Opening…' : 'Open account'}
          </Button>
        </form>
      </CardContent>
    </Card>
  )
}
