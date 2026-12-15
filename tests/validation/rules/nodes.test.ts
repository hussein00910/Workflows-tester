import { describe, expect, it } from 'vitest'
import { validateNodes } from '../../../src/validation/rules/nodes'
import type { Workflow } from '../../../src/validation/types'

function workflow(nodes: Workflow['nodes']): Workflow {
  return { nodes, connections: {} }
}

describe('validateNodes', () => {
  it('passes a fully valid node with no issues', () => {
    const issues = validateNodes(workflow([{ id: '1', name: 'A', type: 'n8n-nodes-base.set', position: [0, 0] }]))
    expect(issues).toEqual([])
  })

  it('flags a missing id', () => {
    const issues = validateNodes(workflow([{ name: 'A', type: 'n8n-nodes-base.set' }]))
    expect(issues).toContainEqual(expect.objectContaining({ id: 'missing-node-id', severity: 'error' }))
  })

  it('flags a missing name', () => {
    const issues = validateNodes(workflow([{ id: '1', type: 'n8n-nodes-base.set' }]))
    expect(issues).toContainEqual(expect.objectContaining({ id: 'missing-node-name', severity: 'error' }))
  })

  it('flags a missing type', () => {
    const issues = validateNodes(workflow([{ id: '1', name: 'A' }]))
    expect(issues).toContainEqual(expect.objectContaining({ id: 'missing-node-type', severity: 'error' }))
  })

  it('flags duplicate node names', () => {
    const issues = validateNodes(
      workflow([
        { id: '1', name: 'A', type: 'n8n-nodes-base.set' },
        { id: '2', name: 'A', type: 'n8n-nodes-base.set' },
      ]),
    )
    expect(issues).toContainEqual(expect.objectContaining({ id: 'duplicate-node-name', severity: 'error' }))
  })

  it('flags duplicate node ids', () => {
    const issues = validateNodes(
      workflow([
        { id: '1', name: 'A', type: 'n8n-nodes-base.set' },
        { id: '1', name: 'B', type: 'n8n-nodes-base.set' },
      ]),
    )
    expect(issues).toContainEqual(expect.objectContaining({ id: 'duplicate-node-id', severity: 'error' }))
  })

  it('flags a malformed position as a warning only', () => {
    const issues = validateNodes(
      workflow([{ id: '1', name: 'A', type: 'n8n-nodes-base.set', position: [0] }]),
    )
    expect(issues).toContainEqual(expect.objectContaining({ id: 'malformed-position', severity: 'warning' }))
  })

  it('does not flag a missing position at all', () => {
    const issues = validateNodes(workflow([{ id: '1', name: 'A', type: 'n8n-nodes-base.set' }]))
    expect(issues.find((i) => i.id === 'malformed-position')).toBeUndefined()
  })
})
