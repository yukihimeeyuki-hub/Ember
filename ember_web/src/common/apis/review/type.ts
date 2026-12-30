export interface ReviewConfig {
  maxIntervalDays: number
  dailyLimit: number
  initialEase: number
  initialIntervalDays: number
  updatedAt?: string
}

export interface ReviewConfigPayload {
  maxIntervalDays: number
  dailyLimit: number
  initialEase: number
  initialIntervalDays: number
}

export type ReviewConfigResponseData = ApiResponseData<ReviewConfig>
