import { describe, expect, it } from 'vitest'
import { hasCredentials, validateCredentials } from '../../../src/validation/rules/credentials'
import type { Workflow } from '../../../src/validation/types'

describe('hasCredentials', () => {
  it('is false when there is no credentials field', () => {
    expect(hasCredentials({})).toBe(false)
  })

  it('is false for an empty credentials object', () => {
    expect(hasCredentials({ credentials: {} })).toBe(false)
  })

  it('is true when credentials are present', () => {
    expect(hasCredentials({ credentials: { slackApi: { id: '1', name: 'Slack' } } })).toBe(true)
  })
})

describe('validateCredentials', () => {
  it('produces an info note, not an error or warning, for a node with credentials', () => {
    const wf: Workflow = {
      nodes: [{ name: 'Slack', credentials: { slackApi: { id: '1', name: 'Slack' } } }],
      connections: {},
    }
    const issues = validateCredentials(wf)
    expect(issues).toEqual([expect.objectContaining({ id: 'requires-credentials', severity: 'info', nodeName: 'Slack' })])
  })

  it('produces no issues when no node has credentials', () => {
    const wf: Workflow = { nodes: [{ name: 'Set' }], connections: {} }
    expect(validateCredentials(wf)).toEqual([])
  })
})
