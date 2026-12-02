import type * as Categories from "./type"
import { request } from "@/http/axios"

/** 查询科目下的分类树 */
export function getCategoryTreeApi(subjectId: number) {
  return request<Categories.CategoryTreeResponseData>({
    url: "categories",
    method: "get",
    params: { subjectId }
  })
}

/** 新增分类 */
export function createCategoryApi(data: Categories.CategoryPayload) {
  return request<Categories.CategoryItemResponseData>({
    url: "categories",
    method: "post",
    data
  })
}

/** 更新分类 */
export function updateCategoryApi(id: number, data: Categories.CategoryPayload) {
  return request<Categories.CategoryItemResponseData>({
    url: `categories/${id}`,
    method: "put",
    data
  })
}

/** 删除分类 */
export function deleteCategoryApi(id: number) {
  return request<Categories.CategoryVoidResponseData>({
    url: `categories/${id}`,
    method: "delete"
  })
}
