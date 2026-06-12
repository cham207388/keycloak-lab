import { beforeEach, describe, expect, it, vi } from 'vitest'
import { ApiError } from '@/api/client'

vi.mock('@/auth/keycloak', () => ({
  default: {
    authenticated: true,
    token: 'test-token',
    updateToken: vi.fn().mockResolvedValue(true),
  },
}))

describe('api client', () => {
  beforeEach(() => {
    vi.stubGlobal('fetch', vi.fn())
  })

  it('attaches bearer header', async () => {
    const fetchMock = vi.mocked(fetch)
    fetchMock.mockResolvedValue(
      new Response(JSON.stringify([]), { status: 200, headers: { 'Content-Type': 'application/json' } }),
    )

    const { api } = await import('@/api/client')
    await api.listAccounts()

    expect(fetchMock).toHaveBeenCalledWith(
      expect.stringContaining('/api/accounts'),
      expect.objectContaining({
        headers: expect.objectContaining({ Authorization: 'Bearer test-token' }),
      }),
    )
  })

  it('parses problem detail on error', async () => {
    const fetchMock = vi.mocked(fetch)
    fetchMock.mockResolvedValue(
      new Response(
        JSON.stringify({ title: 'Insufficient funds', detail: 'Not enough balance', status: 422 }),
        { status: 422, headers: { 'Content-Type': 'application/json' } },
      ),
    )

    const { api } = await import('@/api/client')

    await expect(api.listAccounts()).rejects.toEqual(
      expect.objectContaining<Partial<ApiError>>({
        status: 422,
        title: 'Insufficient funds',
        detail: 'Not enough balance',
      }),
    )
  })
})
