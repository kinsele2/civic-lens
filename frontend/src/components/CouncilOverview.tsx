import type { CouncilSummaryResponse, CategorySummaryDto } from '../types/api'
import { VariancePills } from './VariancePills'

interface CouncilOverviewProps {
  data: CouncilSummaryResponse | null
  loading: boolean
  error: string | null
  onClose: () => void
  onCategorySelect: (slug: string) => void
}

function formatEuro(amount: number | null): string {
  if (amount === null) return '—'
  if (amount >= 1_000_000) return `€${(amount / 1_000_000).toFixed(1)}M`
  if (amount >= 1_000) return `€${(amount / 1_000).toFixed(0)}K`
  return `€${amount.toFixed(0)}`
}

function SpendBar({ budgeted, actual, hasBudget }: { budgeted: number; actual: number; hasBudget: boolean }) {
  const max = Math.max(budgeted, actual, 1)
  const isOver = actual > budgeted * 1.02
  return (
    <div className="mt-1">
      {hasBudget && (
        <div className="relative h-1 rounded-full mb-0.5" style={{ background: '#2a2a3a' }}>
          <div className="absolute h-full rounded-full" style={{ width: `${(budgeted / max) * 100}%`, background: '#2a4a6a' }} />
        </div>
      )}
      <div className="relative h-1 rounded-full" style={{ background: '#2a2a3a' }}>
        <div className="absolute h-full rounded-full"
          style={{ width: `${hasBudget ? (actual / max) * 100 : 100}%`, background: isOver && hasBudget ? '#ff5857' : '#34c27a' }} />
      </div>
    </div>
  )
}

function CategoryRow({ cat, onClick }: { cat: CategorySummaryDto; onClick: () => void }) {
  return (
    <button
      onClick={onClick}
      className="w-full text-left p-3 rounded-lg mb-2 transition-colors hover:opacity-80"
      style={{ background: '#1e1e2e', border: '1px solid #2a2a3a' }}
    >
      <div className="flex items-center justify-between mb-1">
        <span className="text-sm font-medium text-white">{cat.name}</span>
        <div className="flex items-center gap-2">
          {cat.projectCount > 0 && (
            <span className="text-[10px] px-1.5 py-0.5 rounded"
              style={{ background: '#4a9eff22', color: '#4a9eff' }}>
              {cat.projectCount} project{cat.projectCount !== 1 ? 's' : ''}
            </span>
          )}
          <span className="text-sm font-semibold" style={{ color: '#4a9eff' }}>
            {formatEuro(cat.actual)}
          </span>
        </div>
      </div>
      <SpendBar budgeted={cat.budgeted} actual={cat.actual} hasBudget={cat.hasBudget} />
    </button>
  )
}

export function CouncilOverview({ data, loading, error, onClose, onCategorySelect }: CouncilOverviewProps) {
  const anyHasBudget = data?.categories.some(c => c.hasBudget) ?? false

  const varianceCounts = data?.categories.reduce(
    (acc, c) => {
      if (!c.hasBudget) return acc
      const pct = ((c.actual - c.budgeted) / c.budgeted) * 100
      if (pct > 2) acc.over++
      else if (pct < -2) acc.under++
      else acc.on++
      return acc
    },
    { over: 0, on: 0, under: 0 }
  )

  return (
    <div
      className="absolute top-0 right-0 h-full flex flex-col z-10"
      style={{ width: 340, background: '#13131a', borderLeft: '1px solid #2a2a3a' }}
    >
      <div className="p-4" style={{ borderBottom: '1px solid #2a2a3a' }}>
        <button onClick={onClose} className="text-xs text-gray-400 hover:text-white transition-colors mb-2">
          ← Back
        </button>

        {data && (
          <>
            <h2 className="text-white font-semibold text-base">{data.council.name}</h2>
            <div className="flex items-baseline gap-2 mt-1">
              <span className="text-xs text-gray-500">AFS {data.year} · Total spend</span>
              <span className="text-sm font-semibold" style={{ color: '#4a9eff' }}>
                {formatEuro(data.totalActual)}
              </span>
            </div>
            {anyHasBudget && varianceCounts && (
              <VariancePills over={varianceCounts.over} on={varianceCounts.on} under={varianceCounts.under} />
            )}
          </>
        )}
      </div>

      <div className="flex-1 overflow-y-auto p-4">
        {loading && <div className="text-center text-gray-400 text-sm mt-8">Loading...</div>}
        {error && <div className="text-center text-sm mt-8" style={{ color: '#ff5857' }}>Failed to load: {error}</div>}
        {data && !loading && (
          <>
            <div className="text-xs text-gray-500 uppercase tracking-wide mb-3">
              {data.categories.length} categor{data.categories.length !== 1 ? 'ies' : 'y'}
            </div>
            {data.categories.map(cat => (
              <CategoryRow key={cat.slug} cat={cat} onClick={() => onCategorySelect(cat.slug)} />
            ))}
          </>
        )}
      </div>
    </div>
  )
}
