import { NavLink, Outlet } from 'react-router'
import { useSelector } from 'react-redux'
import { Building2, LayoutDashboard, LogOut, Send, User, UserPlus, Wallet } from 'lucide-react'
import { RoleGate } from '@/auth/RoleGate'
import { getRegistrationUrl, login, logout } from '@/auth/keycloak'
import { Button } from '@/components/ui/button'
import type { RootState } from '@/store/store'
import { cn } from '@/lib/utils'

const navLinkClass = ({ isActive }: { isActive: boolean }) =>
  cn(
    'flex items-center gap-2 rounded-lg px-3 py-2 text-sm transition-colors',
    isActive ? 'bg-[var(--color-accent)] font-medium' : 'hover:bg-[var(--color-muted)]',
  )

export function Layout() {
  const { authenticated, username } = useSelector((state: RootState) => state.auth)

  return (
    <div className="min-h-screen bg-[linear-gradient(180deg,#f8fafc_0%,#eef2ff_100%)]">
      <header className="border-b bg-white/80 backdrop-blur">
        <div className="mx-auto flex max-w-6xl items-center justify-between px-4 py-4">
          <div className="flex items-center gap-2 font-semibold">
            <Building2 className="h-5 w-5 text-[var(--color-primary)]" />
            Keycloak Bank
          </div>
          <div className="flex items-center gap-2">
            {authenticated ? (
              <>
                <span className="hidden text-sm text-[var(--color-muted-foreground)] sm:inline">
                  {username}
                </span>
                <Button variant="outline" size="sm" onClick={() => void logout()}>
                  <LogOut className="h-4 w-4" />
                  Logout
                </Button>
              </>
            ) : (
              <>
                <Button variant="outline" size="sm" onClick={() => void login()}>
                  Login
                </Button>
                <Button size="sm" onClick={() => (window.location.href = getRegistrationUrl())}>
                  <UserPlus className="h-4 w-4" />
                  Register
                </Button>
              </>
            )}
          </div>
        </div>
      </header>

      <div className="mx-auto grid max-w-6xl gap-6 px-4 py-6 md:grid-cols-[220px_1fr]">
        <aside className="rounded-[var(--radius-lg)] border bg-white p-3 shadow-sm">
          <nav className="flex flex-col gap-1">
            <NavLink to="/" className={navLinkClass} end>
              Home
            </NavLink>
            {authenticated && (
              <>
                <NavLink to="/dashboard" className={navLinkClass}>
                  <LayoutDashboard className="h-4 w-4" />
                  Dashboard
                </NavLink>
                <NavLink to="/transfer" className={navLinkClass}>
                  <Send className="h-4 w-4" />
                  Transfer
                </NavLink>
                <NavLink to="/accounts/new" className={navLinkClass}>
                  <Wallet className="h-4 w-4" />
                  Open Account
                </NavLink>
                <NavLink to="/profile" className={navLinkClass}>
                  <User className="h-4 w-4" />
                  Profile
                </NavLink>
                <RoleGate role="app-admin">
                  <NavLink to="/admin" className={navLinkClass}>
                    Admin
                  </NavLink>
                </RoleGate>
              </>
            )}
          </nav>
        </aside>

        <main className="min-w-0">
          <Outlet />
        </main>
      </div>
    </div>
  )
}
