import { describe, expect, it } from 'vitest'
import { parseJsonText, validateStructure } from '../../../src/validation/rules/structural'

describe('parseJsonText', () => {
  it('parses valid JSON', () => {
    const { data, issue } = parseJsonText('{"a": 1}')
    expect(issue).toBeUndefined()
    expect(data).toEqual({ a: 1 })
  })

  it('returns an invalid-json error for malformed text', () => {
    const { data, issue } = parseJsonText('{ "a": ')
    expect(data).toBeUndefined()
    expect(issue?.id).toBe('invalid-json')
    expect(issue?.severity).toBe('error')
  })
})

describe('validateStructure', () => {
  it('rejects a non-object root', () => {
    const { workflow, issue } = validateStructure([1, 2, 3])
    expect(workflow).toBeNull()
    expect(issue?.id).toBe('invalid-root')
  })

  it('rejects null root', () => {
    const { workflow, issue } = validateStructure(null)
    expect(workflow).toBeNull()
    expect(issue?.id).toBe('invalid-root')
  })

  it('rejects a missing nodes array', () => {
    const { workflow, issue } = validateStructure({ connections: {} })
    expect(workflow).toBeNull()
    expect(issue?.id).toBe('missing-nodes')
  })

  it('rejects a non-array nodes field', () => {
    const { workflow, issue } = validateStructure({ nodes: 'oops', connections: {} })
    expect(workflow).toBeNull()
    expect(issue?.id).toBe('missing-nodes')
  })

  it('rejects an empty nodes array', () => {
    const { workflow, issue } = validateStructure({ nodes: [], connections: {} })
    expect(workflow).toBeNull()
    expect(issue?.id).toBe('empty-nodes')
  })

  it('rejects a missing connections object', () => {
    const { workflow, issue } = validateStructure({ nodes: [{ name: 'A' }] })
    expect(workflow).toBeNull()
    expect(issue?.id).toBe('missing-connections')
  })

  it('rejects a non-object connections field', () => {
    const { workflow, issue } = validateStructure({ nodes: [{ name: 'A' }], connections: [] })
    expect(workflow).toBeNull()
    expect(issue?.id).toBe('missing-connections')
  })

  it('accepts a minimally valid shape with no issue', () => {
    const { workflow, issue } = validateStructure({ nodes: [{ name: 'A' }], connections: {} })
    expect(issue).toBeUndefined()
    expect(workflow).toEqual({ nodes: [{ name: 'A' }], connections: {} })
  })
})
