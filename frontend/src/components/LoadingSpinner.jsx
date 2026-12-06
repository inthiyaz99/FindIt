import { Loader2 } from 'lucide-react'

export default function LoadingSpinner({ label = 'Loading...' }) {
  return (
    <div className="spinner-box" role="status">
      <Loader2 size={22} className="spin" />
      <span>{label}</span>
    </div>
  )
}
