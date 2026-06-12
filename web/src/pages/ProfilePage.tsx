import { useEffect, useState } from 'react'
import { toast } from 'sonner'
import { api, ApiError } from '@/api/client'
import type { UserProfileResponse } from '@/api/types'
import { Card, CardContent, CardHeader, CardTitle } from '@/components/ui/card'
import { Skeleton } from '@/components/ui/skeleton'

export function ProfilePage() {
  const [profile, setProfile] = useState<UserProfileResponse | null>(null)

  useEffect(() => {
    void api
      .getProfile()
      .then(setProfile)
      .catch((err: unknown) => {
        const message = err instanceof ApiError ? err.detail : 'Failed to load profile'
        toast.error(message)
      })
  }, [])

  if (!profile) return <Skeleton className="h-48" />

  return (
    <Card>
      <CardHeader>
        <CardTitle>Your profile</CardTitle>
      </CardHeader>
      <CardContent className="space-y-2 text-sm">
        <p>
          <strong>Username:</strong> {profile.username}
        </p>
        <p>
          <strong>Email:</strong> {profile.email}
        </p>
        <p>
          <strong>Roles:</strong> {profile.roles.join(', ')}
        </p>
        <pre className="mt-4 overflow-auto rounded-lg bg-[var(--color-muted)] p-4 text-xs">
          {JSON.stringify(profile.claims, null, 2)}
        </pre>
      </CardContent>
    </Card>
  )
}
