import type * as Audit from "./type"
import { request } from "@/http/axios"

export function getAuditLogsApi(params: {
  keyword?: string
  method?: string
  statusCode?: number
  from?: string
  to?: string
  page?: number
  size?: number
}) {
  return request<Audit.AuditLogListResponseData>({
    url: "audit-logs",
    method: "get",
    params
  })
}
