export type DiffType = 'EQUAL' | 'ADDED' | 'REMOVED'

export interface DiffSegment {
  type: DiffType
  text: string
}

export interface DiffStats {
  addedWords: number
  removedWords: number
  unchangedWords: number
  addedChars: number
  removedChars: number
  unchangedChars: number
}

export interface CompareRequest {
  textLeft: string
  textRight: string
}

export interface CompareResponse {
  segments: DiffSegment[]
  stats: DiffStats
}
