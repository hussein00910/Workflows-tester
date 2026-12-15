import { describe, expect, it } from 'vitest'
import { findTriggerNodes, isTriggerNode, validateTriggers } from '../../../src/validation/rules/triggers'
import type { Workflow } from '../../../src/validation/types'
import { buildGraphInfo } from '../../helpers/buildGraphInfo'

describe('isTriggerNode', () => {
  it.each([
    'n8n-nodes-base.manualTrigger',
    'n8n-nodes-base.webhook',
    'n8n-nodes-base.scheduleTrigger',
    'n8n-nodes-base.cron',
    'n8n-nodes-base.errorTrigger',
    'n8n-nodes-base.executeWorkflowTrigger',
    'someCustomNamespace.someTrigger',
  ])('recognizes %s as a trigger', (type) => {
    expect(isTriggerNode({ type })).toBe(true)
  })

  it('does not treat a regular node as a trigger', () => {
    expect(isTriggerNode({ type: 'n8n-nodes-base.set' })).toBe(false)
  })

  it('handles a missing type gracefully', () => {
    expect(isTriggerNode({})).toBe(false)
  })
})

describe('findTriggerNodes', () => {
  it('returns all trigger-like nodes', () => {
    const wf: Workflow = {
      nodes: [
        { name: 'A', type: 'n8n-nodes-base.manualTrigger' },
        { name: 'B', type: 'n8n-nodes-base.set' },
        { name: 'C', type: 'n8n-nodes-base.webhook' },
      ],
      connections: {},
    }
    expect(findTriggerNodes(wf).map((n) => n.name)).toEqual(['A', 'C'])
  })
})

describe('validateTriggers', () => {
  it('errors when there is no trigger node', () => {
    const wf: Workflow = { nodes: [{ name: 'A' }], connections: {} }
    const issues = validateTriggers(buildGraphInfo(wf, []))
    expect(issues).toEqual([expect.objectContaining({ id: 'no-trigger-node', severity: 'error' })])
  })

  it('warns when there are multiple trigger nodes', () => {
    const wf: Workflow = { nodes: [{ name: 'A' }, { name: 'B' }], connections: {} }
    const issues = validateTriggers(buildGraphInfo(wf, ['A', 'B']))
    expect(issues).toEqual([expect.objectContaining({ id: 'multiple-trigger-nodes', severity: 'warning' })])
  })

  it('produces no issues for exactly one trigger', () => {
    const wf: Workflow = { nodes: [{ name: 'A' }], connections: {} }
    expect(validateTriggers(buildGraphInfo(wf, ['A']))).toEqual([])
  })
})
