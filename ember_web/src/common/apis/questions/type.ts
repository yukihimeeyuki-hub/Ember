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

export type QuestionStatus = "DRAFT" | "PENDING" | "PUBLISHED" | "ARCHIVED"

export interface QuestionOption {
  key: string
  content: string
  correct: boolean
  sortOrder: number
}

export interface Question {
  id: number
  subjectId: number
  subjectName: string
  categoryId: number | null
  categoryName: string | null
  type: QuestionType
  stem: string
  options: QuestionOption[]
  answer?: string
  analysis?: string
  difficulty: number
  language: string
  status: QuestionStatus
  createdBy: number
  createdAt?: string
  updatedAt?: string
}

export type QuestionPayload = Omit<Question, "id" | "subjectName" | "categoryName" | "createdBy" | "createdAt" | "updatedAt">

export interface QuestionPage {
  items: Question[]
  total: number
}

export type QuestionListResponseData = ApiResponseData<QuestionPage>
export type QuestionItemResponseData = ApiResponseData<Question>
export type QuestionVoidResponseData = ApiResponseData<null>

export interface ImportRowResult {
  rowNumber: number
  valid: boolean
  errors: string[]
  subject: string
  category: string
  type: string
  stem: string
  status: string
}

export interface ImportResult {
  committed: boolean
  importedCount: number
  invalidCount: number
  rows: ImportRowResult[]
}

export type ImportResultResponseData = ApiResponseData<ImportResult>
