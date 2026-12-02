import type * as Questions from "./type"
import { request } from "@/http/axios"

export function getQuestionListApi(params: {
  keyword?: string
  subjectId?: number
  categoryId?: number
  type?: Questions.QuestionType
  status?: Questions.QuestionStatus
  page?: number
  size?: number
}) {
  return request<Questions.QuestionListResponseData>({
    url: "questions",
    method: "get",
    params
  })
}

export function createQuestionApi(data: Questions.QuestionPayload) {
  return request<Questions.QuestionItemResponseData>({
    url: "questions",
    method: "post",
    data
  })
}

export function updateQuestionApi(id: number, data: Questions.QuestionPayload) {
  return request<Questions.QuestionItemResponseData>({
    url: `questions/${id}`,
    method: "put",
    data
  })
}

export function deleteQuestionApi(id: number) {
  return request<Questions.QuestionVoidResponseData>({
    url: `questions/${id}`,
    method: "delete"
  })
}

/** 预览批量导入结果（不写入） */
export function previewQuestionImportApi(file: File) {
  return request<Questions.ImportResultResponseData>({
    url: "questions/import/preview",
    method: "post",
    data: toFormData(file),
    timeout: 60000
  })
}

/** 提交批量导入（全部校验通过才写入） */
export function commitQuestionImportApi(file: File) {
  return request<Questions.ImportResultResponseData>({
    url: "questions/import",
    method: "post",
    data: toFormData(file),
    timeout: 120000
  })
}

/** 下载导入模板 */
export function downloadQuestionImportTemplateApi(format: "xlsx" | "csv") {
  return request<Blob>({
    url: "questions/import/template",
    method: "get",
    params: { format },
    responseType: "blob",
    timeout: 60000
  })
}

function toFormData(file: File) {
  const formData = new FormData()
  formData.append("file", file)
  return formData
}
