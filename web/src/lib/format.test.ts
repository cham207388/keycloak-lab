import { describe, expect, it } from 'vitest'
import { formatAccountNumber, formatCurrency } from '@/lib/format'

describe('format', () => {
  it('formats currency', () => {
    expect(formatCurrency(1234.5)).toBe('$1,234.50')
  })

  it('masks account numbers', () => {
    expect(formatAccountNumber('1234567890')).toBe('••••7890')
  })
})
