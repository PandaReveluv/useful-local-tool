import { useEffect, useRef, useState } from 'react'
import gsap from 'gsap'
import { useGSAP } from '@gsap/react'
import { NavLink, Outlet } from 'react-router-dom'
import { TOOLS } from './tools/registry'

gsap.registerPlugin(useGSAP)

type Theme = 'light' | 'dark'

const THEME_KEY = 'useful-local-tool-theme'

function systemTheme(): Theme {
  return window.matchMedia('(prefers-color-scheme: light)').matches ? 'light' : 'dark'
}

function savedTheme(): Theme | null {
  try {
    const value = localStorage.getItem(THEME_KEY)
    return value === 'light' || value === 'dark' ? value : null
  } catch {
    return null
  }
}

export default function App() {
  const [theme, setTheme] = useState<Theme>(() => savedTheme() ?? systemTheme())
  const [persisted, setPersisted] = useState(true)
  const shellRef = useRef<HTMLDivElement>(null)

  useEffect(() => {
    document.documentElement.dataset.theme = theme
  }, [theme])

  useGSAP(
    () => {
      const mm = gsap.matchMedia()
      mm.add('(prefers-reduced-motion: no-preference)', () => {
        gsap.from(shellRef.current?.children ?? [], {
          opacity: 0,
          y: 12,
          duration: 0.4,
          stagger: 0.08,
          ease: 'power2.out',
        })
      })
      return () => mm.revert()
    },
    { scope: shellRef },
  )

  function toggleTheme() {
    const next: Theme = theme === 'dark' ? 'light' : 'dark'
    setTheme(next)
    try {
      localStorage.setItem(THEME_KEY, next)
      setPersisted(true)
    } catch {
      setPersisted(false)
    }
  }

  return (
    <div className="shell" ref={shellRef}>
      <header className="shell-header">
        <NavLink to="/" className="brand">
          Useful Local Tool
        </NavLink>
        <div className="header-actions">
          {!persisted && (
            <span className="theme-status" role="status">
              Theme choice is not saved
            </span>
          )}
          <button
            type="button"
            className="theme-toggle"
            onClick={toggleTheme}
            aria-label={`Switch to ${theme === 'dark' ? 'light' : 'dark'} theme`}
          >
            {theme === 'dark' ? 'Light mode' : 'Dark mode'}
          </button>
        </div>
      </header>

      <div className="shell-body">
        <nav className="sidebar">
          <div className="sidebar-heading">Tools</div>
          <ul className="tool-list">
            {TOOLS.map(tool =>
              tool.available ? (
                <li key={tool.id}>
                  <NavLink to={tool.path} className="tool-link">
                    <span className="tool-name">{tool.name}</span>
                    <span className="tool-desc">{tool.description}</span>
                  </NavLink>
                </li>
              ) : (
                <li key={tool.id} className="tool-link tool-link-disabled" aria-disabled="true">
                  <span className="tool-name">{tool.name}</span>
                  <span className="tool-desc">{tool.description}</span>
                </li>
              ),
            )}
          </ul>
          <div className="sidebar-footer">
            <NavLink to="/healthcheck" className="tool-link">
              <span className="tool-name">Healthcheck</span>
              <span className="tool-desc">Check backend status</span>
            </NavLink>
          </div>
        </nav>

        <main className="tool-content">
          <Outlet />
        </main>
      </div>
    </div>
  )
}