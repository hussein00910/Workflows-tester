import type { ValidationIssue, Workflow } from '../types'

export function validateMetadata(workflow: Workflow): ValidationIssue[] {
  const issues: ValidationIssue[] = []

  if (typeof workflow.name !== 'string' || workflow.name.trim() === '') {
    issues.push({
      id: 'missing-workflow-name',
      severity: 'warning',
      message: 'This workflow does not have a name.',
    })
  }

  if (workflow.active === true) {
    issues.push({
      id: 'workflow-active',
      severity: 'info',
      message: 'This workflow is marked active in the export. It will need to be re-activated after import.',
    })
  }

  return issues
}
