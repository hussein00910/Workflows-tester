import type { NodeBadge, NodeRow } from '../validation/types'

const BADGES: Record<NodeBadge, { icon: string; label: string }> = {
  trigger: { icon: '▶', label: 'Trigger' },
  reachable: { icon: '✓', label: 'Reachable' },
  unreachable: { icon: '⚠', label: 'Unreachable' },
  disabled: { icon: '⏸', label: 'Disabled' },
  'has-credentials': { icon: '🔑', label: 'Credentials' },
  'unrecognized-type': { icon: '?', label: 'Unrecognized type' },
}

interface NodeTableProps {
  nodes: NodeRow[]
}

export function NodeTable({ nodes }: NodeTableProps) {
  return (
    <table className="node-table">
      <thead>
        <tr>
          <th>Node</th>
          <th>Type</th>
          <th>Status</th>
        </tr>
      </thead>
      <tbody>
        {nodes.map((node) => (
          <tr key={node.id}>
            <td>{node.name}</td>
            <td className="node-type">{node.type}</td>
            <td className="node-badges">
              {node.badges.map((badge) => (
                <span key={badge} className={`badge badge--${badge}`}>
                  <span aria-hidden="true">{BADGES[badge].icon}</span> {BADGES[badge].label}
                </span>
              ))}
            </td>
          </tr>
        ))}
      </tbody>
    </table>
  )
}
