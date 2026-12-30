<script lang="ts" setup>
import type { FormInstance, FormRules } from "element-plus"
import type { Category } from "@@/apis/categories/type"
import type { Question, QuestionPayload, QuestionStatus, QuestionType } from "@@/apis/questions/type"
import type { ImportResult } from "@@/apis/questions/type"
import type { Subject } from "@@/apis/subjects/type"
import RichTextEditor from "@/components/RichTextEditor.vue"
import { getCategoryTreeApi } from "@@/apis/categories"
import {
  commitQuestionImportApi,
  createQuestionApi,
  deleteQuestionApi,
  downloadQuestionImportTemplateApi,
  getQuestionListApi,
  previewQuestionImportApi,
  updateQuestionApi
} from "@@/apis/questions"
import { getSubjectListApi } from "@@/apis/subjects"
import { ElMessage, ElMessageBox } from "element-plus"
import { useUserStore } from "@/pinia/stores/user"

const questionTypes: Array<{ value: QuestionType, label: string }> = [
  { value: "SINGLE", label: "单选题" },
  { value: "MULTIPLE", label: "多选题" },
  { value: "FILL_SINGLE", label: "单空填空" },
  { value: "FILL_MULTI", label: "多空填空" },
  { value: "JUDGE_SINGLE", label: "判断题" },
  { value: "JUDGE_MULTI", label: "多项判断" },
  { value: "SHORT_ANSWER", label: "简答题" },
  { value: "VOCAB", label: "词汇题" },
  { value: "TRANSLATION", label: "翻译题" }
]

const statusLabels: Record<QuestionStatus, string> = {
  DRAFT: "草稿",
  PENDING: "待审核",
  PUBLISHED: "已发布",
  ARCHIVED: "已归档"
}
const statusTagTypes: Record<QuestionStatus, "info" | "warning" | "success" | "danger"> = {
  DRAFT: "info",
  PENDING: "warning",
  PUBLISHED: "success",
  ARCHIVED: "danger"
}
function getStatusTagType(status: unknown) {
  return statusTagTypes[status as QuestionStatus] ?? "info"
}

function getStatusLabel(status: unknown) {
  return statusLabels[status as QuestionStatus] ?? String(status)
}
const optionTypes: QuestionType[] = ["SINGLE", "MULTIPLE", "JUDGE_SINGLE", "JUDGE_MULTI"]
const loading = ref(false)
const userStore = useUserStore()
const submitting = ref(false)
const subjects = ref<Subject[]>([])
const categoryTree = ref<Category[]>([])
const categoryOptions = ref<Array<{ id: number, name: string }>>([])
const rows = ref<Question[]>([])
const total = ref(0)
const keyword = ref("")
const filterSubjectId = ref<number>()
const filterCategoryId = ref<number>()
const filterType = ref<QuestionType>()
const filterStatus = ref<QuestionStatus>()
const page = ref(1)
const size = ref(20)
const dialogVisible = ref(false)
const editingId = ref<number | null>(null)
const originalStatus = ref<QuestionStatus | null>(null)
const formRef = useTemplateRef<FormInstance>("formRef")

const form = reactive<QuestionPayload>({
  subjectId: 0,
  categoryId: null,
  type: "SINGLE",
  stem: "",
  options: [
    { key: "A", content: "", correct: true, sortOrder: 0 },
    { key: "B", content: "", correct: false, sortOrder: 1 }
  ],
  answer: "",
  analysis: "",
  difficulty: 3,
  language: "zh-CN",
  status: "DRAFT"
})

const rules: FormRules = {
  subjectId: [{ required: true, message: "请选择科目", trigger: "change" }],
  type: [{ required: true, message: "请选择题型", trigger: "change" }],
  stem: [{ required: true, message: "请输入题干", trigger: "blur" }],
  difficulty: [{ required: true, message: "请选择难度", trigger: "change" }],
  language: [{ required: true, message: "请输入语言标签", trigger: "blur" }]
}

const formCategoryOptions = computed(() => {
  const result: Array<{ id: number, name: string }> = []
  function visit(categories: Category[], prefix = "") {
    for (const category of categories) {
      result.push({ id: category.id, name: `${prefix}${category.name}` })
      visit(category.children, `${prefix}${category.name} / `)
    }
  }
  visit(categoryTree.value)
  return result
})

