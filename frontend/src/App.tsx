import { useState, useCallback } from 'react'
import { MapView } from './components/MapView'
import { CouncilOverview } from './components/CouncilOverview'
import { ProjectList } from './components/ProjectList'
import { useCouncilSummary } from './hooks/useCouncilSummary'
import { useCouncilData } from './hooks/useCouncilData'
import './index.css'

export default function App() {
  const [selectedCouncil, setSelectedCouncil] = useState<string | null>(null)
  const [selectedCategory, setSelectedCategory] = useState<string | null>(null)

  const summary = useCouncilSummary(selectedCouncil)
  const projects = useCouncilData(
    selectedCategory ? selectedCouncil : null,
    selectedCategory ?? undefined
  )

  const handleCouncilSelect = useCallback((slug: string | null) => {
    setSelectedCouncil(slug)
    setSelectedCategory(null)
  }, [])

  const handleCategorySelect = useCallback((slug: string) => {
    setSelectedCategory(slug)
  }, [])

  const handleBack = useCallback(() => {
    setSelectedCategory(null)
  }, [])

  const handleClose = useCallback(() => {
    setSelectedCouncil(null)
    setSelectedCategory(null)
  }, [])

  return (
    <div className="relative w-full h-screen" style={{ background: '#0a0a0f' }}>
      <MapView onCouncilSelect={handleCouncilSelect} selectedCouncil={selectedCouncil} />

      {selectedCouncil && !selectedCategory && (
        <CouncilOverview
          data={summary.data}
          loading={summary.loading}
          error={summary.error}
          onClose={handleClose}
          onCategorySelect={handleCategorySelect}
        />
      )}

      {selectedCouncil && selectedCategory && (
        <ProjectList
          data={projects.data}
          loading={projects.loading}
          error={projects.error}
          onBack={handleBack}
        />
      )}
    </div>
  )
}
