import { NavLink, Outlet } from 'react-router-dom'
import { TOOLS } from './tools/registry'

export default function App() {
  return (
    <div className="shell">
      <header className="shell-header">
        <NavLink to="/" className="brand">
          Useful Local Tool
        </NavLink>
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