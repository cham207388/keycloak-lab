import { describe, expect, it } from 'vitest'
import { Provider } from 'react-redux'
import { render, screen } from '@testing-library/react'
import { configureStore } from '@reduxjs/toolkit'
import { RoleGate } from '@/auth/RoleGate'
import authReducer from '@/store/authSlice'

function renderWithRoles(roles: string[]) {
  const store = configureStore({
    reducer: { auth: authReducer },
    preloadedState: {
      auth: { authenticated: true, username: 'test', roles },
    },
  })

  return render(
    <Provider store={store}>
      <RoleGate role="app-admin">
        <span>Admin only</span>
      </RoleGate>
    </Provider>,
  )
}

describe('RoleGate', () => {
  it('hides admin content for app-user', () => {
    renderWithRoles(['app-user'])
    expect(screen.queryByText('Admin only')).not.toBeInTheDocument()
  })

  it('shows admin content for app-admin', () => {
    renderWithRoles(['app-user', 'app-admin'])
    expect(screen.getByText('Admin only')).toBeInTheDocument()
  })
})
