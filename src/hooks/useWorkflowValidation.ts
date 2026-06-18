import { useCallback, useState } from 'react'
import { runValidation } from '../validation/runValidation'
import type { ValidationReport } from '../validation/types'

export type ValidationStatus = 'idle' | 'validating' | 'done'

export interface UseWorkflowValidation {
  status: ValidationStatus
  fileName: string | null
  report: ValidationReport | null
  rejectMessage: string | null
  validateFile: (file: File) => void
  reset: () => void
}

export function useWorkflowValidation(): UseWorkflowValidation {
  const [status, setStatus] = useState<ValidationStatus>('idle')
  const [fileName, setFileName] = useState<string | null>(null)
  const [report, setReport] = useState<ValidationReport | null>(null)
  const [rejectMessage, setRejectMessage] = useState<string | null>(null)

  const validateFile = useCallback((file: File) => {
    if (!file.name.toLowerCase().endsWith('.json')) {
      setRejectMessage(`"${file.name}" doesn't look like a JSON file. Please upload the .json file you exported from n8n.`)
      return
    }

    setRejectMessage(null)
    setFileName(file.name)
    setStatus('validating')

    const reader = new FileReader()
    reader.onload = () => {
      const text = typeof reader.result === 'string' ? reader.result : ''
      setReport(runValidation(text))
      setStatus('done')
    }
    reader.onerror = () => {
      setReport({
        verdict: 'has-issues',
        issues: [{ id: 'file-read-error', severity: 'error', message: 'This file could not be read.' }],
        nodes: [],
        summary: { errorCount: 1, warningCount: 0, infoCount: 0 },
      })
      setStatus('done')
    }
    reader.readAsText(file)
  }, [])

  const reset = useCallback(() => {
    setStatus('idle')
    setFileName(null)
    setReport(null)
    setRejectMessage(null)
  }, [])

  return { status, fileName, report, rejectMessage, validateFile, reset }
}
