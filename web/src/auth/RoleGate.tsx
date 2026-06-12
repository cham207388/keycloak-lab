import { useSelector } from 'react-redux'
import type { RootState } from '@/store/store'

interface RoleGateProps {
  role: string
  children: React.ReactNode
}

export function RoleGate({ role, children }: RoleGateProps) {
  const roles = useSelector((state: RootState) => state.auth.roles)
  if (!roles.includes(role)) return null
  return <>{children}</>
}
