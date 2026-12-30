import { useEffect, useRef, useState } from 'react'
import gsap from 'gsap'
import { useGSAP } from '@gsap/react'

gsap.registerPlugin(useGSAP)

type HealthState =
  | { status: 'checking' }
  | { status: 'healthy' }
  | { status: 'error'; message: string }

/**
 * Checks backend liveness at GET /api/health once per visit (and once per
 * explicit retry). Never polls; aborts the in-flight request on unmount.
 */
export default function HealthCheckPage() {
  const scope = useRef<HTMLDivElement>(null)
  const [state, setState] = useState<HealthState>({ status: 'checking' })
  const [attempt, setAttempt] = useState(0)

  useGSAP(() => {
    const mm = gsap.matchMedia()
    mm.add('(prefers-reduced-motion: no-preference)', () => {
      gsap.from('[data-anim="entrance"]', {
        y: 20,
        autoAlpha: 0,
        duration: 0.5,
        stagger: 0.08,
        ease: 'power2.out',
      })
    })
  }, { scope })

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
          return
        }
        const payload = (await response.json()) as { status?: unknown }
        if (payload.status !== 'UP') {
          setState({
            status: 'error',
            message: 'Unexpected health payload from the backend.'
          })
          return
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
    <div className="app" ref={scope}>
      <header className="tool-header" data-anim="entrance">
        <h1>Backend Health</h1>
        <p>Checks that the local backend service is running and responding.</p>
      </header>

      <section aria-live="polite">
        {state.status === 'checking' && (
          <div className="stats">
            <div className="stat">
              <span className="stat-value">…</span>
              <span className="stat-label">Checking backend</span>
            </div>
          </div>
        )}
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