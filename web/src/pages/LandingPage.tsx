import { useEffect, useState } from 'react'
import { Link } from 'react-router'
import { useSelector } from 'react-redux'
import { api } from '@/api/client'
import type { InfoResponse } from '@/api/types'
import { getRegistrationUrl, login } from '@/auth/keycloak'
import { Alert } from '@/components/ui/alert'
import { Button } from '@/components/ui/button'
import { Card, CardContent, CardDescription, CardHeader, CardTitle } from '@/components/ui/card'
import type { RootState } from '@/store/store'

export function LandingPage() {
  const authenticated = useSelector((state: RootState) => state.auth.authenticated)
  const [info, setInfo] = useState<InfoResponse | null>(null)

  useEffect(() => {
    void api.getPublicInfo().then(setInfo).catch(() => setInfo(null))
  }, [])

  return (
    <div className="space-y-6">
      <Card>
        <CardHeader>
          <CardTitle className="text-3xl">Modern banking, secured by Keycloak</CardTitle>
          <CardDescription>
            Open accounts, move money, and manage your finances with enterprise-grade OAuth2 + PKCE
            authentication.
          </CardDescription>
        </CardHeader>
        <CardContent className="flex flex-wrap gap-3">
          {authenticated ? (
            <Button asChild>
              <Link to="/dashboard">Go to Dashboard</Link>
            </Button>
          ) : (
            <>
              <Button onClick={() => void login()}>Sign in</Button>
              <Button variant="outline" onClick={() => (window.location.href = getRegistrationUrl())}>
                Create account
              </Button>
            </>
          )}
        </CardContent>
      </Card>

      {info && (
        <Alert>
          <strong>{info.application}</strong> — {info.message}
        </Alert>
      )}

      <div className="grid gap-4 md:grid-cols-3">
        {[
          ['Accounts', 'Checking and savings with real-time balances'],
          ['Transfers', 'Send money by username or account number'],
          ['Security', 'Tokens never touch localStorage or Redux'],
        ].map(([title, body]) => (
          <Card key={title}>
            <CardHeader>
              <CardTitle className="text-base">{title}</CardTitle>
              <CardDescription>{body}</CardDescription>
            </CardHeader>
          </Card>
        ))}
      </div>
    </div>
  )
}
