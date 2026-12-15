import { describe, expect, it } from 'vitest'
import { validateMetadata } from '../../../src/validation/rules/metadata'
import type { Workflow } from '../../../src/validation/types'

describe('validateMetadata', () => {
  it('produces no issues for a named, inactive workflow', () => {
    const wf: Workflow = { name: 'My workflow', active: false, nodes: [], connections: {} }
    expect(validateMetadata(wf)).toEqual([])
  })

  it('warns when the workflow name is missing', () => {
    const wf: Workflow = { nodes: [], connections: {} }
    expect(validateMetadata(wf)).toContainEqual(expect.objectContaining({ id: 'missing-workflow-name', severity: 'warning' }))
  })

  it('warns when the workflow name is an empty string', () => {
    const wf: Workflow = { name: '   ', nodes: [], connections: {} }
    expect(validateMetadata(wf)).toContainEqual(expect.objectContaining({ id: 'missing-workflow-name', severity: 'warning' }))
  })

  it('notes (info only) when the workflow is marked active', () => {
    const wf: Workflow = { name: 'My workflow', active: true, nodes: [], connections: {} }
    expect(validateMetadata(wf)).toContainEqual(expect.objectContaining({ id: 'workflow-active', severity: 'info' }))
  })
})
