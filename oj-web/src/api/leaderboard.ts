import { http } from './http'

/** 排行榜接口（论文表 4-7：GET /api/leaderboard 公开） */
export interface LeaderboardItem {
  userId: number
  username?: string
  /** 头像相对路径（API.md v1.8），null=未设置 */
  avatar?: string | null
  acCount: number
  rank: number
  /** 总提交次数 */
  totalSubmit?: number
  /** AC 提交次数 */
  acceptedSubmit?: number
  /** 通过率百分比（0-100，一位小数） */
  acceptRate?: number
  /** 最后一次提交时间 */
  lastSubmitAt?: string
}

export interface LeaderboardSummary {
  solverCount: number
  maxAcCount: number
  totalSubmit: number
  overallAcceptRate: number
}

export function getLeaderboard(params: { page: number; size: number }) {
  return http.get<never, { total: number; items: LeaderboardItem[]; summary?: LeaderboardSummary }>(
    '/api/leaderboard',
    { params },
  )
}

/**
 * 全站活跃度（首页热力图）。
 *
 * 返回形状与个人趋势 {@code /api/submissions/trend} 完全一致，因此可以直接喂给
 * {@code utils/heatmap.ts} 的 {@code buildHeatmapGrid}。挂 `/api/leaderboard`
 * 是因为它在 SecurityConfig 里匿名可读——未登录访客也该看到平台有没有人在做题。
 */
export function getSiteActivity(days = 182) {
  return http.get<never, { date: string; total: number; accepted: number }[]>(
    `/api/leaderboard/activity?days=${days}`,
  )
}
