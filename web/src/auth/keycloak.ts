import Keycloak from 'keycloak-js'
import { sessionCleared, sessionEstablished } from '@/store/authSlice'
import { store } from '@/store/store'

const keycloak = new Keycloak({
  url: import.meta.env.VITE_KEYCLOAK_URL ?? 'http://localhost:8080',
  realm: import.meta.env.VITE_KEYCLOAK_REALM ?? 'poc-realm',
  clientId: import.meta.env.VITE_KEYCLOAK_CLIENT_ID ?? 'poc-web',
})

let initPromise: Promise<boolean> | null = null

function syncSession() {
  if (!keycloak.authenticated || !keycloak.tokenParsed) {
    store.dispatch(sessionCleared())
    return
  }

  const parsed = keycloak.tokenParsed as {
    preferred_username?: string
    realm_access?: { roles?: string[] }
  }

  store.dispatch(
    sessionEstablished({
      username: parsed.preferred_username ?? 'user',
      roles: parsed.realm_access?.roles ?? [],
    }),
  )
}

export function getRegistrationUrl(): string {
  const base = import.meta.env.VITE_KEYCLOAK_URL ?? 'http://localhost:8080'
  const realm = import.meta.env.VITE_KEYCLOAK_REALM ?? 'poc-realm'
  const clientId = import.meta.env.VITE_KEYCLOAK_CLIENT_ID ?? 'poc-web'
  const redirectUri = encodeURIComponent(window.location.origin)
  return `${base}/realms/${realm}/protocol/openid-connect/registrations?client_id=${clientId}&response_type=code&scope=openid&redirect_uri=${redirectUri}`
}

export function initKeycloak(): Promise<boolean> {
  if (!initPromise) {
    keycloak.onTokenExpired = () => keycloak.updateToken(30)
    keycloak.onAuthSuccess = syncSession
    keycloak.onAuthLogout = () => store.dispatch(sessionCleared())

    initPromise = keycloak
      .init({
        onLoad: 'check-sso',
        pkceMethod: 'S256',
        silentCheckSsoRedirectUri: `${window.location.origin}/silent-check-sso.html`,
        checkLoginIframe: false,
      })
      .then((authenticated) => {
        syncSession()
        return authenticated
      })
  }
  return initPromise
}

export function login() {
  return keycloak.login({ redirectUri: window.location.href })
}

export function logout() {
  return keycloak.logout({ redirectUri: window.location.origin })
}

export default keycloak