const availableStatuses = computed<QuestionStatus[]>(() => {
  if (!originalStatus.value) return ["DRAFT", "PENDING"]
  const canPublish = userStore.permissions.includes("question:publish")
  const transitions: Record<QuestionStatus, QuestionStatus[]> = {
    DRAFT: ["DRAFT", "PENDING"],
    PENDING: canPublish ? ["PENDING", "DRAFT", "PUBLISHED"] : ["PENDING", "DRAFT"],
    PUBLISHED: canPublish ? ["ARCHIVED"] : ["PUBLISHED"],
    ARCHIVED: ["ARCHIVED"]
  }
  return transitions[originalStatus.value]
})

async function fetchSubjects() {
  const first = await getSubjectListApi({ page: 1, size: 100 })
  subjects.value = first.data.items
  await fetchList()
}

async function fetchCategories(subjectId: number) {
  if (!subjectId) {
    categoryTree.value = []
    categoryOptions.value = []
    return
  }
  const { data } = await getCategoryTreeApi(subjectId)
  categoryTree.value = data
  const flattened: Array<{ id: number, name: string }> = []
  function visit(items: Category[], prefix = "") {
    for (const category of items) {
      flattened.push({ id: category.id, name: `${prefix}${category.name}` })
      visit(category.children, `${prefix}${category.name} / `)
    }
  }
  visit(data)
  categoryOptions.value = flattened
}

async function fetchList() {
  loading.value = true
  try {
    const { data } = await getQuestionListApi({
      keyword: keyword.value || undefined,
      subjectId: filterSubjectId.value,
      categoryId: filterCategoryId.value,
      type: filterType.value,
      status: filterStatus.value,
      page: page.value,
      size: size.value
    })
    rows.value = data.items
    total.value = data.total
  } finally {
    loading.value = false
  }
}

async function onFilterSubjectChange() {
  filterCategoryId.value = undefined
  if (filterSubjectId.value) await fetchCategories(filterSubjectId.value)
  else {
    categoryTree.value = []
    categoryOptions.value = []
  }
  search()
}

function search() {
  page.value = 1
  fetchList()
}

function resetForm() {
  form.subjectId = subjects.value[0]?.id ?? 0
  form.categoryId = null
  form.type = "SINGLE"
  form.stem = ""
  form.options = [
    { key: "A", content: "", correct: true, sortOrder: 0 },
    { key: "B", content: "", correct: false, sortOrder: 1 }
  ]
  form.answer = ""
  form.analysis = ""
  form.difficulty = 3
  form.language = "zh-CN"
  form.status = "DRAFT"
  originalStatus.value = null
  formRef.value?.clearValidate()
}

async function openCreate() {
  editingId.value = null
  resetForm()
  await fetchCategories(form.subjectId)
  dialogVisible.value = true
}

async function openEdit(row: Question) {
  editingId.value = row.id
  originalStatus.value = row.status
  form.subjectId = row.subjectId
  await fetchCategories(row.subjectId)
  form.categoryId = row.categoryId
  form.type = row.type
  form.stem = row.stem
  form.options = row.options.map(option => ({ ...option }))
  form.answer = row.answer ?? ""
  form.analysis = row.analysis ?? ""
  form.difficulty = row.difficulty
  form.language = row.language
  form.status = row.status
  formRef.value?.clearValidate()
  dialogVisible.value = true
}

async function onFormSubjectChange(subjectId: number) {
  form.categoryId = null
  await fetchCategories(subjectId)
}

function onTypeChange(type: QuestionType) {
  if (optionTypes.includes(type) && form.options.length < 2) {
    form.options = [
      { key: "A", content: "", correct: true, sortOrder: 0 },
      { key: "B", content: "", correct: false, sortOrder: 1 }
    ]
  } else if (!optionTypes.includes(type)) {
    form.options = []
  }
}

function addOption() {
  const index = form.options.length
  form.options.push({
    key: String.fromCharCode(65 + index),
    content: "",
    correct: false,
    sortOrder: index
  })
}

function removeOption(index: number) {
  form.options.splice(index, 1)
  form.options.forEach((option, order) => {
    option.sortOrder = order
  })
}

async function submit() {
  const valid = await formRef.value?.validate().catch(() => false)
  if (!valid) return
  submitting.value = true
  try {
    const payload = {
      ...form,
      answer: form.answer || undefined,
      analysis: form.analysis || undefined
    }
    if (editingId.value == null) {
      await createQuestionApi(payload)
      ElMessage.success("题目已创建")
    } else {
      await updateQuestionApi(editingId.value, payload)
      ElMessage.success("题目已更新")
    }
    dialogVisible.value = false
    await fetchList()
  } finally {
    submitting.value = false
  }
}

