import { useRef, useState } from 'react'
import type { FormEvent } from 'react'
import gsap from 'gsap'
import { useGSAP } from '@gsap/react'
import type { JsonFormatRequest, JsonFormatResponse } from '../types'

gsap.registerPlugin(useGSAP)

export default function JsonFormatterTool() {
  const scope = useRef<HTMLDivElement>(null)
  const [inputText, setInputText] = useState('')
  const [result, setResult] = useState<JsonFormatResponse | null>(null)
  const [loading, setLoading] = useState(false)
  const [error, setError] = useState<string | null>(null)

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
    <div className="app" ref={scope}>
      <header className="tool-header" data-anim="entrance">
        <h1>JSON Formatter</h1>
        <p>Paste JSON below to validate and pretty-print it with two-space indentation.</p>
      </header>

      <form className="editor-grid" onSubmit={formatJson}>
        <div className="editor-pane" data-anim="entrance">
          <label htmlFor="json-input">Input JSON</label>
          <textarea
            id="json-input"
            className="json-editor"
            value={inputText}
            onChange={(e) => setInputText(e.target.value)}
            placeholder="Paste JSON here..."
            spellCheck={false}
          />
        </div>
        <div className="editor-pane" data-anim="entrance">
          <label htmlFor="json-output">Formatted JSON</label>
          <textarea
            id="json-output"
            className="json-editor"
            value={result?.formattedJson ?? ''}
            readOnly
            placeholder="Formatted JSON will appear here..."
            spellCheck={false}
          />
        </div>

        <div className="actions" data-anim="entrance">
          <button type="submit" className="btn btn-primary" disabled={loading}>
            {loading ? 'Formatting…' : 'Format'}
          </button>
          <button type="button" className="btn" onClick={clearAll}>
            Clear
          </button>
        </div>
      </form>

      {error && (
        <div className="error" role="alert" data-anim="entrance">
          {error}
        </div>
      )}
    </div>
  )
}