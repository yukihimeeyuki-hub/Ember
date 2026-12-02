<script lang="ts" setup>
import type { GradeResult, Paper, PaperQuestion } from "@@/apis/practice"
import type { Subject } from "@@/apis/subjects/type"
import { generatePaperApi, gradeQuestionApi } from "@@/apis/practice"
import { getSubjectListApi } from "@@/apis/subjects"
import { ElMessage } from "element-plus"

const subjects = ref<Subject[]>([])
const subjectId = ref<number>()
const count = ref(5)
const minDifficulty = ref(1)
const maxDifficulty = ref(5)
const loading = ref(false)
const paper = ref<Paper | null>(null)
const answers = reactive<Record<number, string[]>>({})
const results = reactive<Record<number, GradeResult>>({})
const submitted = ref(false)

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

const choiceTypes = ["SINGLE", "JUDGE_SINGLE"]
const multiChoiceTypes = ["MULTIPLE", "JUDGE_MULTI"]

async function fetchSubjects() {
  const { data } = await getSubjectListApi({ page: 1, size: 100 })
  subjects.value = data.items
  if (!subjectId.value && data.items.length > 0) subjectId.value = data.items[0].id
}

async function generate() {
  if (!subjectId.value) {
    ElMessage.warning("请先选择科目")
    return
  }
  loading.value = true
  try {
    const { data } = await generatePaperApi({
      subjectId: subjectId.value,
      count: count.value,
      minDifficulty: minDifficulty.value,
      maxDifficulty: maxDifficulty.value
    })
    paper.value = data
    submitted.value = false
    Object.keys(answers).forEach(key => delete answers[Number(key)])
    Object.keys(results).forEach(key => delete results[Number(key)])
    data.questions.forEach(question => {
      answers[question.questionId] = []
    })
    if (data.actual < data.requested) {
      ElMessage.info(`符合条件的已发布题目仅 ${data.actual} 道`)
    }
  } finally {
    loading.value = false
  }
}

function answerText(question: PaperQuestion) {
  return (answers[question.questionId] ?? []).join("\n")
}

function setAnswerText(question: PaperQuestion, value: string) {
  answers[question.questionId] = value.split("\n")
}

async function submit() {
  if (!paper.value) return
  loading.value = true
  try {
    for (const question of paper.value.questions) {
      const payload = answers[question.questionId] ?? []
      const { data } = await gradeQuestionApi(question.questionId, payload)
      results[question.questionId] = data
    }
    submitted.value = true
    const correct = Object.values(results).filter(result => result.correct).length
    ElMessage.success(`已完成判题：答对 ${correct} / ${paper.value.questions.length}`)
  } finally {
    loading.value = false
  }
}

function resultTagType(result: GradeResult) {
  if (result.judgedBy === "PENDING_LLM") return "warning"
  return result.correct ? "success" : "danger"
}

onMounted(fetchSubjects)
</script>

<template>
  <div class="practice-container">
    <el-card shadow="never" header="随机组卷预览">
      <div class="toolbar">
        <el-select v-model="subjectId" placeholder="选择科目" class="subject-select">
          <el-option v-for="subject in subjects" :key="subject.id" :label="subject.name" :value="subject.id" />
        </el-select>
        <el-input-number v-model="count" :min="1" :max="50" />
        <span class="difficulty-label">难度</span>
        <el-input-number v-model="minDifficulty" :min="1" :max="5" />
        <span>-</span>
        <el-input-number v-model="maxDifficulty" :min="1" :max="5" />
        <el-button type="primary" :loading="loading" @click="generate">
          生成练习
        </el-button>
        <el-button v-if="paper && paper.questions.length > 0" :loading="loading" @click="submit">
          提交判题
        </el-button>
      </div>
      <el-alert
        type="info"
        :closable="false"
        show-icon
        title="仅从已发布题目中抽取，题目与选项顺序均随机，接口不返回正确答案标记"
      />
    </el-card>

    <el-card v-if="paper && paper.questions.length > 0" shadow="never" class="paper-card">
      <div v-for="(question, index) in paper.questions" :key="question.questionId" class="question-item">
        <div class="question-header">
          <span class="index">{{ index + 1 }}.</span>
          <el-tag size="small">
            {{ typeLabels[question.type] ?? question.type }}
          </el-tag>
          <el-tag size="small" type="info">
            难度 {{ question.difficulty }}
          </el-tag>
          <el-tag v-if="results[question.questionId]" size="small" :type="resultTagType(results[question.questionId])">
            {{ results[question.questionId].judgedBy === "PENDING_LLM"
              ? "待评分"
              : results[question.questionId].correct ? "正确" : "错误" }}
          </el-tag>
        </div>
        <div class="stem" v-html="question.stem" />

        <el-radio-group
          v-if="choiceTypes.includes(question.type)"
          v-model="answers[question.questionId][0]"
          :disabled="submitted"
          class="answer-group"
        >
          <el-radio v-for="option in question.options" :key="option.key" :value="option.key" class="option">
            {{ option.key }}. {{ option.content }}
          </el-radio>
        </el-radio-group>

        <el-checkbox-group
          v-else-if="multiChoiceTypes.includes(question.type)"
          v-model="answers[question.questionId]"
          :disabled="submitted"
          class="answer-group"
        >
          <el-checkbox v-for="option in question.options" :key="option.key" :value="option.key" class="option">
            {{ option.key }}. {{ option.content }}
          </el-checkbox>
        </el-checkbox-group>

        <el-input
          v-else
          :model-value="answerText(question)"
          type="textarea"
          :rows="2"
          :disabled="submitted"
          placeholder="多空答案或关键词请每行一个"
          @update:model-value="value => setAnswerText(question, value)"
        />

        <div v-if="results[question.questionId]" class="result">
          <span>得分：{{ results[question.questionId].score }}</span>
          <span v-if="results[question.questionId].matched?.length">
            命中：{{ results[question.questionId].matched.join("、") }}
          </span>
          <span v-if="results[question.questionId].note" class="note">{{ results[question.questionId].note }}</span>
        </div>
      </div>
    </el-card>
    <el-empty v-else-if="paper" description="该筛选条件下没有题目" />
  </div>
</template>

<style lang="scss" scoped>
.practice-container {
  .toolbar {
    display: flex;
    flex-wrap: wrap;
    align-items: center;
    gap: 8px;
    margin-bottom: 12px;
  }
  .subject-select {
    width: 220px;
  }
  .difficulty-label {
    color: var(--el-text-color-secondary);
  }
  .paper-card {
    margin-top: 16px;
  }
  .question-item {
    padding: 12px 0;
    border-bottom: 1px dashed var(--el-border-color-lighter);
    &:last-child {
      border-bottom: none;
    }
  }
  .question-header {
    display: flex;
    align-items: center;
    gap: 8px;
    margin-bottom: 8px;
  }
  .index {
    font-weight: 600;
  }
  .stem {
    margin-bottom: 10px;
    line-height: 1.7;
  }
  .answer-group {
    display: flex;
    flex-direction: column;
    gap: 8px;
  }
  .option {
    margin-right: 0;
  }
  .result {
    display: flex;
    flex-wrap: wrap;
    gap: 12px;
    margin-top: 8px;
    color: var(--el-text-color-secondary);
    font-size: 13px;
  }
  .note {
    color: var(--el-color-warning);
  }
}
</style>
