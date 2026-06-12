import { useEffect } from 'react'
import { Navigate, Outlet, useLocation } from 'react-router'
import { useSelector } from 'react-redux'
import keycloak, { login } from '@/auth/keycloak'
import type { RootState } from '@/store/store'

interface RequireAuthProps {
  requiredRole?: string
}

export function RequireAuth({ requiredRole }: RequireAuthProps) {
  const { authenticated, roles } = useSelector((state: RootState) => state.auth)
  const location = useLocation()

  useEffect(() => {
    if (!keycloak.authenticated) {
      void login()
    }
  }, [])

  if (!authenticated) {
    return (
      <div className="flex min-h-[40vh] items-center justify-center text-sm text-[var(--color-muted-foreground)]">
        Redirecting to sign in…
      </div>
    )
  }

  if (requiredRole && !roles.includes(requiredRole)) {
    return <Navigate to="/forbidden" replace state={{ from: location.pathname }} />
  }

  return <Outlet />
}
