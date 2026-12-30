import { useRef, useState } from 'react'
import type { FormEvent, ReactNode } from 'react'
import gsap from 'gsap'
import { useGSAP } from '@gsap/react'
import type { CompareRequest, CompareResponse, DiffSegment } from '../types'

gsap.registerPlugin(useGSAP)

const SAMPLE_LEFT = 'The quick brown fox jumps over the lazy dog. It was a bright cold day in April.'
const SAMPLE_RIGHT = 'The very quick red fox jumped over a lazy dog. It was a bright sunny day in April, with birds singing.'

interface DiffRow {
  left: string | null
  right: string | null
  type: DiffSegment['type']
}

function buildRows(segments: DiffSegment[]): DiffRow[] {
  return segments.map((segment) => ({
    left: segment.type === 'ADDED' ? null : segment.text,
    right: segment.type === 'REMOVED' ? null : segment.text,
    type: segment.type,
  }))
}

type Tone = 'added' | 'removed' | 'unchanged'

const WS_MARKERS: Record<string, string> = {
  ' ': '·',
  '\t': '→',
  '\n': '↵',
}

const WHITESPACE_RUN = /^[ \t\r\n\f\v]+$/

/**
 * Renders a verbatim segment: whitespace runs become decorative markers,
 * while the real characters stay in the DOM (visually hidden) so copy &
 * paste keep the original text.
 */
function renderDiffText(text: string): ReactNode {
  return text.split(/([ \t\r\n\f\v]+)/).map((part, i) => {
    if (part === '') return null
    if (!WHITESPACE_RUN.test(part)) return part
    const markers = [...part].map(ch => WS_MARKERS[ch] ?? '·').join('')
    return (
      <span className="ws" key={i}>
        {markers}
        <span className="ws-raw">{part}</span>
      </span>
    )
  })
}

export default function TextCompareTool() {
  const scope = useRef<HTMLDivElement>(null)
  const [leftText, setLeftText] = useState('')
  const [rightText, setRightText] = useState('')
  const [result, setResult] = useState<CompareResponse | null>(null)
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

  useGSAP(() => {
    if (!result) return
    const mm = gsap.matchMedia()
    mm.add('(prefers-reduced-motion: no-preference)', () => {
      gsap.fromTo(
        '.diff-row',
        { y: 14, autoAlpha: 0 },
        {
          y: 0,
          autoAlpha: 1,
          duration: 0.35,
          stagger: 0.025,
          ease: 'power2.out',
          clearProps: 'visibility',
        },
      )
    })
  }, { dependencies: [result], scope })

  const compare = async (event: FormEvent) => {
    event.preventDefault()
    setLoading(true)
    setError(null)
    try {
      const body: CompareRequest = { textLeft: leftText, textRight: rightText }
      const response = await fetch('/api/text-compare', {
        method: 'POST',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify(body),
      })
      if (!response.ok) {
        throw new Error(`Request failed with status ${response.status}`)
      }
      setResult((await response.json()) as CompareResponse)
    } catch (err) {
      setError(err instanceof Error ? err.message : 'Unexpected error while comparing text.')
    } finally {
      setLoading(false)
    }
  }

  const loadSample = () => {
    setLeftText(SAMPLE_LEFT)
    setRightText(SAMPLE_RIGHT)
  }

  const clearAll = () => {
    setLeftText('')
    setRightText('')
    setResult(null)
    setError(null)
  }

  const stats = result?.stats

  return (
    <div className="app" ref={scope}>
      <header className="tool-header" data-anim="entrance">
        <h1>Text Compare</h1>
        <p>Paste two texts below to see a word-by-word diff. Whitespace is highlighted, not hidden.</p>
      </header>

      <form className="editor-grid" onSubmit={compare} data-anim="entrance">
        <div className="editor-pane">
          <label htmlFor="text-left">Original text</label>
          <textarea
            id="text-left"
            value={leftText}
            onChange={(e) => setLeftText(e.target.value)}
            placeholder="Paste the original text here..."
            spellCheck={false}
          />
        </div>
        <div className="editor-pane">
          <label htmlFor="text-right">Compared text</label>
          <textarea
            id="text-right"
            value={rightText}
            onChange={(e) => setRightText(e.target.value)}
            placeholder="Paste the changed text here..."
            spellCheck={false}
          />
        </div>

        <div className="actions">
          <button type="submit" className="btn btn-primary" disabled={loading}>
            {loading ? 'Comparing…' : 'Compare'}
          </button>
          <button type="button" className="btn" onClick={loadSample}>
            Load sample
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

      {result && stats && (
        <section className="result" aria-live="polite">
          <div className="stats">
            <StatItem label="Words added" value={stats.addedWords} tone="added" />
            <StatItem label="Words removed" value={stats.removedWords} tone="removed" />
            <StatItem label="Words unchanged" value={stats.unchangedWords} tone="unchanged" />
            <StatItem label="Chars added" value={stats.addedChars} tone="added" />
            <StatItem label="Chars removed" value={stats.removedChars} tone="removed" />
            <StatItem label="Chars unchanged" value={stats.unchangedChars} tone="unchanged" />
          </div>

          <div className="diff">
            <div className="diff-head">
              <span>Original</span>
              <span>Compared</span>
            </div>
            {buildRows(result.segments).map((row, index) => (
              <div className={`diff-row diff-${row.type}`} key={index}>
                <div className={`diff-cell${row.left === null ? ' diff-cell-empty' : ''}`}>
                  <span className="diff-cell-label">Original</span>
                  {row.left === null ? '' : renderDiffText(row.left)}
                </div>
                <div className={`diff-cell${row.right === null ? ' diff-cell-empty' : ''}`}>
                  <span className="diff-cell-label">Compared</span>
                  {row.right === null ? '' : renderDiffText(row.right)}
                </div>
              </div>
            ))}
          </div>
        </section>
      )}

      <footer className="app-footer" data-anim="entrance">
        <span className="legend legend-added">Added</span>
        <span className="legend legend-removed">Removed</span>
        <span className="legend legend-unchanged">Unchanged</span>
      </footer>
    </div>
  )
}

interface StatItemProps {
  label: string
  value: number
  tone: Tone
}

/** Animated counter for one stat card; respects reduced-motion preferences. */
function StatItem({ label, value, tone }: StatItemProps) {
  const valueRef = useRef<HTMLSpanElement>(null)
  const toneClass = tone === 'added' ? 'stat-added' : tone === 'removed' ? 'stat-removed' : ''

  useGSAP(
    () => {
      const el = valueRef.current
      if (!el) return
      const mm = gsap.matchMedia()
      mm.add('(prefers-reduced-motion: no-preference)', () => {
        const counter = { n: 0 }
        gsap.to(counter, {
          n: value,
          duration: 0.8,
          ease: 'power2.out',
          snap: { n: 1 },
          onUpdate: () => {
            el.textContent = String(counter.n)
          },
        })
      })
      mm.add('(prefers-reduced-motion: reduce)', () => {
        el.textContent = String(value)
      })
      return () => mm.revert()
    },
    { dependencies: [value] },
  )

  return (
    <div className={`stat ${toneClass}`}>
      <span ref={valueRef} className="stat-value">
        {value}
      </span>
      <span className="stat-label">{label}</span>
    </div>
  )
}