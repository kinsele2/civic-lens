import type { ProjectsResponse, ProjectDto } from '../types/api'

interface DetailPanelProps {
  data: ProjectsResponse | null
  loading: boolean
  error: string | null
  onClose: () => void
}

function formatEuro(amount: number | null): string {
  if (amount === null) return '—'
  if (amount >= 1_000_000) return `€${(amount / 1_000_000).toFixed(1)}M`
  if (amount >= 1_000) return `€${(amount / 1_000).toFixed(0)}K`
  return `€${amount.toFixed(0)}`
}

function VarianceBadge({ pct }: { pct: number | null }) {
  if (pct === null) return null
  const isOver = pct > 2
  const isUnder = pct < -2
  const colour = isOver ? '#ff5857' : isUnder ? '#34c27a' : '#f5a623'
  const label = pct > 0 ? `+${pct.toFixed(1)}%` : `${pct.toFixed(1)}%`
  return (
    <span
      className="text-xs font-semibold px-2 py-0.5 rounded-full"
      style={{ background: `${colour}22`, color: colour, border: `1px solid ${colour}44` }}
    >
      {label}
    </span>
  )
}

function SourceBadge({ source }: { source: string }) {
  return (
    <span className="text-[10px] font-bold px-1.5 py-0.5 rounded uppercase tracking-wide"
      style={{ background: '#4a9eff22', color: '#4a9eff', border: '1px solid #4a9eff33' }}>
      {source}
    </span>
  )
}

function ProjectCard({ project }: { project: ProjectDto }) {
  return (
    <div className="p-3 rounded-lg mb-2" style={{ background: '#1e1e2e', border: '1px solid #2a2a3a' }}>
      <div className="flex items-start justify-between gap-2 mb-1">
        <div className="text-sm font-medium text-white leading-snug flex-1">{project.title}</div>
        <SourceBadge source={project.source} />
      </div>

      {project.contractor && (
        <div className="text-xs text-gray-400 mb-2">{project.contractor}</div>
      )}

      <div className="flex items-center gap-3 mt-2">
        <div>
          <div className="text-[10px] text-gray-500 uppercase tracking-wide">Awarded</div>
          <div className="text-sm font-semibold" style={{ color: '#4a9eff' }}>
            {formatEuro(project.awardedAmount)}
          </div>
        </div>

        {project.actualAmount !== null && (
          <div>
            <div className="text-[10px] text-gray-500 uppercase tracking-wide">Actual</div>
            <div className="text-sm font-semibold text-white">
              {formatEuro(project.actualAmount)}
            </div>
          </div>
        )}

        {project.variancePct !== null && (
          <div className="ml-auto">
            <VarianceBadge pct={project.variancePct} />
          </div>
        )}
      </div>

      {(project.startDate || project.plannedEndDate) && (
        <div className="flex gap-3 mt-2">
          {project.startDate && (
            <div className="text-[10px] text-gray-500">
              Start: <span className="text-gray-300">{project.startDate}</span>
            </div>
          )}
          {project.plannedEndDate && (
            <div className="text-[10px] text-gray-500">
              Planned end: <span className="text-gray-300">{project.plannedEndDate}</span>
            </div>
          )}
        </div>
      )}
    </div>
  )
}

function AfsBar({ budgeted, actual }: { budgeted: number, actual: number }) {
  // When budgeted === actual the budget figure is a placeholder (Note 16 not yet parsed)
  const hasBudget = Math.abs(budgeted - actual) > 1
  const max = Math.max(budgeted, actual)
  const budgetedPct = (budgeted / max) * 100
  const actualPct = (actual / max) * 100
  const isOver = actual > budgeted * 1.02

  return (
    <div className="mt-3">
      <div className="flex justify-between text-xs text-gray-400 mb-1">
        {hasBudget ? (
          <>
            <span>Budget: {formatEuro(budgeted)}</span>
            <span>Actual: {formatEuro(actual)}</span>
          </>
        ) : (
          <>
            <span>Gross expenditure: {formatEuro(actual)}</span>
            <span className="text-gray-600 italic">Budget: pending</span>
          </>
        )}
      </div>
      {hasBudget && (
        <div className="relative h-1.5 rounded-full mb-1" style={{ background: '#2a2a3a' }}>
          <div className="absolute h-full rounded-full" style={{ width: `${budgetedPct}%`, background: '#2a4a6a' }} />
        </div>
      )}
      <div className="relative h-1.5 rounded-full" style={{ background: '#2a2a3a' }}>
        <div className="absolute h-full rounded-full"
          style={{ width: `${hasBudget ? actualPct : 100}%`, background: isOver && hasBudget ? '#ff5857' : '#34c27a' }} />
      </div>
    </div>
  )
}

export function DetailPanel({ data, loading, error, onClose }: DetailPanelProps) {
  const afs = data?.afs

  return (
    <div
      className="absolute top-0 right-0 h-full flex flex-col z-10"
      style={{ width: 340, background: '#13131a', borderLeft: '1px solid #2a2a3a' }}
    >
      {/* Header */}
      <div className="p-4" style={{ borderBottom: '1px solid #2a2a3a' }}>
        <div className="flex items-center justify-between mb-1">
          <button
            onClick={onClose}
            className="text-xs text-gray-400 hover:text-white transition-colors"
            aria-label="Close panel"
          >
            ← Back
          </button>
        </div>

        {data && (
          <>
            <h2 className="text-white font-semibold text-base">{data.council.name}</h2>
            <p className="text-xs text-gray-400 mt-0.5 capitalize">{data.category.name}</p>

            {afs && (
              <>
                <div className="flex items-center gap-2 mt-2 mb-1">
                  <span className="text-xs font-medium" style={{ color: '#4a9eff' }}>
                    AFS {afs.year}
                  </span>
                  <span className="text-xs text-gray-500">Annual Financial Statement</span>
                </div>
                <AfsBar budgeted={afs.budgeted} actual={afs.actual} />
                {Math.abs(afs.actual - afs.budgeted) > 1 && (
                  <div className="mt-1">
                    <VarianceBadge pct={((afs.actual - afs.budgeted) / afs.budgeted) * 100} />
                  </div>
                )}
              </>
            )}
          </>
        )}
      </div>

      {/* Project list */}
      <div className="flex-1 overflow-y-auto p-4">
        {loading && (
          <div className="text-center text-gray-400 text-sm mt-8">Loading projects...</div>
        )}

        {error && (
          <div className="text-center text-sm mt-8" style={{ color: '#ff5857' }}>
            Failed to load: {error}
          </div>
        )}

        {data && !loading && (
          <>
            <div className="text-xs text-gray-500 uppercase tracking-wide mb-3">
              {data.projects.length} project{data.projects.length !== 1 ? 's' : ''}
            </div>

            {data.projects.length === 0 ? (
              <div className="text-center text-gray-400 text-sm mt-8">
                No contracts found
              </div>
            ) : (
              data.projects.map(project => (
                <ProjectCard key={project.id} project={project} />
              ))
            )}
          </>
        )}
      </div>
    </div>
  )
}
