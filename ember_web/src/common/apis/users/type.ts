export type CurrentUserResponseData = ApiResponseData<{
  id: number
  username: string
  nickname?: string
  roles: string[]
  permissions?: string[]
  subjectIds?: number[]
  superAdmin?: boolean
}>
