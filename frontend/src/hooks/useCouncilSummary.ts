import { useState, useEffect } from 'react'
import type { CouncilSummaryResponse } from '../types/api'

const API_BASE = 'http://localhost:8080/api'

interface Result {
  data: CouncilSummaryResponse | null
  loading: boolean
  error: string | null
}

export function useCouncilSummary(councilSlug: string | null): Result {
  const [data, setData] = useState<CouncilSummaryResponse | null>(null)
  const [loading, setLoading] = useState(false)
  const [error, setError] = useState<string | null>(null)

  useEffect(() => {
    if (!councilSlug) {
      setData(null)
      return
    }

    setLoading(true)
    setError(null)

    fetch(`${API_BASE}/councils/${councilSlug}/summary`)
      .then(res => {
        if (!res.ok) throw new Error(`HTTP ${res.status}`)
        return res.json() as Promise<CouncilSummaryResponse>
      })
      .then(json => {
        setData(json)
        setLoading(false)
      })
      .catch(err => {
        setError(err.message)
        setLoading(false)
      })
  }, [councilSlug])

  return { data, loading, error }
}
