import type { GraphInfo } from '../graph'
import type { ValidationIssue, Workflow } from '../types'

// Isolated nodes (no edges at all) get a more direct message than the
// generic "unreachable" one, since the cause is obvious and worth calling
// out distinctly for a beginner.
export function validateReachability(workflow: Workflow, graphInfo: GraphInfo): ValidationIssue[] {
  const issues: ValidationIssue[] = []

  for (const node of workflow.nodes) {
    if (typeof node.name !== 'string') continue
    if (graphInfo.visited.has(node.name)) continue

    const hasOutgoing = (graphInfo.adjacency.get(node.name)?.length ?? 0) > 0
    const hasIncoming = (graphInfo.reverseAdjacency.get(node.name)?.length ?? 0) > 0

    if (!hasOutgoing && !hasIncoming) {
      issues.push({
        id: 'isolated-node',
        severity: 'warning',
        message: `"${node.name}" has no connections at all and will never run.`,
        nodeName: node.name,
      })
    } else {
      issues.push({
        id: 'unreachable-node',
        severity: 'warning',
        message: `"${node.name}" can't be reached from any trigger node.`,
        nodeName: node.name,
      })
    }
  }

  return issues
}
