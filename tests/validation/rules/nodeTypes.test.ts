import { describe, expect, it } from 'vitest'
import { validateNodeTypes } from '../../../src/validation/rules/nodeTypes'
import type { Workflow } from '../../../src/validation/types'

describe('validateNodeTypes', () => {
  it('produces no issues for a known type with a typeVersion', () => {
    const wf: Workflow = { nodes: [{ name: 'A', type: 'n8n-nodes-base.set', typeVersion: 1 }], connections: {} }
    expect(validateNodeTypes(wf)).toEqual([])
  })

  it('warns (not errors) on an unrecognized node type', () => {
    const wf: Workflow = { nodes: [{ name: 'A', type: 'n8n-nodes-community.something', typeVersion: 1 }], connections: {} }
    const issues = validateNodeTypes(wf)
    expect(issues).toContainEqual(expect.objectContaining({ id: 'unrecognized-node-type', severity: 'warning' }))
  })

  it('warns (not errors) on a missing typeVersion', () => {
    const wf: Workflow = { nodes: [{ name: 'A', type: 'n8n-nodes-base.set' }], connections: {} }
    const issues = validateNodeTypes(wf)
    expect(issues).toContainEqual(expect.objectContaining({ id: 'missing-type-version', severity: 'warning' }))
  })
})
