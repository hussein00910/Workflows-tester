import type { ValidationIssue, Workflow, WorkflowNode } from '../types'

export function describeNode(node: WorkflowNode, index: number): string {
  return typeof node.name === 'string' && node.name.trim() !== '' ? `"${node.name}"` : `#${index + 1}`
}

function isValidPositionTuple(position: unknown): boolean {
  return Array.isArray(position) && position.length === 2 && position.every((value) => typeof value === 'number')
}

// Per-node field checks plus duplicate name/id detection across the whole
// node list. Duplicate names are an error because n8n itself forbids them
// (connections key on node name, so a duplicate is ambiguous); duplicate ids
// are an error for the same reason. Malformed position is cosmetic only.
export function validateNodes(workflow: Workflow): ValidationIssue[] {
  const issues: ValidationIssue[] = []
  const namesSeen = new Map<string, number>()
  const idsSeen = new Map<string, number>()

  workflow.nodes.forEach((node, index) => {
    const label = describeNode(node, index)

    if (typeof node.id !== 'string' || node.id.trim() === '') {
      issues.push({ id: 'missing-node-id', severity: 'error', message: `Node ${label} is missing an "id".` })
    }
    if (typeof node.name !== 'string' || node.name.trim() === '') {
      issues.push({ id: 'missing-node-name', severity: 'error', message: `Node ${label} is missing a "name".` })
    }
    if (typeof node.type !== 'string' || node.type.trim() === '') {
      issues.push({ id: 'missing-node-type', severity: 'error', message: `Node ${label} is missing a "type".` })
    }
    if (node.position !== undefined && !isValidPositionTuple(node.position)) {
      issues.push({
        id: 'malformed-position',
        severity: 'warning',
        message: `Node ${label} has a malformed "position" value; this is cosmetic and won't affect import.`,
      })
    }

    if (typeof node.name === 'string') {
      namesSeen.set(node.name, (namesSeen.get(node.name) ?? 0) + 1)
    }
    if (typeof node.id === 'string') {
      idsSeen.set(node.id, (idsSeen.get(node.id) ?? 0) + 1)
    }
  })

  for (const [name, count] of namesSeen) {
    if (count > 1) {
      issues.push({
        id: 'duplicate-node-name',
        severity: 'error',
        message: `Multiple nodes are named "${name}". Node names must be unique.`,
        nodeName: name,
      })
    }
  }

  for (const [id, count] of idsSeen) {
    if (count > 1) {
      issues.push({
        id: 'duplicate-node-id',
        severity: 'error',
        message: `Multiple nodes share the id "${id}".`,
      })
    }
  }

  return issues
}
