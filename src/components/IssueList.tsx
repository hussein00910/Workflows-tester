import type { Severity, ValidationIssue } from '../validation/types'

const SECTIONS: { severity: Severity; label: string; openByDefault: boolean }[] = [
  { severity: 'error', label: 'Errors', openByDefault: true },
  { severity: 'warning', label: 'Warnings', openByDefault: false },
  { severity: 'info', label: 'Notes', openByDefault: false },
]

interface IssueListProps {
  issues: ValidationIssue[]
}

export function IssueList({ issues }: IssueListProps) {
  if (issues.length === 0) {
    return <p className="no-issues">No issues found.</p>
  }

  return (
    <div className="issue-list">
      {SECTIONS.map(({ severity, label, openByDefault }) => {
        const group = issues.filter((issue) => issue.severity === severity)
        if (group.length === 0) return null
        return (
          <details key={severity} open={openByDefault} className={`issue-group issue-group--${severity}`}>
            <summary>
              {label} ({group.length})
            </summary>
            <ul>
              {group.map((issue, index) => (
                <li key={`${issue.id}-${index}`}>{issue.message}</li>
              ))}
            </ul>
          </details>
        )
      })}
    </div>
  )
}
