import { StrictMode } from 'react'
import { createRoot } from 'react-dom/client'
import { Provider } from 'react-redux'
import { RouterProvider } from 'react-router'
import { Toaster } from 'sonner'
import { initKeycloak } from '@/auth/keycloak'
import { router } from '@/router'
import { store } from '@/store/store'
import './index.css'

const root = document.getElementById('root')

if (!root) {
  throw new Error('Root element not found')
}

void initKeycloak().then(() => {
  createRoot(root).render(
    <StrictMode>
      <Provider store={store}>
        <RouterProvider router={router} />
        <Toaster richColors position="top-right" />
      </Provider>
    </StrictMode>,
  )
})
