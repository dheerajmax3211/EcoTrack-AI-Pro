import React from 'react'
import { render, screen, waitFor } from '../../test/test-utils'
import Dashboard from '../Dashboard'

describe('Dashboard', () => {
  it('renders dashboard stats', async () => {
    render(<Dashboard />)
    await waitFor(() => {
      expect(screen.getByText(/total waste tracked/i)).toBeInTheDocument()
      expect(screen.getByText(/recycled/i)).toBeInTheDocument()
    })
  })

  it('shows waste trends chart', async () => {
    render(<Dashboard />)
    await waitFor(() => {
      expect(screen.getByText(/waste trends/i)).toBeInTheDocument()
    })
  })
})
