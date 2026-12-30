import type * as Admin from "./type"
import { request } from "@/http/axios"

export function getAdminUsersApi(params: { keyword?: string, page?: number, size?: number }) {
  return request<Admin.AdminPageResponseData>({ url: "admin/users", method: "get", params })
}

export function createAdminUserApi(data: Admin.AdminUserPayload) {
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

export function updateAdminSubjectsApi(id: number, subjectIds: number[]) {
  return request<Admin.AdminUserResponseData>({
    url: `admin/users/${id}/subjects`,
    method: "put",
    data: { subjectIds }
  })
}

export function resetAdminPasswordApi(id: number, password: string) {
  return request<Admin.AdminVoidResponseData>({
    url: `admin/users/${id}/password`,
    method: "put",
    data: { password }
  })
}

export function unlockAdminApi(id: number) {
  return request<Admin.AdminUserResponseData>({
    url: `admin/users/${id}/unlock`,
    method: "post"
  })
}

export function forceLogoutAdminApi(id: number) {
  return request<Admin.AdminVoidResponseData>({
    url: `admin/users/${id}/force-logout`,
    method: "post"
  })
}

export function getRolesApi() {
  return request<Admin.RoleListResponseData>({ url: "admin/roles", method: "get" })
}

export function createRoleApi(data: Admin.RolePayload) {
  return request<Admin.RoleResponseData>({ url: "admin/roles", method: "post", data })
}

export function updateRoleApi(id: number, data: Omit<Admin.RolePayload, "permissionIds">) {
  return request<Admin.RoleResponseData>({ url: `admin/roles/${id}`, method: "put", data })
}

export function updateRoleStatusApi(id: number, status: string) {
  return request<Admin.RoleResponseData>({
    url: `admin/roles/${id}/status`,
    method: "put",
    data: { status }
  })
}

export function deleteRoleApi(id: number) {
  return request<Admin.AdminVoidResponseData>({ url: `admin/roles/${id}`, method: "delete" })
}

export function updateRolePermissionsApi(id: number, permissionIds: number[]) {
  return request<Admin.RoleResponseData>({
    url: `admin/roles/${id}/permissions`,
    method: "put",
    data: { permissionIds }
  })
}

export function getPermissionsApi() {
  return request<Admin.PermissionListResponseData>({ url: "admin/permissions", method: "get" })
}

export function createPermissionApi(data: Admin.PermissionPayload) {
  return request<Admin.PermissionResponseData>({ url: "admin/permissions", method: "post", data })
}

export function updatePermissionApi(id: number, data: Admin.PermissionPayload) {
  return request<Admin.PermissionResponseData>({ url: `admin/permissions/${id}`, method: "put", data })
}

export function updatePermissionStatusApi(id: number, status: string) {
  return request<Admin.PermissionResponseData>({
    url: `admin/permissions/${id}/status`,
    method: "put",
    data: { status }
  })
}

export function deletePermissionApi(id: number) {
  return request<Admin.AdminVoidResponseData>({ url: `admin/permissions/${id}`, method: "delete" })
}