async function remove(row: Question) {
  await ElMessageBox.confirm(`确定删除草稿题目「${row.stem}」吗？`, "删除确认", { type: "warning" })
  await deleteQuestionApi(row.id)
  ElMessage.success("题目已删除")
  await fetchList()
}

onMounted(fetchSubjects)

const importDialogVisible = ref(false)
const importFile = ref<File | null>(null)
const importResult = ref<ImportResult | null>(null)
const importLoading = ref(false)

function openImport() {
  importFile.value = null
  importResult.value = null
  importDialogVisible.value = true
}

function onImportFileChange(event: Event) {
  const target = event.target as HTMLInputElement
  importFile.value = target.files?.[0] ?? null
  importResult.value = null
}

async function downloadTemplate(format: "xlsx" | "csv") {
  const blob = await downloadQuestionImportTemplateApi(format)
  const url = URL.createObjectURL(blob)
  const anchor = document.createElement("a")
  anchor.href = url
  anchor.download = `question-import-template.${format}`
  anchor.click()
  URL.revokeObjectURL(url)
}

async function previewImport() {
  if (!importFile.value) {
    ElMessage.warning("请先选择导入文件")
    return
  }
  importLoading.value = true
  try {
    const { data } = await previewQuestionImportApi(importFile.value)
    importResult.value = data
    if (data.invalidCount === 0) {
      ElMessage.success(`校验通过，共 ${data.rows.length} 行，可确认导入`)
    } else {
      ElMessage.warning(`有 ${data.invalidCount} 行校验未通过，修正后可重新上传`)
    }
  } finally {
    importLoading.value = false
  }
}

async function commitImport() {
  if (!importFile.value) {
    ElMessage.warning("请先选择导入文件")
    return
  }
  importLoading.value = true
  try {
    const { data } = await commitQuestionImportApi(importFile.value)
    importResult.value = data
    if (data.committed) {
      ElMessage.success(`成功导入 ${data.importedCount} 道题目`)
      importDialogVisible.value = false
      await fetchList()
    } else {
      ElMessage.error(`有 ${data.invalidCount} 行校验未通过，本次未导入任何题目`)
    }
  } finally {
    importLoading.value = false
  }
}
</script>

