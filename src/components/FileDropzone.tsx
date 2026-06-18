import { useCallback, useRef, useState } from 'react'
import type { DragEvent } from 'react'

interface FileDropzoneProps {
  onFile: (file: File) => void
  rejectMessage: string | null
}

export function FileDropzone({ onFile, rejectMessage }: FileDropzoneProps) {
  const [isDragOver, setIsDragOver] = useState(false)
  const inputRef = useRef<HTMLInputElement>(null)

  const handleDrop = useCallback(
    (event: DragEvent<HTMLDivElement>) => {
      event.preventDefault()
      setIsDragOver(false)
      const file = event.dataTransfer.files[0]
      if (file) onFile(file)
    },
    [onFile],
  )

  const handleBrowseChange = useCallback(
    (event: React.ChangeEvent<HTMLInputElement>) => {
      const file = event.target.files?.[0]
      if (file) onFile(file)
      event.target.value = ''
    },
    [onFile],
  )

  return (
    <div className="dropzone-wrapper">
      <p className="framing-copy">
        This runs a structural check on your workflow file right in your browser — it's not a live test
        against your n8n instance.
      </p>
      <div
        className={`dropzone${isDragOver ? ' dropzone--active' : ''}`}
        onDragOver={(event) => {
          event.preventDefault()
          setIsDragOver(true)
        }}
        onDragLeave={() => setIsDragOver(false)}
        onDrop={handleDrop}
        role="button"
        tabIndex={0}
        onClick={() => inputRef.current?.click()}
        onKeyDown={(event) => {
          if (event.key === 'Enter' || event.key === ' ') inputRef.current?.click()
        }}
      >
        <p>Drag and drop your exported workflow .json file here</p>
        <p className="dropzone-or">or</p>
        <button type="button" onClick={(event) => { event.stopPropagation(); inputRef.current?.click() }}>
          Browse files
        </button>
        <input
          ref={inputRef}
          type="file"
          accept=".json,application/json"
          onChange={handleBrowseChange}
          hidden
        />
      </div>
      {rejectMessage && <p className="reject-message">{rejectMessage}</p>}
    </div>
  )
}
