export interface ToolEntry {
  /** stable slug used for the route segment and nav key */
  id: string
  name: string
  description: string
  /** route path without a leading slash, e.g. "text-compare" */
  path: string
  available: boolean
}

/**
 * Registry of every local tool. Adding a tool means adding one entry here,
 * one route in main.tsx and one component in src/tools/.
 */
export const TOOLS: ToolEntry[] = [
  {
    id: 'text-compare',
    name: 'Text Compare',
    description: 'Word-by-word diff of two texts',
    path: 'text-compare',
    available: true,
  },
  {
    id: 'json-viewer',
    name: 'JSON Viewer',
    description: 'Coming soon',
    path: 'json-viewer',
    available: false,
  },
  {
    id: 'regex-tester',
    name: 'Regex Tester',
    description: 'Coming soon',
    path: 'regex-tester',
    available: false,
  },
]

export const availableTools = TOOLS.filter((tool) => tool.available)