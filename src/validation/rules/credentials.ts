import type { ValidationIssue, Workflow } from '../types'

export function hasCredentials(node: { credentials?: unknown }): boolean {
  return (
    typeof node.credentials === 'object' &&
    node.credentials !== null &&
    Object.keys(node.credentials).length > 0
  )
}

// This tool can't validate credentials (they're stripped/re-mapped on
// import), so a node referencing them is only ever an info note reminding
// the user to reconnect after import.
export function validateCredentials(workflow: Workflow): ValidationIssue[] {
  const issues: ValidationIssue[] = []

  workflow.nodes.forEach((node, index) => {
    if (!hasCredentials(node)) return
    const label = typeof node.name === 'string' && node.name.trim() !== '' ? node.name : `#${index + 1}`
    issues.push({
      id: 'requires-credentials',
      severity: 'info',
      message: `"${label}" requires credentials; this tool doesn't validate them. Reconnect credentials after import.`,
      nodeName: label,
    })
  })

  return issues
}
