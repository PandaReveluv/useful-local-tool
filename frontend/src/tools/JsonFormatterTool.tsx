import { useState } from 'react'
import type { FormEvent } from 'react'
import type { JsonFormatRequest, JsonFormatResponse } from '../types'

export default function JsonFormatterTool() {
  const [inputText, setInputText] = useState('')
  const [result, setResult] = useState<JsonFormatResponse | null>(null)
  const [loading, setLoading] = useState(false)
  const [error, setError] = useState<string | null>(null)

  const formatJson = async (event: FormEvent) => {
    event.preventDefault()
    setLoading(true)
    setError(null)
    setResult(null)
    try {
      const body: JsonFormatRequest = { text: inputText }
      const response = await fetch('/api/json-format', {
        method: 'POST',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify(body),
      })
      const data = (await response.json()) as JsonFormatResponse
      if (!response.ok) {
        setError(data.error ?? `Request failed with status ${response.status}`)
        return
      }
      setResult(data)
    } catch (err) {
      setError(err instanceof Error ? err.message : 'Unexpected error while formatting JSON.')
    } finally {
      setLoading(false)
    }
  }

  const clearAll = () => {
    setInputText('')
    setResult(null)
    setError(null)
  }

  return (
    <div className="app">
      <header className="tool-header">
        <h1>JSON Formatter</h1>
        <p>Paste JSON below to validate and pretty-print it with two-space indentation.</p>
      </header>

      <form className="editor-grid" onSubmit={formatJson}>
        <div className="editor-pane">
          <label htmlFor="json-input">Input JSON</label>
          <textarea
            id="json-input"
            value={inputText}
            onChange={(e) => setInputText(e.target.value)}
            placeholder="Paste JSON here..."
            spellCheck={false}
          />
        </div>
        <div className="editor-pane">
          <label htmlFor="json-output">Formatted JSON</label>
          <textarea
            id="json-output"
            value={result?.formattedJson ?? ''}
            readOnly
            placeholder="Formatted JSON will appear here..."
            spellCheck={false}
          />
        </div>

        <div className="actions">
          <button type="submit" className="btn btn-primary" disabled={loading}>
            {loading ? 'Formatting…' : 'Format'}
          </button>
          <button type="button" className="btn" onClick={clearAll}>
            Clear
          </button>
        </div>
      </form>

      {error && (
        <div className="error" role="alert">
          {error}
        </div>
      )}
    </div>
  )
}