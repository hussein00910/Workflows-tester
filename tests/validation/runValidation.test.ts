import { describe, expect, it } from 'vitest'
import { runValidation } from '../../src/validation/runValidation'

describe('runValidation', () => {
  it('short-circuits on invalid JSON with a single issue', () => {
    const report = runValidation('{ not json')
    expect(report.verdict).toBe('has-issues')
    expect(report.issues.map((i) => i.id)).toEqual(['invalid-json'])
    expect(report.nodes).toEqual([])
  })

  it('short-circuits on a structural error without running graph rules', () => {
    const report = runValidation(JSON.stringify({ nodes: [] }))
    expect(report.verdict).toBe('has-issues')
    expect(report.issues.map((i) => i.id)).toEqual(['empty-nodes'])
  })

  it('returns a ready verdict with zero errors for a clean workflow', () => {
    const report = runValidation(
      JSON.stringify({
        name: 'Clean',
        nodes: [
          { id: '1', name: 'Trigger', type: 'n8n-nodes-base.manualTrigger', typeVersion: 1 },
          { id: '2', name: 'Set', type: 'n8n-nodes-base.set', typeVersion: 1 },
        ],
        connections: { Trigger: { main: [[{ node: 'Set', type: 'main', index: 0 }]] } },
      }),
    )
    expect(report.verdict).toBe('ready')
    expect(report.summary.errorCount).toBe(0)
  })

  it('returns has-issues when any rule produces an error, even with valid JSON structure', () => {
    const report = runValidation(
      JSON.stringify({
        name: 'No trigger',
        nodes: [{ id: '1', name: 'Set', type: 'n8n-nodes-base.set', typeVersion: 1 }],
        connections: {},
      }),
    )
    expect(report.verdict).toBe('has-issues')
    expect(report.issues.map((i) => i.id)).toContain('no-trigger-node')
  })

  it('never lets warnings or info issues alone affect the verdict', () => {
    const report = runValidation(
      JSON.stringify({
        nodes: [{ id: '1', name: 'Trigger', type: 'n8n-nodes-base.manualTrigger', typeVersion: 1 }],
        connections: {},
      }),
    )
    expect(report.issues.every((i) => i.severity !== 'error')).toBe(true)
    expect(report.verdict).toBe('ready')
  })

  it('builds a node row with the trigger and reachable badges', () => {
    const report = runValidation(
      JSON.stringify({
        name: 'Clean',
        nodes: [
          { id: '1', name: 'Trigger', type: 'n8n-nodes-base.manualTrigger', typeVersion: 1 },
          { id: '2', name: 'Set', type: 'n8n-nodes-base.set', typeVersion: 1 },
        ],
        connections: { Trigger: { main: [[{ node: 'Set', type: 'main', index: 0 }]] } },
      }),
    )
    expect(report.nodes.find((n) => n.name === 'Trigger')?.badges).toEqual(['trigger'])
    expect(report.nodes.find((n) => n.name === 'Set')?.badges).toEqual(['reachable'])
  })
})
