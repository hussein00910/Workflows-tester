import { describe, expect, it } from 'vitest'
import { validateReachability } from '../../../src/validation/rules/reachability'
import type { Workflow } from '../../../src/validation/types'
import { buildGraphInfo } from '../../helpers/buildGraphInfo'

describe('validateReachability', () => {
  it('produces no issues when every node is reachable from a trigger', () => {
    const wf: Workflow = {
      nodes: [{ name: 'Trigger' }, { name: 'A' }],
      connections: { Trigger: { main: [[{ node: 'A' }]] } },
    }
    expect(validateReachability(wf, buildGraphInfo(wf, ['Trigger']))).toEqual([])
  })

  it('flags a node with edges that is unreachable from any trigger as unreachable-node', () => {
    const wf: Workflow = {
      nodes: [{ name: 'Trigger' }, { name: 'A' }, { name: 'B' }],
      connections: { Trigger: { main: [[{ node: 'A' }]] }, B: { main: [[{ node: 'A' }]] } },
    }
    const issues = validateReachability(wf, buildGraphInfo(wf, ['Trigger']))
    expect(issues).toContainEqual(expect.objectContaining({ id: 'unreachable-node', nodeName: 'B', severity: 'warning' }))
  })

  it('flags a node with no edges at all as isolated-node, not unreachable-node', () => {
    const wf: Workflow = {
      nodes: [{ name: 'Trigger' }, { name: 'A' }, { name: 'Orphan' }],
      connections: { Trigger: { main: [[{ node: 'A' }]] } },
    }
    const issues = validateReachability(wf, buildGraphInfo(wf, ['Trigger']))
    expect(issues).toEqual([expect.objectContaining({ id: 'isolated-node', nodeName: 'Orphan', severity: 'warning' })])
  })
})
