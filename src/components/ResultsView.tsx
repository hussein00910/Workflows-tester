import type { ValidationReport } from '../validation/types'
import { IssueList } from './IssueList'
import { NodeTable } from './NodeTable'

interface ResultsViewProps {
  fileName: string
  report: ValidationReport
  onReset: () => void
}

export function ResultsView({ fileName, report, onReset }: ResultsViewProps) {
  const { verdict, summary } = report
  const isReady = verdict === 'ready'

  return (
    <div className="results-view">
      <div className={`verdict-banner verdict-banner--${isReady ? 'ready' : 'has-issues'}`}>
        <h2>{isReady ? 'Ready to import' : 'Has issues'}</h2>
        <p>
          "{fileName}" — {summary.errorCount} error{summary.errorCount === 1 ? '' : 's'},{' '}
          {summary.warningCount} warning{summary.warningCount === 1 ? '' : 's'}
          {summary.infoCount > 0 ? `, ${summary.infoCount} note${summary.infoCount === 1 ? '' : 's'}` : ''}
        </p>
      </div>

      <IssueList issues={report.issues} />

      {report.nodes.length > 0 && (
        <section>
          <h3>Nodes</h3>
          <NodeTable nodes={report.nodes} />
        </section>
      )}

      <button type="button" onClick={onReset} className="upload-another">
        Upload another file
      </button>
    </div>
  )
}