<template>
  <div class="question-container">
    <el-card shadow="never">
      <div class="toolbar">
        <el-input
          v-model="keyword"
          placeholder="按题干搜索"
          clearable
          class="keyword-input"
          @keyup.enter="search"
          @clear="search"
        />
        <el-select v-model="filterSubjectId" clearable placeholder="全部科目" class="filter-select" @change="onFilterSubjectChange">
          <el-option v-for="subject in subjects" :key="subject.id" :label="subject.name" :value="subject.id" />
        </el-select>
        <el-select v-model="filterCategoryId" clearable placeholder="全部分类" class="filter-select" @change="search">
          <el-option v-for="category in categoryOptions" :key="category.id" :label="category.name" :value="category.id" />
        </el-select>
        <el-select v-model="filterType" clearable placeholder="全部题型" class="filter-select" @change="search">
          <el-option v-for="type in questionTypes" :key="type.value" :label="type.label" :value="type.value" />
        </el-select>
        <el-select v-model="filterStatus" clearable placeholder="全部状态" class="filter-select" @change="search">
          <el-option v-for="(label, value) in statusLabels" :key="value" :label="label" :value="value" />
        </el-select>
        <el-button type="primary" @click="search">
          查询
        </el-button>
        <div class="toolbar-right">
          <el-button v-if="userStore.permissions.includes('question:import')" @click="openImport">
            批量导入
          </el-button>
          <el-button v-if="userStore.permissions.includes('question:create')" type="primary" @click="openCreate">
            新增题目
          </el-button>
        </div>
      </div>

      <el-table v-loading="loading" :data="rows" border stripe>
        <el-table-column prop="id" label="ID" width="80" />
        <el-table-column prop="stem" label="题干" min-width="260" show-overflow-tooltip />
        <el-table-column prop="subjectName" label="科目" width="140" />
        <el-table-column prop="categoryName" label="分类" width="160" show-overflow-tooltip />
        <el-table-column label="题型" width="120">
          <template #default="{ row }">
            {{ questionTypes.find(type => type.value === row.type)?.label ?? row.type }}
          </template>
        </el-table-column>
        <el-table-column prop="difficulty" label="难度" width="80" align="center" />
        <el-table-column label="状态" width="100" align="center">
          <template #default="{ row }">
            <el-tag :type="getStatusTagType(row.status)">
              {{ getStatusLabel(row.status) }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column label="操作" width="150" fixed="right">
          <template #default="{ row }">
            <el-button
              v-if="userStore.permissions.includes('question:update')"
              link
              type="primary"
              :disabled="row.status === 'ARCHIVED' || (row.status === 'PUBLISHED' && !userStore.permissions.includes('question:publish'))"
              @click="openEdit(row as Question)"
            >
              编辑
            </el-button>
            <el-button
              v-if="userStore.permissions.includes('question:delete')"
              link
              type="danger"
              :disabled="row.status !== 'DRAFT'"
              @click="remove(row as Question)"
            >
              删除
            </el-button>
          </template>
        </el-table-column>
        <template #empty>
          <el-empty description="暂无题目，点击「新增题目」开始创建" />
        </template>
      </el-table>

      <div class="pagination">
        <el-pagination
          v-model:current-page="page"
          v-model:page-size="size"
          :total="total"
          :page-sizes="[20, 50, 100]"
          layout="total, sizes, prev, pager, next"
          @current-change="fetchList"
          @size-change="search"
        />
      </div>
    </el-card>

    <el-dialog
      v-model="dialogVisible"
      :title="editingId == null ? '新增题目' : '编辑题目'"
      width="760px"
      top="5vh"
      destroy-on-close
    >
      <el-scrollbar max-height="70vh">
        <el-form ref="formRef" :model="form" :rules="rules" label-width="100px" class="question-form">
          <el-form-item label="所属科目" prop="subjectId">
            <el-select v-model="form.subjectId" class="w-full" @change="onFormSubjectChange">
              <el-option v-for="subject in subjects" :key="subject.id" :label="subject.name" :value="subject.id" />
            </el-select>
          </el-form-item>
          <el-form-item label="分类">
            <el-select v-model="form.categoryId" clearable class="w-full" placeholder="可选">
              <el-option v-for="category in formCategoryOptions" :key="category.id" :label="category.name" :value="category.id" />
            </el-select>
          </el-form-item>
          <el-row :gutter="16">
            <el-col :span="12">
              <el-form-item label="题型" prop="type">
                <el-select v-model="form.type" class="w-full" @change="onTypeChange">
                  <el-option v-for="type in questionTypes" :key="type.value" :label="type.label" :value="type.value" />
                </el-select>
              </el-form-item>
            </el-col>
            <el-col :span="12">
              <el-form-item label="难度" prop="difficulty">
                <el-rate v-model="form.difficulty" :max="5" />
              </el-form-item>
            </el-col>
          </el-row>
          <el-form-item label="题干" prop="stem">
            <RichTextEditor v-model="form.stem" />
          </el-form-item>
          <el-form-item v-if="optionTypes.includes(form.type)" label="选项">
            <div class="options-editor">
              <div v-for="(option, index) in form.options" :key="index" class="option-row">
                <el-input v-model.trim="option.key" class="option-key" placeholder="标识" />
                <el-input v-model="option.content" placeholder="选项内容" />
                <el-checkbox v-model="option.correct">
                  正确
                </el-checkbox>
                <el-button link type="danger" :disabled="form.options.length <= 2" @click="removeOption(index)">
                  删除
                </el-button>
              </div>
              <el-button link type="primary" @click="addOption">
                添加选项
              </el-button>
            </div>
          </el-form-item>
          <el-form-item label="参考答案">
            <el-input v-model="form.answer" type="textarea" :rows="2" maxlength="20000" show-word-limit placeholder="填空/简答/翻译等题型必填；客观选择题以选项正确标记为准" />
          </el-form-item>
          <el-form-item label="解析">
            <el-input v-model="form.analysis" type="textarea" :rows="2" maxlength="50000" show-word-limit />
          </el-form-item>
          <el-row :gutter="16">
            <el-col :span="12">
              <el-form-item label="语言" prop="language">
                <el-input v-model.trim="form.language" maxlength="16" />
              </el-form-item>
            </el-col>
            <el-col :span="12">
              <el-form-item label="状态">
                <el-select v-model="form.status" class="w-full">
                  <el-option v-for="status in availableStatuses" :key="status" :label="statusLabels[status]" :value="status" />
                </el-select>
              </el-form-item>
            </el-col>
          </el-row>
        </el-form>
      </el-scrollbar>
      <template #footer>
        <el-button @click="dialogVisible = false">
          取消
        </el-button>
        <el-button type="primary" :loading="submitting" @click="submit">
          保存
        </el-button>
      </template>
    </el-dialog>

    <el-dialog v-model="importDialogVisible" title="批量导入题目" width="820px" top="6vh">
      <el-alert
        type="info"
        :closable="false"
        show-icon
        title="支持 .xlsx / .csv 文件，表头需包含：科目、分类、题型、题干、选项、参考答案、解析、难度、语言、状态"
        description="选项列填写 JSON 数组；导入仅生成草稿或待审核题目，全部行校验通过后才会写入。"
      />
      <div class="import-toolbar">
        <el-button @click="downloadTemplate('xlsx')">
          下载 Excel 模板
        </el-button>
        <el-button @click="downloadTemplate('csv')">
          下载 CSV 模板
        </el-button>
        <input type="file" accept=".xlsx,.xls,.csv" class="file-input" @change="onImportFileChange">
        <span v-if="importFile" class="file-name">{{ importFile.name }}</span>
      </div>

      <div v-if="importResult" class="import-summary">
        <el-tag :type="importResult.invalidCount === 0 ? 'success' : 'danger'">
          共 {{ importResult.rows.length }} 行，失败 {{ importResult.invalidCount }} 行
        </el-tag>
        <span v-if="importResult.committed" class="committed">已导入 {{ importResult.importedCount }} 条</span>
      </div>

      <el-table
        v-if="importResult"
        :data="importResult.rows"
        size="small"
        border
        max-height="360"
        :row-class-name="({ row }) => (row.valid ? '' : 'invalid-row')"
      >
        <el-table-column prop="rowNumber" label="行号" width="70" align="center" />
        <el-table-column prop="subject" label="科目" width="130" show-overflow-tooltip />
        <el-table-column prop="type" label="题型" width="120" />
        <el-table-column prop="stem" label="题干" min-width="180" show-overflow-tooltip />
        <el-table-column label="校验" width="90" align="center">
          <template #default="{ row }">
            <el-tag :type="row.valid ? 'success' : 'danger'" size="small">
              {{ row.valid ? "通过" : "失败" }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column label="错误信息" min-width="220">
          <template #default="{ row }">
            <span v-if="row.errors.length === 0">-</span>
            <div v-else>
              <div v-for="error in row.errors" :key="error" class="error-text">
                {{ error }}
              </div>
            </div>
          </template>
        </el-table-column>
      </el-table>

      <template #footer>
        <el-button @click="importDialogVisible = false">
          关闭
        </el-button>
        <el-button :loading="importLoading" @click="previewImport">
          校验预览
        </el-button>
        <el-button
          type="primary"
          :loading="importLoading"
          :disabled="!importResult || importResult.invalidCount > 0 || importResult.committed"
          @click="commitImport"
        >
          确认导入
        </el-button>
      </template>
    </el-dialog>
  </div>
</template>

<style lang="scss" scoped>
.question-container {
  .toolbar {
    display: flex;
    flex-wrap: wrap;
    align-items: center;
    gap: 8px;
    margin-bottom: 12px;
  }
  .keyword-input {
    width: 220px;
  }
  .filter-select {
    width: 150px;
  }
  .toolbar-right {
    margin-left: auto;
  }
  .pagination {
    display: flex;
    justify-content: flex-end;
    margin-top: 12px;
  }
  .question-form {
    padding-right: 16px;
  }
  .options-editor {
    width: 100%;
  }
  .option-row {
    display: flex;
    align-items: center;
    gap: 8px;
    margin-bottom: 8px;
  }
  .option-key {
    width: 90px;
  }
  .import-toolbar {
    display: flex;
    flex-wrap: wrap;
    align-items: center;
    gap: 8px;
    margin: 12px 0;
  }
  .file-input {
    max-width: 240px;
  }
  .file-name {
    color: var(--el-text-color-secondary);
  }
  .import-summary {
    display: flex;
    align-items: center;
    gap: 12px;
    margin-bottom: 8px;
  }
  .committed {
    color: var(--el-color-success);
  }
  .error-text {
    color: var(--el-color-danger);
    line-height: 1.6;
  }
  :deep(.invalid-row) {
    background-color: var(--el-color-danger-light-9);
  }
  .w-full {
    width: 100%;
  }
}
</style>
