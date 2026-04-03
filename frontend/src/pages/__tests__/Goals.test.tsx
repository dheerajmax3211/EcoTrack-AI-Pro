import React from 'react'
import { render, screen, fireEvent, waitFor } from '../../test/test-utils'
import Goals from '../Goals'

describe('Goals', () => {
  it('renders goals list', async () => {
    render(<Goals />)
    await waitFor(() => {
      expect(screen.getByText(/recycle 100kg plastic/i)).toBeInTheDocument()
    })
  })

  it('shows create goal form', async () => {
    render(<Goals />)
    fireEvent.click(screen.getByRole('button', { name: /new goal/i }))
    await waitFor(() => {
      expect(screen.getByPlaceholderText(/e.g., reduce plastic/i)).toBeInTheDocument()
    })
  })
})
