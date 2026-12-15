import './App.css'
import { FileDropzone } from './components/FileDropzone'
import { ResultsView } from './components/ResultsView'
import { ValidatingView } from './components/ValidatingView'
import { useWorkflowValidation } from './hooks/useWorkflowValidation'

function App() {
  const { status, fileName, report, rejectMessage, validateFile, reset } = useWorkflowValidation()

  return (
    <div className="app">
      <header className="app-header">
        <h1>n8n Workflow Validator</h1>
      </header>
      <main>
        {status === 'idle' && <FileDropzone onFile={validateFile} rejectMessage={rejectMessage} />}
        {status === 'validating' && fileName && <ValidatingView fileName={fileName} />}
        {status === 'done' && fileName && report && (
          <ResultsView fileName={fileName} report={report} onReset={reset} />
        )}
      </main>
    </div>
  )
}

export default App
