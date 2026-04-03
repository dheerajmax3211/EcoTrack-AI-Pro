import React from 'react'
import { render, screen } from '../../test/test-utils'
import Layout from '../Layout'

describe('Layout', () => {
  it('renders navigation items', () => {
    render(
      <Layout>
        <div>Test Content</div>
      </Layout>
    )
    expect(screen.getByText(/dashboard/i)).toBeInTheDocument()
    expect(screen.getByText(/waste log/i)).toBeInTheDocument()
    expect(screen.getByText(/goals/i)).toBeInTheDocument()
    expect(screen.getByText(/ai insights/i)).toBeInTheDocument()
  })

  it('renders children content', () => {
    render(
      <Layout>
        <div data-testid="child">Test Content</div>
      </Layout>
    )
    expect(screen.getByTestId('child')).toBeInTheDocument()
  })
})
