// Loose shape for arbitrary, possibly-malformed n8n workflow JSON.
// Fields are typed as `unknown` where the input cannot be trusted; rules
// narrow them with runtime checks rather than assuming a well-formed file.

export interface WorkflowNode {
  id?: unknown
  name?: unknown
  type?: unknown
  typeVersion?: unknown
  position?: unknown
  disabled?: unknown
  credentials?: unknown
  [key: string]: unknown
}

export interface ConnectionTarget {
  node?: unknown
  type?: unknown
  index?: unknown
}

export interface NodeConnections {
  main?: unknown
  [key: string]: unknown
}

// A workflow that has passed structural validation: `nodes` is a non-empty
// array and `connections` is an object, but individual node/connection
// entries may still be malformed.
export interface Workflow {
  name?: unknown
  active?: unknown
  nodes: WorkflowNode[]
  connections: Record<string, NodeConnections>
  [key: string]: unknown
}

export type Severity = 'error' | 'warning' | 'info'

export interface ValidationIssue {
  id: string
  severity: Severity
  message: string
  nodeName?: string
}

export type NodeBadge =
  | 'trigger'
  | 'reachable'
  | 'unreachable'
  | 'disabled'
  | 'has-credentials'
  | 'unrecognized-type'

export interface NodeRow {
  id: string
  name: string
  type: string
  badges: NodeBadge[]
}

export type Verdict = 'ready' | 'has-issues'

export interface ValidationReport {
  verdict: Verdict
  issues: ValidationIssue[]
  nodes: NodeRow[]
  summary: {
    errorCount: number
    warningCount: number
    infoCount: number
  }
}
