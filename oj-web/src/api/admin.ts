import { http } from './http'

/** 运维监控接口（论文表 4-7：GET /api/admin/queue；API.md v1.7：cachedAt → queriedAt） */
export function getQueueStatus() {
  return http.get<never, { backlog: number; judgedToday: number; judgeInstances: number; queriedAt?: string }>(
    '/api/admin/queue',
  )
}

/** 题目冗余计数漂移明细（管理端运维：problem.submit_count/accepted_count 与提交明细不一致） */
export interface CounterDriftRow {
  problemId: number
  title: string
  storedSubmit: number
  storedAccepted: number
  actualSubmit: number
  actualAccepted: number
  /** 存值 - 实际；正数表示多算 */
  submitDelta: number
  acceptedDelta: number
}

export interface CounterAuditResult {
  rows: CounterDriftRow[]
  driftCount: number
  totalProblems: number
  applied: boolean
}

/** 只核对不写库 */
export function checkCounters() {
  return http.get<never, CounterAuditResult>('/api/admin/counter-audit')
}

/** 核对并按提交明细重算（幂等，可反复调用） */
export function repairCounters() {
  return http.post<never, CounterAuditResult>('/api/admin/counter-audit', undefined, {
    params: { apply: true },
  })
}
