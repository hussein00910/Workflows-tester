import type { GraphInfo } from '../graph'
import type { ValidationIssue } from '../types'

// Dangling edges were already detected (and skipped) while building the
// graph; here we just turn them into issues. Edges touching a disabled node
// are flagged once per node, not once per edge, since the point is to warn
// about the node's behavior, not enumerate every connection.
export function validateConnections(graphInfo: GraphInfo): ValidationIssue[] {
  const issues: ValidationIssue[] = []

  for (const invalid of graphInfo.invalidEdges) {
    if (invalid.reason === 'unknown-source') {
      issues.push({
        id: 'dangling-connection-source',
        severity: 'error',
        message: `Connections reference a node named "${invalid.from}", which does not exist.`,
      })
    } else {
      issues.push({
        id: 'dangling-connection-target',
        severity: 'error',
        message: `The connection from "${invalid.from}" points to "${invalid.to ?? 'an unknown node'}", which does not exist.`,
      })
    }
  }

  const flagged = new Set<string>()
  const flagDisabled = (name: string): void => {
    const node = graphInfo.nodesByName.get(name)
    if (node?.disabled === true && !flagged.has(name)) {
      flagged.add(name)
      issues.push({
        id: 'connection-through-disabled-node',
        severity: 'warning',
        message: `"${name}" is disabled, but n8n still passes data through disabled nodes at runtime.`,
        nodeName: name,
      })
    }
  }

  for (const edge of graphInfo.edges) {
    flagDisabled(edge.from)
    flagDisabled(edge.to)
  }

  return issues
}
