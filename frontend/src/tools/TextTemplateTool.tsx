import { useCallback, useEffect, useRef, useState } from 'react'
import type { FormEvent } from 'react'
import gsap from 'gsap'
import { useGSAP } from '@gsap/react'
import type {
  TextTemplateErrorResponse,
  TextTemplateRenderRequest,
  TextTemplateRenderResponse,
  TextTemplateResponse,
  TextTemplateSaveRequest,
} from '../types'

gsap.registerPlugin(useGSAP)

const API_BASE = '/api/text-templates'

async function parseError(response: Response): Promise<string> {
  try {
    const data = (await response.json()) as TextTemplateErrorResponse
    if (data?.error) return data.error
  } catch {
    // fall through to generic message
  }
  return `Request failed with status ${response.status}`
}

export default function TextTemplateTool() {
  const scope = useRef<HTMLDivElement>(null)
  const [templates, setTemplates] = useState<TextTemplateResponse[]>([])
  const [selectedId, setSelectedId] = useState<string | null>(null)
  const [values, setValues] = useState<Record<string, string>>({})
  const [result, setResult] = useState<string | null>(null)
  const [loading, setLoading] = useState(false)
  const [saving, setSaving] = useState(false)
  const [error, setError] = useState<string | null>(null)
  const [clipboardError, setClipboardError] = useState<string | null>(null)
  const [copyNotice, setCopyNotice] = useState<string | null>(null)

  // Create/edit form state.
  const [title, setTitle] = useState('')
  const [content, setContent] = useState('')
  const [editingId, setEditingId] = useState<string | null>(null)

  const selected = templates.find((t) => t.id === selectedId) ?? null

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

  const loadTemplates = useCallback(async () => {
    setLoading(true)
    setError(null)
    try {
      const response = await fetch(API_BASE)
      if (!response.ok) {
        setError(await parseError(response))
        return
      }
      const data = (await response.json()) as TextTemplateResponse[]
      setTemplates(data)
    } catch (err) {
      setError(err instanceof Error ? err.message : 'Unexpected error while loading templates.')
    } finally {
      setLoading(false)
    }
  }, [])

  useEffect(() => {
    void loadTemplates()
  }, [loadTemplates])

  const selectTemplate = (template: TextTemplateResponse | null) => {
    setSelectedId(template?.id ?? null)
    setValues({})
    setResult(null)
    setClipboardError(null)
    setCopyNotice(null)
    setEditingId(template?.id ?? null)
    setTitle(template?.title ?? '')
    setContent(template?.content ?? '')
  }

  const saveTemplate = async (event: FormEvent) => {
    event.preventDefault()
    setSaving(true)
    setError(null)
    setClipboardError(null)
    const body: TextTemplateSaveRequest = { title, content }
    try {
      const response = await fetch(
        editingId ? `${API_BASE}/${editingId}` : API_BASE,
        {
          method: editingId ? 'PUT' : 'POST',
          headers: { 'Content-Type': 'application/json' },
          body: JSON.stringify(body),
        },
      )
      if (!response.ok) {
        setError(await parseError(response))
        return
      }
      const saved = (await response.json()) as TextTemplateResponse
      setTemplates((prev) => {
        const exists = prev.some((t) => t.id === saved.id)
        const next = exists
          ? prev.map((t) => (t.id === saved.id ? saved : t))
          : [...prev, saved]
        return next
      })
      // Editing or creating clears prior render state for this template.
      setSelectedId(saved.id)
      setEditingId(saved.id)
      setValues({})
      setResult(null)
    } catch (err) {
      setError(err instanceof Error ? err.message : 'Unexpected error while saving the template.')
    } finally {
      setSaving(false)
    }
  }

  const deleteTemplate = async (id: string) => {
    setSaving(true)
    setError(null)
    setClipboardError(null)
    try {
      const response = await fetch(`${API_BASE}/${id}`, { method: 'DELETE' })
      if (!response.ok && response.status !== 204) {
        setError(await parseError(response))
        return
      }
      setTemplates((prev) => prev.filter((t) => t.id !== id))
      if (selectedId === id) {
        selectTemplate(null)
      }
    } catch (err) {
      setError(err instanceof Error ? err.message : 'Unexpected error while deleting the template.')
    } finally {
      setSaving(false)
    }
  }

  const renderTemplate = async (event: FormEvent) => {
    event.preventDefault()
    if (!selected) return
    setError(null)
    setClipboardError(null)
    setCopyNotice(null)
    setResult(null)
    // Do not submit blank values.
    const filled: Record<string, string> = {}
    for (const name of selected.variables) {
      const value = values[name] ?? ''
      if (value.trim() === '') {
        setError(`Please fill in the value for {${name}}.`)
        return
      }
      filled[name] = value
    }
    const body: TextTemplateRenderRequest = { values: filled }
    try {
      const response = await fetch(`${API_BASE}/${selected.id}/render`, {
        method: 'POST',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify(body),
      })
      if (!response.ok) {
        setError(await parseError(response))
        return
      }
      const data = (await response.json()) as TextTemplateRenderResponse
      setResult(data.result)
    } catch (err) {
      setError(err instanceof Error ? err.message : 'Unexpected error while rendering the template.')
    }
  }

  const copyResult = async () => {
    if (result === null) return
    setClipboardError(null)
    setCopyNotice(null)
    try {
      await navigator.clipboard.writeText(result)
      setCopyNotice('Result copied to clipboard.')
    } catch (err) {
      setClipboardError(
        err instanceof Error ? err.message : 'Could not copy the result to the clipboard.',
      )
    }
  }

  return (
    <div className="app" ref={scope}>
      <header className="tool-header" data-anim="entrance">
        <h1>Text Template</h1>
        <p>
          Save templates with {'{placeholder}'} variables, fill in the values, and render the result
          on the server.
        </p>
      </header>

      <div className="editor-grid">
        <section className="editor-pane" data-anim="entrance">
          <label htmlFor="template-list">Saved templates</label>
          <select
            id="template-list"
            value={selectedId ?? ''}
            onChange={(e) => {
              const next = templates.find((t) => t.id === e.target.value) ?? null
              selectTemplate(next)
            }}
            disabled={loading}
          >
            <option value="">Select a template…</option>
            {templates.map((t) => (
              <option key={t.id} value={t.id}>
                {t.title}
              </option>
            ))}
          </select>
          {loading && <p className="tool-desc">Loading templates…</p>}
        </section>

        <form className="editor-pane" onSubmit={saveTemplate} data-anim="entrance">
          <label htmlFor="template-title">{editingId ? 'Edit template' : 'New template'}</label>
          <input
            id="template-title"
            value={title}
            onChange={(e) => setTitle(e.target.value)}
            placeholder="Template title"
            required
          />
          <label htmlFor="template-content">Content</label>
          <textarea
            id="template-content"
            value={content}
            onChange={(e) => setContent(e.target.value)}
            placeholder="Hello {name}, welcome!"
            spellCheck={false}
          />
          <div className="actions">
            <button type="submit" className="btn btn-primary" disabled={saving}>
              {saving ? 'Saving…' : editingId ? 'Update' : 'Create'}
            </button>
            {editingId && (
              <button
                type="button"
                className="btn"
                onClick={() => void deleteTemplate(editingId)}
                disabled={saving}
              >
                Delete
              </button>
            )}
            {editingId && (
              <button
                type="button"
                className="btn"
                onClick={() => selectTemplate(null)}
                disabled={saving}
              >
                New
              </button>
            )}
          </div>
        </form>
      </div>

      {selected && (
        <form className="editor-pane" onSubmit={renderTemplate} data-anim="entrance">
          <label>Variable values</label>
          {selected.variables.length === 0 ? (
            <p className="tool-desc">This template has no variables.</p>
          ) : (
            selected.variables.map((name) => (
              <div key={name}>
                <label htmlFor={`var-${name}`}>{`{${name}}`}</label>
                <input
                  id={`var-${name}`}
                  value={values[name] ?? ''}
                  onChange={(e) => setValues((prev) => ({ ...prev, [name]: e.target.value }))}
                  placeholder={`Value for {${name}}`}
                  required
                />
              </div>
            ))
          )}
          <div className="actions">
            <button type="submit" className="btn btn-primary" disabled={saving}>
              Render
            </button>
            {result !== null && (
              <button type="button" className="btn" onClick={() => void copyResult()}>
                Copy
              </button>
            )}
          </div>
        </form>
      )}

      {result !== null && (
        <section className="editor-pane" aria-live="polite" data-anim="entrance">
          <label htmlFor="render-result">Result</label>
          <textarea id="render-result" value={result} readOnly spellCheck={false} />
        </section>
      )}

      {error && (
        <div className="error" role="alert" data-anim="entrance">
          {error}
        </div>
      )}
      {clipboardError && (
        <div className="error" role="alert" data-anim="entrance">
          {clipboardError}
        </div>
      )}
      {copyNotice && (
        <p className="tool-desc" role="status" data-anim="entrance">
          {copyNotice}
        </p>
      )}
    </div>
  )
}