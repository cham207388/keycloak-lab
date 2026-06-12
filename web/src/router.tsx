import { createBrowserRouter } from 'react-router'
import { RequireAuth } from '@/auth/RequireAuth'
import { Layout } from '@/components/Layout'
import { AccountDetailPage } from '@/pages/AccountDetailPage'
import { AdminPage } from '@/pages/AdminPage'
import { DashboardPage } from '@/pages/DashboardPage'
import { ForbiddenPage } from '@/pages/ForbiddenPage'
import { LandingPage } from '@/pages/LandingPage'
import { OpenAccountPage } from '@/pages/OpenAccountPage'
import { ProfilePage } from '@/pages/ProfilePage'
import { TransferPage } from '@/pages/TransferPage'

export const router = createBrowserRouter([
  {
    path: '/',
    element: <Layout />,
    children: [
      { index: true, element: <LandingPage /> },
      { path: 'forbidden', element: <ForbiddenPage /> },
      {
        element: <RequireAuth />,
        children: [
          { path: 'dashboard', element: <DashboardPage /> },
          { path: 'accounts/new', element: <OpenAccountPage /> },
          { path: 'accounts/:accountNumber', element: <AccountDetailPage /> },
          { path: 'transfer', element: <TransferPage /> },
          { path: 'profile', element: <ProfilePage /> },
        ],
      },
      {
        element: <RequireAuth requiredRole="app-admin" />,
        children: [{ path: 'admin', element: <AdminPage /> }],
      },
    ],
  },
])
