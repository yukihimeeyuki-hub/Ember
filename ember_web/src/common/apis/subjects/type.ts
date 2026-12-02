export interface Subject {
  id: number
  /** 科目名称 */
  name: string
  /** 语言标签，例如 zh-CN / en-US / ja-JP */
  language: string
  /** ENABLED / DISABLED */
  status: string
  /** 排序值，越小越靠前 */
  sortOrder: number
  /** 科目描述 */
  description?: string
  createdAt?: string
  updatedAt?: string
}

export interface SubjectPayload {
  name: string
  language: string
  status: string
  sortOrder: number
  description?: string
}

export interface SubjectPage {
  items: Subject[]
  total: number
}

export type SubjectListResponseData = ApiResponseData<SubjectPage>
export type SubjectItemResponseData = ApiResponseData<Subject>
export type SubjectVoidResponseData = ApiResponseData<null>
