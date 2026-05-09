export interface CategorySummaryDto {
  name: string
  slug: string
  actual: number
  budgeted: number
  projectCount: number
  hasBudget: boolean
}

export interface CouncilSummaryResponse {
  council: { name: string; slug: string }
  year: number
  totalActual: number
  totalBudgeted: number
  categories: CategorySummaryDto[]
}

export interface CouncilDto {
  name: string
  slug: string
}

export interface CategoryDto {
  name: string
  slug: string
}

export interface AfsDto {
  year: number
  budgeted: number
  actual: number
}

export interface ProjectDto {
  id: number
  title: string
  source: string
  etendersNoticeId: string
  contractor: string | null
  cpvCodes: string[]
  awardedAmount: number | null
  actualAmount: number | null
  varianceAmount: number | null
  variancePct: number | null
  matchConfidence: number | null
  startDate: string | null
  plannedEndDate: string | null
  actualEndDate: string | null
  status: string
  bidsReceived: number | null
}

export interface ProjectsResponse {
  council: CouncilDto
  category: CategoryDto
  afs: AfsDto | null
  projects: ProjectDto[]
}
