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

export interface JsonFormatRequest {
  text: string
}

export interface JsonFormatResponse {
  formattedJson: string | null
  error: string | null
}

export interface TextTemplateSaveRequest {
  title: string
  content: string
}

export interface TextTemplateResponse {
  id: string
  title: string
  content: string
  variables: string[]
}

export interface TextTemplateRenderRequest {
  values: Record<string, string>
}

export interface TextTemplateRenderResponse {
  result: string
}

export interface TextTemplateErrorResponse {
  error: string
}
