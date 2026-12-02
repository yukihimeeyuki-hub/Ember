<script lang="ts" setup>
import type { StatsOverview } from "@@/apis/stats"
import { getStatsOverviewApi } from "@@/apis/stats"

const loading = ref(false)
const stats = ref<StatsOverview | null>(null)

const typeLabels: Record<string, string> = {
  SINGLE: "单选题",
  MULTIPLE: "多选题",
  FILL_SINGLE: "单空填空",
  FILL_MULTI: "多空填空",
  JUDGE_SINGLE: "判断题",
  JUDGE_MULTI: "多项判断",
  SHORT_ANSWER: "简答题",
  VOCAB: "词汇题",
  TRANSLATION: "翻译题"
}

const stateLabels: Record<string, string> = {
  NEW: "新题",
  LEARNING: "学习中",
  MATURE: "成熟",
  CRITICAL: "濒危"
}

const summaryCards = computed(() => {
  if (!stats.value) return []
  return [
    { label: "科目数", value: stats.value.subjectCount },
    { label: "题目总数", value: stats.value.questionCount },
    { label: "已发布", value: stats.value.publishedQuestionCount },
    { label: "草稿", value: stats.value.draftQuestionCount },
    { label: "学生数", value: stats.value.studentCount },
    { label: "答题次数", value: stats.value.answerCount }
  ]
})

const correctRatePercent = computed(() => Math.round((stats.value?.correctRate ?? 0) * 1000) / 10)

const typeRows = computed(() => {
  if (!stats.value) return []
  const total = Math.max(1, stats.value.questionCount)
  return Object.entries(stats.value.questionTypeDistribution)
    .map(([type, count]) => ({
      type: typeLabels[type] ?? type,
      count,
      percent: Math.round((count / total) * 1000) / 10
    }))
    .filter(row => row.count > 0)
})

const stateRows = computed(() => {
  if (!stats.value) return []
  const total = Math.max(1, stats.value.reviewTotal)
  return Object.entries(stats.value.reviewStateDistribution).map(([state, count]) => ({
    state: stateLabels[state] ?? state,
    count,
    percent: Math.round((count / total) * 1000) / 10
  }))
})

async function fetchStats() {
  loading.value = true
  try {
    const { data } = await getStatsOverviewApi()
    stats.value = data
  } finally {
    loading.value = false
  }
}

onMounted(fetchStats)
</script>

<template>
  <div v-loading="loading" class="analytics-container">
    <el-row :gutter="16">
      <el-col v-for="card in summaryCards" :key="card.label" :xs="12" :sm="8" :lg="4">
        <el-card shadow="never" class="stat-card">
          <el-statistic :title="card.label" :value="card.value" />
        </el-card>
      </el-col>
    </el-row>

    <el-row :gutter="16" class="section">
      <el-col :xs="24" :lg="12">
        <el-card shadow="never" header="答题正确率">
          <div class="center">
            <el-progress
              type="dashboard"
              :percentage="correctRatePercent"
              :color="correctRatePercent >= 60 ? '#67c23a' : '#e6a23c'"
            />
          </div>
          <div class="hint">
            共 {{ stats?.answerCount ?? 0 }} 次作答，答对 {{ stats?.correctAnswerCount ?? 0 }} 次，
            活跃学生 {{ stats?.activeStudentCount ?? 0 }} 人
          </div>
        </el-card>
      </el-col>
      <el-col :xs="24" :lg="12">
        <el-card shadow="never" header="复习计划">
          <el-row :gutter="12">
            <el-col :span="12">
              <el-statistic title="复习计划总数" :value="stats?.reviewTotal ?? 0" />
            </el-col>
            <el-col :span="12">
              <el-statistic title="今日到期" :value="stats?.reviewDue ?? 0" />
            </el-col>
          </el-row>
          <el-divider />
          <div v-for="row in stateRows" :key="row.state" class="progress-row">
            <span class="progress-label">{{ row.state }}</span>
            <el-progress :percentage="row.percent" :show-text="false" class="progress-bar" />
            <span class="progress-value">{{ row.count }}</span>
          </div>
        </el-card>
      </el-col>
    </el-row>

    <el-row :gutter="16" class="section">
      <el-col :xs="24" :lg="10">
        <el-card shadow="never" header="题型分布">
          <el-empty v-if="typeRows.length === 0" description="暂无题目数据" />
          <div v-for="row in typeRows" :key="row.type" class="progress-row">
            <span class="progress-label">{{ row.type }}</span>
            <el-progress :percentage="row.percent" :show-text="false" class="progress-bar" />
            <span class="progress-value">{{ row.count }}</span>
          </div>
        </el-card>
      </el-col>
      <el-col :xs="24" :lg="14">
        <el-card shadow="never" header="高频作答题目">
          <el-table :data="stats?.topQuestions ?? []" size="small" border>
            <el-table-column prop="stem" label="题干" min-width="220" show-overflow-tooltip />
            <el-table-column prop="answerCount" label="作答次数" width="100" align="center" />
            <el-table-column prop="correctCount" label="答对" width="80" align="center" />
            <el-table-column label="正确率" width="110" align="center">
              <template #default="{ row }">
                {{ Math.round(row.correctRate * 1000) / 10 }}%
              </template>
            </el-table-column>
            <template #empty>
              <el-empty description="暂无作答记录" />
            </template>
          </el-table>
        </el-card>
      </el-col>
    </el-row>
  </div>
</template>

<style lang="scss" scoped>
.analytics-container {
  .stat-card {
    margin-bottom: 12px;
  }
  .section {
    margin-top: 4px;
  }
  .center {
    display: flex;
    justify-content: center;
  }
  .hint {
    margin-top: 12px;
    color: var(--el-text-color-secondary);
    font-size: 13px;
    text-align: center;
  }
  .progress-row {
    display: flex;
    align-items: center;
    gap: 12px;
    margin-bottom: 10px;
  }
  .progress-label {
    width: 84px;
    color: var(--el-text-color-regular);
    font-size: 13px;
  }
  .progress-bar {
    flex: 1;
  }
  .progress-value {
    width: 48px;
    text-align: right;
    color: var(--el-text-color-secondary);
    font-size: 13px;
  }
}
</style>
