import React from 'react'
import { render, screen, fireEvent, waitFor } from '../../test/test-utils'
import WasteLog from '../WasteLog'

describe('WasteLog', () => {
  it('renders waste entries list', async () => {
    render(<WasteLog />)
    await waitFor(() => {
      expect(screen.getByText(/plastic bottles/i)).toBeInTheDocument()
    })
  })

  it('shows add entry form when button clicked', async () => {
    render(<WasteLog />)
    fireEvent.click(screen.getByRole('button', { name: /add entry/i }))
    await waitFor(() => {
      expect(screen.getByPlaceholderText(/e.g., apple cores/i)).toBeInTheDocument()
    })
  })
})
