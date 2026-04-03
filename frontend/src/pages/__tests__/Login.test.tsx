import React from 'react'
import { render, screen, fireEvent, waitFor } from '../../test/test-utils'
import Login from '../auth/Login'

describe('Login', () => {
  it('renders login form', () => {
    render(<Login />)
    expect(screen.getByPlaceholderText(/username or email/i)).toBeInTheDocument()
    expect(screen.getByPlaceholderText(/\u2022\u2022\u2022\u2022\u2022\u2022\u2022\u2022/i)).toBeInTheDocument()
    expect(screen.getByRole('button', { name: /sign in/i })).toBeInTheDocument()
  })

  it('shows registration fields when toggled', () => {
    render(<Login />)
    fireEvent.click(screen.getByText(/don't have an account/i))
    expect(screen.getByPlaceholderText(/john/i)).toBeInTheDocument()
    expect(screen.getByPlaceholderText(/john@example.com/i)).toBeInTheDocument()
  })
})
