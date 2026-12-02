import type * as Subjects from "./type"
import { request } from "@/http/axios"

/** 分页查询科目 */
export function getSubjectListApi(params: { keyword?: string, page?: number, size?: number }) {
  return request<Subjects.SubjectListResponseData>({
    url: "subjects",
    method: "get",
    params
  })
}

/** 新增科目 */
export function createSubjectApi(data: Subjects.SubjectPayload) {
  return request<Subjects.SubjectItemResponseData>({
    url: "subjects",
    method: "post",
    data
  })
}

/** 更新科目 */
export function updateSubjectApi(id: number, data: Subjects.SubjectPayload) {
  return request<Subjects.SubjectItemResponseData>({
    url: `subjects/${id}`,
    method: "put",
    data
  })
}

/** 删除科目 */
export function deleteSubjectApi(id: number) {
  return request<Subjects.SubjectVoidResponseData>({
    url: `subjects/${id}`,
    method: "delete"
  })
}
