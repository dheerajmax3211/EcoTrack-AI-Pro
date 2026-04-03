import React from 'react'
import { useOnlineStatus } from '../hooks/useOnlineStatus'

export function SkipLink() {
  return (
    <a href="#main-content" className="skip-link">
      Skip to main content
    </a>
  )
}

export function OfflineBanner() {
  const isOnline = useOnlineStatus()

  if (isOnline) return null

  return (
    <div
      role="alert"
      aria-live="assertive"
      className="bg-yellow-500 text-white text-center py-2 text-sm font-medium"
    >
      You are currently offline. Some features may be limited.
    </div>
  )
}

export function LoadingSpinner({ label = 'Loading' }: { label?: string }) {
  return (
    <div className="flex items-center justify-center p-8" role="status" aria-label={label}>
      <div className="animate-spin rounded-full h-8 w-8 border-4 border-primary-500 border-t-transparent" />
      <span className="sr-only">{label}</span>
    </div>
  )
}

export function ErrorBoundary({ children }: { children: React.ReactNode }) {
  return <div className="error-boundary">{children}</div>
}
