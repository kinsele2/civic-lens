import { useState, useEffect } from 'react'
import type { ProjectsResponse } from '../types/api'

const API_BASE = 'http://localhost:8080/api'

interface UseCouncilDataResult {
  data: ProjectsResponse | null
  loading: boolean
  error: string | null
}

export function useCouncilData(councilSlug: string | null, categorySlug = 'roads'): UseCouncilDataResult {
  const [data, setData] = useState<ProjectsResponse | null>(null)
  const [loading, setLoading] = useState(false)
  const [error, setError] = useState<string | null>(null)

  useEffect(() => {
    if (!councilSlug) {
      setData(null)
      return
    }

    setLoading(true)
    setError(null)

    fetch(`${API_BASE}/councils/${councilSlug}/categories/${categorySlug}/projects`)
      .then(res => {
        if (!res.ok) throw new Error(`HTTP ${res.status}`)
        return res.json() as Promise<ProjectsResponse>
      })
      .then(json => {
        setData(json)
        setLoading(false)
      })
      .catch(err => {
        setError(err.message)
        setLoading(false)
      })
  }, [councilSlug, categorySlug])

  return { data, loading, error }
}
