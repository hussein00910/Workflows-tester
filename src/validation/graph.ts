import type { Workflow, WorkflowNode } from './types'

export interface Edge {
  from: string
  to: string
}

export interface InvalidEdge {
  from: string
  to?: string
  reason: 'unknown-source' | 'unknown-target'
}

export interface BuiltGraph {
  nodesByName: Map<string, WorkflowNode>
  adjacency: Map<string, string[]>
  reverseAdjacency: Map<string, string[]>
  edges: Edge[]
  invalidEdges: InvalidEdge[]
}

// Flattens `connections[name].main` (array of output slots, each an array of
// `{ node, type, index }`) into a simple adjacency list. Edges pointing at a
// node name that doesn't exist (as source key or target) are collected as
// `invalidEdges` and skipped rather than thrown, so the rest of the graph can
// still be traversed and analyzed.
export function buildGraph(workflow: Workflow): BuiltGraph {
  const nodesByName = new Map<string, WorkflowNode>()
  for (const node of workflow.nodes) {
    if (typeof node.name === 'string') {
      nodesByName.set(node.name, node)
    }
  }

  const adjacency = new Map<string, string[]>()
  const reverseAdjacency = new Map<string, string[]>()
  for (const name of nodesByName.keys()) {
    adjacency.set(name, [])
    reverseAdjacency.set(name, [])
  }

  const edges: Edge[] = []
  const invalidEdges: InvalidEdge[] = []

  for (const [sourceName, sourceConnections] of Object.entries(workflow.connections ?? {})) {
    if (!nodesByName.has(sourceName)) {
      invalidEdges.push({ from: sourceName, reason: 'unknown-source' })
      continue
    }

    const mainSlots = sourceConnections?.main
    if (!Array.isArray(mainSlots)) continue

    for (const slot of mainSlots) {
      if (!Array.isArray(slot)) continue
      for (const target of slot) {
        const targetName = (target as { node?: unknown } | null)?.node
        if (typeof targetName !== 'string' || !nodesByName.has(targetName)) {
          invalidEdges.push({
            from: sourceName,
            to: typeof targetName === 'string' ? targetName : undefined,
            reason: 'unknown-target',
          })
          continue
        }
        edges.push({ from: sourceName, to: targetName })
        adjacency.get(sourceName)!.push(targetName)
        reverseAdjacency.get(targetName)!.push(sourceName)
      }
    }
  }

  return { nodesByName, adjacency, reverseAdjacency, edges, invalidEdges }
}

// Multi-root BFS starting from every trigger node simultaneously. Traverses
// through disabled nodes (n8n still passes data through them at runtime) but
// callers can flag them separately using the node's own `disabled` field.
// `order` is an approximate execution-order preview, not a true
// data-dependency order.
export function traverse(
  adjacency: Map<string, string[]>,
  roots: string[],
): { visited: Set<string>; order: string[] } {
  const visited = new Set<string>(roots)
  const order: string[] = []
  const queue: string[] = [...roots]

  while (queue.length > 0) {
    const current = queue.shift()!
    order.push(current)
    for (const next of adjacency.get(current) ?? []) {
      if (!visited.has(next)) {
        visited.add(next)
        queue.push(next)
      }
    }
  }

  return { visited, order }
}

export interface CycleInfo {
  // Strongly connected components of size > 1 (multi-node cycles).
  sccs: string[][]
  // Parallel to `sccs`: true if some node in the component has an edge
  // leaving the component (an intentional, escapable loop like
  // SplitInBatches); false if the component has no way out (infinite loop).
  escapable: boolean[]
  // Node names that have a direct edge to themselves.
  selfLoops: string[]
}

// Tarjan's SCC algorithm to find cycles, then classify each multi-node SCC
// as escapable or not based on whether any member has an outgoing edge that
// leaves the component.
export function detectCycles(adjacency: Map<string, string[]>): CycleInfo {
  let index = 0
  const indices = new Map<string, number>()
  const lowlink = new Map<string, number>()
  const onStack = new Set<string>()
  const stack: string[] = []
  const sccs: string[][] = []

  function strongConnect(v: string): void {
    indices.set(v, index)
    lowlink.set(v, index)
    index++
    stack.push(v)
    onStack.add(v)

    for (const w of adjacency.get(v) ?? []) {
      if (!indices.has(w)) {
        strongConnect(w)
        lowlink.set(v, Math.min(lowlink.get(v)!, lowlink.get(w)!))
      } else if (onStack.has(w)) {
        lowlink.set(v, Math.min(lowlink.get(v)!, indices.get(w)!))
      }
    }

    if (lowlink.get(v) === indices.get(v)) {
      const component: string[] = []
      let w: string
      do {
        w = stack.pop()!
        onStack.delete(w)
        component.push(w)
      } while (w !== v)
      if (component.length > 1) {
        sccs.push(component)
      }
    }
  }

  for (const v of adjacency.keys()) {
    if (!indices.has(v)) strongConnect(v)
  }

  const selfLoops: string[] = []
  for (const [node, targets] of adjacency) {
    if (targets.includes(node)) selfLoops.push(node)
  }

  const escapable = sccs.map((component) => {
    const memberSet = new Set(component)
    return component.some((node) => (adjacency.get(node) ?? []).some((target) => !memberSet.has(target)))
  })

  return { sccs, escapable, selfLoops }
}

// Everything the per-rule functions need about the graph, assembled once by
// `runValidation` and passed to every rule as `(workflow, graphInfo) => issues`.
export interface GraphInfo extends BuiltGraph, CycleInfo {
  triggers: string[]
  visited: Set<string>
  order: string[]
}
