interface ValidatingViewProps {
  fileName: string
}

export function ValidatingView({ fileName }: ValidatingViewProps) {
  return (
    <div className="validating-view">
      <div className="spinner" aria-hidden="true" />
      <p>Checking "{fileName}"...</p>
    </div>
  )
}
