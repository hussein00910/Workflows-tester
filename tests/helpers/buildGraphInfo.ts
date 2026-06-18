import { buildGraph, detectCycles, traverse, type GraphInfo } from '../../src/validation/graph'
import type { Workflow } from '../../src/validation/types'

// Assembles a full GraphInfo the same way runValidation does, so individual
// rule unit tests can exercise a rule against a realistic graph without
// going through the whole pipeline (and without hand-faking the shape).
export function buildGraphInfo(workflow: Workflow, triggers: string[] = []): GraphInfo {
  const built = buildGraph(workflow)
  const { visited, order } = traverse(built.adjacency, triggers)
  const cycles = detectCycles(built.adjacency)
  return { ...built, triggers, visited, order, ...cycles }
}
