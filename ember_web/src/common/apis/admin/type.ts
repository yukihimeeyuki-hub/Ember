export interface AdminUser {
  id: number
  username: string
  nickname?: string
  status: "ENABLED" | "DISABLED"
  roles: string[]
  createdAt?: string
}

export interface Role {
  id: number
  code: string
  name: string
  status: string
  permissions: Permission[]
}

export interface Permission {
  id: number
  code: string
  name: string
  module: string
  type: string
}

export interface AdminPage {
  items: AdminUser[]
  total: number
}

export type AdminPageResponseData = ApiResponseData<AdminPage>
export type AdminUserResponseData = ApiResponseData<AdminUser>
export type AdminVoidResponseData = ApiResponseData<null>
export type RoleListResponseData = ApiResponseData<Role[]>
export type PermissionListResponseData = ApiResponseData<Permission[]>
export type RoleResponseData = ApiResponseData<Role>
