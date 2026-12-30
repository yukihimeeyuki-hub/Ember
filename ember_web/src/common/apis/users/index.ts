import type * as Users from "./type"
import { request } from "@/http/axios"

/** 获取当前登录用户详情 */
export function getCurrentUserApi() {
  return request<Users.CurrentUserResponseData>({
    url: "auth/me",
    method: "get"
  })
}

/** 修改当前登录管理员密码 */
export function changePasswordApi(data: { oldPassword: string, newPassword: string }) {
  return request<ApiResponseData<{ token: string }>>({
    url: "auth/password",
    method: "put",
    data
  })
}
