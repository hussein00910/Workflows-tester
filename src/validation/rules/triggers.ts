import type { GraphInfo } from '../graph'
import type { ValidationIssue, Workflow, WorkflowNode } from '../types'

// Explicit hints catch trigger-like nodes whose type string doesn't contain
// "trigger" (e.g. the legacy Cron node, or webhook).
const TRIGGER_TYPE_HINTS = ['webhook', 'cron']

export function isTriggerNode(node: WorkflowNode): boolean {
  if (typeof node.type !== 'string') return false
  const lower = node.type.toLowerCase()
  return lower.includes('trigger') || TRIGGER_TYPE_HINTS.some((hint) => lower.includes(hint))
}

export function findTriggerNodes(workflow: Workflow): WorkflowNode[] {
  return workflow.nodes.filter(isTriggerNode)
}

// Multiple triggers are valid in n8n (each starts its own execution) but
// worth flagging since a beginner may not expect it. Zero triggers means the
// workflow can never start on its own.
export function validateTriggers(graphInfo: GraphInfo): ValidationIssue[] {
  if (graphInfo.triggers.length === 0) {
    return [
      {
        id: 'no-trigger-node',
        severity: 'error',
        message: 'No trigger node was found, so this workflow cannot start on its own.',
      },
    ]
  }

  if (graphInfo.triggers.length > 1) {
    return [
      {
        id: 'multiple-trigger-nodes',
        severity: 'warning',
        message: `Found ${graphInfo.triggers.length} trigger nodes (${graphInfo.triggers.join(', ')}). This is valid, but worth double-checking.`,
      },
    ]
  }

  return []
}
