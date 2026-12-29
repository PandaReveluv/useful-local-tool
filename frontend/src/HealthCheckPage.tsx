import { useEffect, useState } from 'react'

type HealthState =
  | { status: 'checking' }
  | { status: 'healthy' }
  | { status: 'error'; message: string }

/**
 * Checks backend liveness at GET /api/health once per visit (and once per
 * explicit retry). Never polls; aborts the in-flight request on unmount.
 */
export default function HealthCheckPage() {
  const [state, setState] = useState<HealthState>({ status: 'checking' })
  const [attempt, setAttempt] = useState(0)

  useEffect(() => {
    const controller = new AbortController()

    const check = async () => {
      try {
        const response = await fetch('/api/health', { signal: controller.signal })
        if (!response.ok) {
          setState({
            status: 'error',
            message: `Request failed with status ${response.status}`
          })
        }
        const payload = (await response.json()) as { status?: unknown }
        if (payload.status !== 'UP') {
          setState({
            status: 'error',
            message: 'Unexpected health payload from the backend.'
          })
        }
        setState({ status: 'healthy' })
      } catch (err) {
        // Aborted requests happen on unmount (and StrictMode double-mount);
        // they are not user-visible failures.
        if (err instanceof DOMException && err.name === 'AbortError') return
        setState({
          status: 'error',
          message: 'Unexpected error while checking backend health.'
        })
      }
    }

    setState({ status: 'checking' })
    void check()
    return () => controller.abort()
  }, [attempt])

  return (
    <div className="app">
      <header className="tool-header">
        <h1>Backend Health</h1>
        <p>Checks that the local backend service is running and responding.</p>
      </header>

      <section aria-live="polite">
        {state.status === 'checking' && <p>Checking backend…</p>}
        {state.status === 'healthy' && (
          <div className="stats" role="status">
            <div className="stat stat-added">
              <span className="stat-value">UP</span>
              <span className="stat-label">Backend is reachable and healthy</span>
            </div>
          </div>
        )}
        {state.status === 'error' && (
          <div className="error" role="alert">
            Backend unavailable: {state.message}
          </div>
        )}
      </section>

      <div className="actions">
        <button
          type="button"
          className="btn btn-primary"
          onClick={() => setAttempt((n) => n + 1)}
          disabled={state.status === 'checking'}
        >
          Retry
        </button>
      </div>
    </div>
  )
}