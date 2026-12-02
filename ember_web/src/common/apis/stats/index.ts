import { request } from "@/http/axios"

export interface TopQuestion {
  questionId: number
  stem: string
  answerCount: number
  correctCount: number
  correctRate: number
}

export interface StatsOverview {
  subjectCount: number
  questionCount: number
  publishedQuestionCount: number
  draftQuestionCount: number
  studentCount: number
  answerCount: number
  correctAnswerCount: number
  correctRate: number
  activeStudentCount: number
  reviewTotal: number
  reviewDue: number
  questionTypeDistribution: Record<string, number>
  reviewStateDistribution: Record<string, number>
  topQuestions: TopQuestion[]
}

export function getStatsOverviewApi() {
  return request<ApiResponseData<StatsOverview>>({
    url: "stats/overview",
    method: "get"
  })
}
