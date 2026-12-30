import type * as Review from "./type"
import { request } from "@/http/axios"

/** 获取 SRS 复习参数 */
export function getReviewConfigApi() {
  return request<Review.ReviewConfigResponseData>({ url: "admin/review-config", method: "get" })
}

/** 更新 SRS 复习参数 */
export function updateReviewConfigApi(data: Review.ReviewConfigPayload) {
  return request<Review.ReviewConfigResponseData>({ url: "admin/review-config", method: "put", data })
}
