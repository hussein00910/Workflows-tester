import { buildGraph, detectCycles, traverse, type GraphInfo } from './graph'
import { validateConnections } from './rules/connections'
import { validateCredentials, hasCredentials } from './rules/credentials'
import { validateCycles } from './rules/cycles'
import { validateMetadata } from './rules/metadata'
import { validateNodes } from './rules/nodes'
import { KNOWN_NODE_TYPES, validateNodeTypes } from './rules/nodeTypes'
import { validateReachability } from './rules/reachability'
import { parseJsonText, validateStructure } from './rules/structural'
import { findTriggerNodes, validateTriggers } from './rules/triggers'
import type { NodeBadge, NodeRow, ValidationIssue, ValidationReport, Workflow } from './types'

function buildNodeRows(workflow: Workflow, graphInfo: GraphInfo): NodeRow[] {
  return workflow.nodes.map((node, index) => {
    const name = typeof node.name === 'string' && node.name.trim() !== '' ? node.name : `#${index + 1}`
    const badges: NodeBadge[] = []

    const isTrigger = graphInfo.triggers.includes(name)
    if (isTrigger) badges.push('trigger')
    if (node.disabled === true) badges.push('disabled')
    if (graphInfo.visited.has(name)) {
      if (!isTrigger) badges.push('reachable')
    } else {
      badges.push('unreachable')
    }
    if (hasCredentials(node)) badges.push('has-credentials')
    if (typeof node.type === 'string' && !KNOWN_NODE_TYPES.has(node.type)) badges.push('unrecognized-type')

    return {
      id: typeof node.id === 'string' && node.id.trim() !== '' ? node.id : `unknown-${index}`,
      name,
      type: typeof node.type === 'string' && node.type.trim() !== '' ? node.type : 'unknown',
      badges,
    }
  })
}

function finalize(issues: ValidationIssue[], nodes: NodeRow[]): ValidationReport {
  const errorCount = issues.filter((i) => i.severity === 'error').length
  const warningCount = issues.filter((i) => i.severity === 'warning').length
  const infoCount = issues.filter((i) => i.severity === 'info').length

  return {
    verdict: errorCount === 0 ? 'ready' : 'has-issues',
    issues,
    nodes,
    summary: { errorCount, warningCount, infoCount },
  }
}

// Entry point: takes the raw text of an uploaded file and runs the full
// validation pipeline. Hard structural failures (invalid JSON, missing
// nodes/connections, etc.) short-circuit immediately with just that one
// issue; everything past that point runs every rule and merges the results.
export function runValidation(text: string): ValidationReport {
  const { data, issue: parseIssue } = parseJsonText(text)
  if (parseIssue) {
    return finalize([parseIssue], [])
  }

  const { workflow, issue: structuralIssue } = validateStructure(data)
  if (!workflow) {
    return finalize([structuralIssue!], [])
  }

  const built = buildGraph(workflow)
  const triggers = findTriggerNodes(workflow)
    .map((node) => node.name)
    .filter((name): name is string => typeof name === 'string')
  const { visited, order } = traverse(built.adjacency, triggers)
  const cycles = detectCycles(built.adjacency)

  const graphInfo: GraphInfo = { ...built, triggers, visited, order, ...cycles }

  const issues = [
    ...validateNodes(workflow),
    ...validateConnections(graphInfo),
    ...validateTriggers(graphInfo),
    ...validateReachability(workflow, graphInfo),
    ...validateCycles(graphInfo),
    ...validateCredentials(workflow),
    ...validateNodeTypes(workflow),
    ...validateMetadata(workflow),
  ]

  return finalize(issues, buildNodeRows(workflow, graphInfo))
}
