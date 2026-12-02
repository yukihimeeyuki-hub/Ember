import type * as Admin from "./type"
import { request } from "@/http/axios"

export function getAdminUsersApi(params: { keyword?: string, page?: number, size?: number }) {
  return request<Admin.AdminPageResponseData>({ url: "admin/users", method: "get", params })
}

export function createAdminUserApi(data: {
  username: string
  password: string
  nickname?: string
  roleIds: number[]
}) {
  return request<Admin.AdminUserResponseData>({ url: "admin/users", method: "post", data })
}

export function updateAdminStatusApi(id: number, status: Admin.AdminUser["status"]) {
  return request<Admin.AdminUserResponseData>({
    url: `admin/users/${id}/status`,
    method: "put",
    data: { status }
  })
}

export function updateAdminRolesApi(id: number, roleIds: number[]) {
  return request<Admin.AdminUserResponseData>({
    url: `admin/users/${id}/roles`,
    method: "put",
    data: { roleIds }
  })
}

export function resetAdminPasswordApi(id: number, password: string) {
  return request<Admin.AdminVoidResponseData>({
    url: `admin/users/${id}/password`,
    method: "put",
    data: { password }
  })
}

export function getRolesApi() {
  return request<Admin.RoleListResponseData>({ url: "admin/roles", method: "get" })
}

export function getPermissionsApi() {
  return request<Admin.PermissionListResponseData>({ url: "admin/permissions", method: "get" })
}

export function updateRolePermissionsApi(id: number, permissionIds: number[]) {
  return request<Admin.RoleResponseData>({
    url: `admin/roles/${id}/permissions`,
    method: "put",
    data: { permissionIds }
  })
}
