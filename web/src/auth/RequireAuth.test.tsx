import { describe, expect, it, vi } from 'vitest'
import { Provider } from 'react-redux'
import { MemoryRouter, Route, Routes } from 'react-router'
import { render, screen } from '@testing-library/react'
import { configureStore } from '@reduxjs/toolkit'
import { RequireAuth } from '@/auth/RequireAuth'
import authReducer from '@/store/authSlice'

vi.mock('@/auth/keycloak', () => ({
  default: { authenticated: false },
  login: vi.fn(),
}))

function renderRequireAuth(authenticated: boolean, roles: string[] = ['app-user']) {
  const store = configureStore({
    reducer: { auth: authReducer },
    preloadedState: {
      auth: { authenticated, username: authenticated ? 'ebrahim' : undefined, roles },
    },
  })

  return render(
    <Provider store={store}>
      <MemoryRouter initialEntries={['/protected']}>
        <Routes>
          <Route path="/protected" element={<RequireAuth requiredRole="app-admin" />}>
            <Route index element={<div>Secret</div>} />
          </Route>
          <Route path="/forbidden" element={<div>Forbidden page</div>} />
        </Routes>
      </MemoryRouter>
    </Provider>,
  )
}

describe('RequireAuth', () => {
  it('prompts sign-in when unauthenticated', () => {
    renderRequireAuth(false)
    expect(screen.getByText(/Redirecting to sign in/i)).toBeInTheDocument()
  })

  it('redirects to forbidden without required role', () => {
    renderRequireAuth(true, ['app-user'])
    expect(screen.getByText('Forbidden page')).toBeInTheDocument()
  })
})
