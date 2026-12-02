export interface AuditLog {
  id: number
  adminId: number
  username: string
  method: string
  path: string
  statusCode: number
  clientIp?: string
  userAgent?: string
  createdAt: string
}

export interface AuditLogPage {
  items: AuditLog[]
  total: number
}

export type AuditLogListResponseData = ApiResponseData<AuditLogPage>
