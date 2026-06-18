import { describe, expect, it } from 'vitest'
import { validateCycles } from '../../../src/validation/rules/cycles'
import type { Workflow } from '../../../src/validation/types'
import { buildGraphInfo } from '../../helpers/buildGraphInfo'

describe('validateCycles', () => {
  it('produces no issues for an acyclic graph', () => {
    const wf: Workflow = { nodes: [{ name: 'A' }, { name: 'B' }], connections: { A: { main: [[{ node: 'B' }]] } } }
    expect(validateCycles(buildGraphInfo(wf))).toEqual([])
  })

  it('reports an escapable cycle as info, not an error', () => {
    const wf: Workflow = {
      nodes: [{ name: 'Loop' }, { name: 'Process' }, { name: 'Done' }],
      connections: {
        Loop: { main: [[{ node: 'Done' }], [{ node: 'Process' }]] },
        Process: { main: [[{ node: 'Loop' }]] },
      },
    }
    const issues = validateCycles(buildGraphInfo(wf))
    expect(issues).toEqual([expect.objectContaining({ id: 'loop-detected', severity: 'info' })])
  })

  it('reports a non-escapable cycle as an error', () => {
    const wf: Workflow = {
      nodes: [{ name: 'A' }, { name: 'B' }],
      connections: { A: { main: [[{ node: 'B' }]] }, B: { main: [[{ node: 'A' }]] } },
    }
    const issues = validateCycles(buildGraphInfo(wf))
    expect(issues).toEqual([expect.objectContaining({ id: 'infinite-loop', severity: 'error' })])
  })

  it('reports a self-loop with its own warning id, separate from the generic cycle note', () => {
    const wf: Workflow = { nodes: [{ name: 'A' }], connections: { A: { main: [[{ node: 'A' }]] } } }
    const issues = validateCycles(buildGraphInfo(wf))
    expect(issues).toEqual([expect.objectContaining({ id: 'self-loop', severity: 'warning', nodeName: 'A' })])
  })
})
