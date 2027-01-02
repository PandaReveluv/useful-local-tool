import { StrictMode } from 'react'
import type { ReactNode } from 'react'
import { createRoot } from 'react-dom/client'
import { BrowserRouter, Navigate, Route, Routes } from 'react-router-dom'
import './index.css'
import App from './App.tsx'
import TextCompareTool from './tools/TextCompareTool.tsx'
import JsonFormatterTool from './tools/JsonFormatterTool.tsx'
import TextTemplateTool from './tools/TextTemplateTool.tsx'
import HealthCheckPage from './HealthCheckPage.tsx'
import { availableTools } from './tools/registry.ts'

/** Page components for the available tools, keyed by registry id. */
const toolPages: Record<string, ReactNode> = {
  'text-compare': <TextCompareTool />,
  'json-formatter': <JsonFormatterTool />,
  'text-template': <TextTemplateTool />,
}

const home = `/${availableTools[0]?.path ?? 'text-compare'}`

createRoot(document.getElementById('root')!).render(
  <StrictMode>
    <BrowserRouter>
      <Routes>
        <Route path="/" element={<App />}>
          <Route index element={<Navigate to={home} replace />} />
          {availableTools.map((tool) => (
            <Route key={tool.id} path={tool.path} element={toolPages[tool.id]} />
          ))}
          <Route path="healthcheck" element={<HealthCheckPage />} />
          <Route path="*" element={<Navigate to={home} replace />} />
        </Route>
      </Routes>
    </BrowserRouter>
  </StrictMode>,
)
