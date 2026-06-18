import { describe, expect, it } from 'vitest'
import { validateConnections } from '../../../src/validation/rules/connections'
import type { Workflow } from '../../../src/validation/types'
import { buildGraphInfo } from '../../helpers/buildGraphInfo'

function workflow(nodes: Workflow['nodes'], connections: Workflow['connections']): Workflow {
  return { nodes, connections }
}

describe('validateConnections', () => {
  it('produces no issues for a fully valid graph', () => {
    const wf = workflow([{ name: 'A' }, { name: 'B' }], { A: { main: [[{ node: 'B' }]] } })
    expect(validateConnections(buildGraphInfo(wf, ['A']))).toEqual([])
  })

  it('flags a dangling connection key referencing an unknown source node', () => {
    const wf = workflow([{ name: 'A' }], { Ghost: { main: [[{ node: 'A' }]] } })
    const issues = validateConnections(buildGraphInfo(wf))
    expect(issues).toContainEqual(expect.objectContaining({ id: 'dangling-connection-source', severity: 'error' }))
  })

  it('flags a dangling connection target referencing an unknown node, but keeps the rest of the graph intact', () => {
    const wf = workflow([{ name: 'A' }, { name: 'B' }], { A: { main: [[{ node: 'B' }, { node: 'Ghost' }]] } })
    const graphInfo = buildGraphInfo(wf, ['A'])
    const issues = validateConnections(graphInfo)
    expect(issues).toContainEqual(expect.objectContaining({ id: 'dangling-connection-target', severity: 'error' }))
    expect(graphInfo.adjacency.get('A')).toEqual(['B'])
  })

  it('warns once when a connection touches a disabled node', () => {
    const wf = workflow(
      [{ name: 'A' }, { name: 'B', disabled: true }, { name: 'C' }],
      { A: { main: [[{ node: 'B' }]] }, B: { main: [[{ node: 'C' }]] } },
    )
    const issues = validateConnections(buildGraphInfo(wf, ['A']))
    const warnings = issues.filter((i) => i.id === 'connection-through-disabled-node')
    expect(warnings).toHaveLength(1)
    expect(warnings[0].nodeName).toBe('B')
  })
})
