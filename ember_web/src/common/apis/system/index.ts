import { request } from "@/http/axios"

export interface HealthResponseData {
  status: string
  application: string
  version: string
  env: string
  timestamp: string
}

/** 服务端健康检查 */
export function getHealthApi() {
  return request<ApiResponseData<HealthResponseData>>({
    url: "health",
    method: "get"
  })
}
