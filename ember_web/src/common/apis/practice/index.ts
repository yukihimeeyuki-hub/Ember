import { request } from "@/http/axios"

export type QuestionType =
  | "SINGLE"
  | "MULTIPLE"
  | "FILL_SINGLE"
  | "FILL_MULTI"
  | "JUDGE_SINGLE"
  | "JUDGE_MULTI"
  | "SHORT_ANSWER"
  | "VOCAB"
  | "TRANSLATION"

export interface PaperOption {
  key: string
  content: string
}

export interface PaperQuestion {
  questionId: number
  subjectId: number
  categoryId: number | null
  type: QuestionType
  stem: string
  difficulty: number
  language: string
  options: PaperOption[]
}

export interface Paper {
  subjectId: number
  categoryId: number | null
  requested: number
  actual: number
  questions: PaperQuestion[]
}

export interface GradeResult {
  questionId: number
  correct: boolean
  score: number
  judgedBy: string
  expectedAnswer?: string
  matched: string[]
  missed: string[]
  note?: string
}

export function generatePaperApi(data: {
  subjectId: number
  categoryId?: number | null
  types?: QuestionType[]
  minDifficulty?: number
  maxDifficulty?: number
  count?: number
  shuffleOptions?: boolean
}) {
  return request<ApiResponseData<Paper>>({
    url: "papers/generate",
    method: "post",
    data
  })
}

export function gradeQuestionApi(questionId: number, answers: string[]) {
  return request<ApiResponseData<GradeResult>>({
    url: `questions/${questionId}/grade`,
    method: "post",
    data: { answers }
  })
}
