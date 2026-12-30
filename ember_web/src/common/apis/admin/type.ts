export interface AdminUser {
  id: number
  username: string
  nickname?: string
  status: "ENABLED" | "DISABLED"
  roles: string[]
  subjectIds?: number[]
  lockedUntil?: string
  lastLoginAt?: string
  createdAt?: string
}

export interface Role {
  id: number
  code: string
  name: string
  description?: string
  status: string
  permissions: Permission[]
}

export interface Permission {
  id: number
  code: string
  name: string
  module: string
  type: string
  description?: string
  sortOrder: number
  status: string
}

export interface AdminUserPayload {
  username: string
  password: string
  nickname?: string
  roleIds: number[]
  subjectIds?: number[]
}

export interface RolePayload {
  code: string
  name: string
  description?: string
  permissionIds?: number[]
}

export interface PermissionPayload {
  code: string
  name: string
  module: string
  type: string
  description?: string
  sortOrder?: number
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
export type PermissionResponseData = ApiResponseData<Permission>
