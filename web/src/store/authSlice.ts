import { createSlice, type PayloadAction } from '@reduxjs/toolkit'

export interface AuthState {
  authenticated: boolean
  username?: string
  roles: string[]
}

const initialState: AuthState = {
  authenticated: false,
  roles: [],
}

const authSlice = createSlice({
  name: 'auth',
  initialState,
  reducers: {
    sessionEstablished: (
      state,
      action: PayloadAction<{ username: string; roles: string[] }>,
    ) => {
      state.authenticated = true
      state.username = action.payload.username
      state.roles = action.payload.roles
    },
    sessionCleared: (state) => {
      state.authenticated = false
      state.username = undefined
      state.roles = []
    },
  },
})

export const { sessionEstablished, sessionCleared } = authSlice.actions
export default authSlice.reducer
