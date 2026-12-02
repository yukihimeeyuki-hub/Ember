export interface Category {
  id: number
  subjectId: number
  parentId: number | null
  name: string
  level: number
  sortOrder: number
  description?: string
  children: Category[]
}

export interface CategoryPayload {
  subjectId: number
  parentId: number | null
  name: string
  sortOrder: number
  description?: string
}

export type CategoryTreeResponseData = ApiResponseData<Category[]>
export type CategoryItemResponseData = ApiResponseData<Category>
export type CategoryVoidResponseData = ApiResponseData<null>
