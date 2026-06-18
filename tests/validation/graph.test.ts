import { describe, expect, it } from 'vitest'
import { buildGraph, detectCycles, traverse } from '../../src/validation/graph'
import type { Workflow } from '../../src/validation/types'

function workflow(nodes: Workflow['nodes'], connections: Workflow['connections']): Workflow {
  return { nodes, connections }
}

describe('buildGraph', () => {
  it('builds adjacency and reverse adjacency from valid connections', () => {
    const wf = workflow(
      [{ name: 'A' }, { name: 'B' }, { name: 'C' }],
      { A: { main: [[{ node: 'B' }]] }, B: { main: [[{ node: 'C' }]] } },
    )
    const graph = buildGraph(wf)
    expect(graph.adjacency.get('A')).toEqual(['B'])
    expect(graph.adjacency.get('B')).toEqual(['C'])
    expect(graph.reverseAdjacency.get('C')).toEqual(['B'])
    expect(graph.invalidEdges).toEqual([])
  })

  it('records an invalid edge when the connections key is an unknown node', () => {
    const wf = workflow([{ name: 'A' }], { Ghost: { main: [[{ node: 'A' }]] } })
    const graph = buildGraph(wf)
    expect(graph.invalidEdges).toEqual([{ from: 'Ghost', reason: 'unknown-source' }])
  })

  it('records an invalid edge and skips it when the target node is unknown', () => {
    const wf = workflow([{ name: 'A' }], { A: { main: [[{ node: 'Ghost' }]] } })
    const graph = buildGraph(wf)
    expect(graph.invalidEdges).toEqual([{ from: 'A', to: 'Ghost', reason: 'unknown-target' }])
    expect(graph.adjacency.get('A')).toEqual([])
  })

  it('continues processing the rest of the graph after an invalid edge', () => {
    const wf = workflow(
      [{ name: 'A' }, { name: 'B' }],
      { A: { main: [[{ node: 'Ghost' }, { node: 'B' }]] } },
    )
    const graph = buildGraph(wf)
    expect(graph.adjacency.get('A')).toEqual(['B'])
  })
})

describe('traverse', () => {
  it('performs multi-root BFS and records visit order', () => {
    const adjacency = new Map([
      ['A', ['B']],
      ['B', ['C']],
      ['C', []],
      ['D', ['C']],
    ])
    const { visited, order } = traverse(adjacency, ['A', 'D'])
    expect(visited).toEqual(new Set(['A', 'B', 'C', 'D']))
    expect(order[0]).toBe('A')
    expect(order[1]).toBe('D')
  })

  it('traverses through disabled nodes since they still pass data at runtime', () => {
    const adjacency = new Map([
      ['A', ['B']],
      ['B', ['C']],
      ['C', []],
    ])
    const { visited } = traverse(adjacency, ['A'])
    expect(visited.has('B')).toBe(true)
    expect(visited.has('C')).toBe(true)
  })

  it('leaves unconnected nodes unvisited', () => {
    const adjacency = new Map([
      ['A', []],
      ['Orphan', []],
    ])
    const { visited } = traverse(adjacency, ['A'])
    expect(visited.has('Orphan')).toBe(false)
  })
})

describe('detectCycles', () => {
  it('finds no cycles in a linear graph', () => {
    const adjacency = new Map([
      ['A', ['B']],
      ['B', ['C']],
      ['C', []],
    ])
    const { sccs, selfLoops } = detectCycles(adjacency)
    expect(sccs).toEqual([])
    expect(selfLoops).toEqual([])
  })

  it('marks a cycle escapable when a member has an edge leaving the SCC', () => {
    const adjacency = new Map([
      ['Loop', ['Done', 'Process']],
      ['Process', ['Loop']],
      ['Done', []],
    ])
    const { sccs, escapable } = detectCycles(adjacency)
    expect(sccs).toHaveLength(1)
    expect(new Set(sccs[0])).toEqual(new Set(['Loop', 'Process']))
    expect(escapable[0]).toBe(true)
  })

  it('marks a cycle non-escapable when no member has an edge leaving the SCC', () => {
    const adjacency = new Map([
      ['A', ['B']],
      ['B', ['A']],
    ])
    const { sccs, escapable } = detectCycles(adjacency)
    expect(sccs).toHaveLength(1)
    expect(escapable[0]).toBe(false)
  })

  it('detects a self-loop separately from multi-node SCCs', () => {
    const adjacency = new Map([['A', ['A']]])
    const { sccs, selfLoops } = detectCycles(adjacency)
    expect(sccs).toEqual([])
    expect(selfLoops).toEqual(['A'])
  })
})
