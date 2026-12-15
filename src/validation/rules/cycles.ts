import type { GraphInfo } from '../graph'
import type { ValidationIssue } from '../types'

// A cycle where every node in its SCC has some edge leading outside it is an
// intentional loop pattern (e.g. SplitInBatches) - info only. A cycle with
// no escape edge anywhere in the SCC would run forever - an error.
// Self-loops are reported separately with a clearer, beginner-friendly
// message rather than folding them into the generic cycle note.
export function validateCycles(graphInfo: GraphInfo): ValidationIssue[] {
  const issues: ValidationIssue[] = []

  graphInfo.sccs.forEach((component, i) => {
    if (graphInfo.escapable[i]) {
      issues.push({
        id: 'loop-detected',
        severity: 'info',
        message: `Nodes ${component.join(', ')} form a loop with a way out - this looks like an intentional loop (e.g. batching), not a bug.`,
      })
    } else {
      issues.push({
        id: 'infinite-loop',
        severity: 'error',
        message: `Nodes ${component.join(', ')} form a cycle with no way out - this would run forever.`,
      })
    }
  })

  for (const name of graphInfo.selfLoops) {
    issues.push({
      id: 'self-loop',
      severity: 'warning',
      message: `"${name}" connects to itself.`,
      nodeName: name,
    })
  }

  return issues
}
