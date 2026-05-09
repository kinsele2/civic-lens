interface VariancePillsProps {
  over: number
  on: number
  under: number
}

export function VariancePills({ over, on, under }: VariancePillsProps) {
  if (over + on + under === 0) return null
  return (
    <div className="flex gap-1.5 mt-2">
      {over > 0 && <Pill label={`${over} over`} colour="#ff5857" />}
      {on > 0 && <Pill label={`${on} on`} colour="#f5a623" />}
      {under > 0 && <Pill label={`${under} under`} colour="#34c27a" />}
    </div>
  )
}

function Pill({ label, colour }: { label: string; colour: string }) {
  return (
    <span className="text-[10px] font-semibold px-1.5 py-0.5 rounded-full"
      style={{ background: `${colour}22`, color: colour, border: `1px solid ${colour}44` }}>
      {label}
    </span>
  )
}
