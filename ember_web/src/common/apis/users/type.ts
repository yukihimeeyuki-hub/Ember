export type CurrentUserResponseData = ApiResponseData<{
  username: string
  nickname?: string
  roles: string[]
  permissions?: string[]
}>
