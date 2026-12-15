import type { ValidationIssue, Workflow } from '../types'

export function parseJsonText(text: string): { data?: unknown; issue?: ValidationIssue } {
  try {
    return { data: JSON.parse(text) }
  } catch (error) {
    return {
      issue: {
        id: 'invalid-json',
        severity: 'error',
        message: `The file is not valid JSON: ${(error as Error).message}`,
      },
    }
  }
}

// Hard structural checks that must pass before any graph analysis can run.
// Returns the first failure found (root/nodes/connections checks are
// mutually exclusive failure modes, so there is no benefit in collecting
// more than one) and short-circuits the rest of validation when present.
export function validateStructure(data: unknown): { workflow: Workflow | null; issue?: ValidationIssue } {
  if (typeof data !== 'object' || data === null || Array.isArray(data)) {
    return {
      workflow: null,
      issue: {
        id: 'invalid-root',
        severity: 'error',
        message: 'The workflow file must contain a JSON object at the root.',
      },
    }
  }

  const obj = data as Record<string, unknown>
  const nodes = obj.nodes

  if (!Array.isArray(nodes)) {
    return {
      workflow: null,
      issue: {
        id: 'missing-nodes',
        severity: 'error',
        message: 'The workflow is missing a "nodes" array.',
      },
    }
  }

  if (nodes.length === 0) {
    return {
      workflow: null,
      issue: {
        id: 'empty-nodes',
        severity: 'error',
        message: 'The workflow has no nodes.',
      },
    }
  }

  const connections = obj.connections
  if (typeof connections !== 'object' || connections === null || Array.isArray(connections)) {
    return {
      workflow: null,
      issue: {
        id: 'missing-connections',
        severity: 'error',
        message: 'The workflow is missing a "connections" object.',
      },
    }
  }

  return {
    workflow: {
      ...obj,
      nodes,
      connections: connections as Workflow['connections'],
    },
  }
}
