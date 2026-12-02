<script lang="ts" setup>
import type { FormInstance, FormRules } from "element-plus"
import type { Subject, SubjectPayload } from "@@/apis/subjects/type"
import { createSubjectApi, deleteSubjectApi, getSubjectListApi, updateSubjectApi } from "@@/apis/subjects"
import { ElMessage, ElMessageBox } from "element-plus"

const languageOptions = ["zh-CN", "en-US", "ja-JP", "ko-KR", "fr-FR", "de-DE"]

const loading = ref(false)

const list = ref<Subject[]>([])

const total = ref(0)

const keyword = ref("")

const page = ref(1)

const size = ref(10)

const dialogVisible = ref(false)

const submitting = ref(false)

const editingId = ref<number | null>(null)

const formRef = useTemplateRef<FormInstance>("formRef")

const form = reactive<SubjectPayload>({
  name: "",
  language: "zh-CN",
  status: "ENABLED",
  sortOrder: 0,
  description: ""
})

const rules: FormRules = {
  name: [{ required: true, message: "请输入科目名称", trigger: "blur" }],
  language: [{ required: true, message: "请选择语言标签", trigger: "change" }]
}

async function fetchList() {
  loading.value = true
  try {
    const { data } = await getSubjectListApi({
      keyword: keyword.value || undefined,
      page: page.value,
      size: size.value
    })
    list.value = data.items
    total.value = data.total
  } finally {
    loading.value = false
  }
}

function resetForm() {
  form.name = ""
  form.language = "zh-CN"
  form.status = "ENABLED"
  form.sortOrder = 0
  form.description = ""
  formRef.value?.clearValidate()
}

function openCreate() {
  editingId.value = null
  resetForm()
  dialogVisible.value = true
}

function openEdit(row: Subject) {
  editingId.value = row.id
  form.name = row.name
  form.language = row.language
  form.status = row.status
  form.sortOrder = row.sortOrder
  form.description = row.description ?? ""
  dialogVisible.value = true
}

async function submit() {
  const valid = await formRef.value?.validate().catch(() => false)
  if (!valid) return
  submitting.value = true
  try {
    if (editingId.value == null) {
      await createSubjectApi({ ...form })
      ElMessage.success("科目已创建")
    } else {
      await updateSubjectApi(editingId.value, { ...form })
      ElMessage.success("科目已更新")
    }
    dialogVisible.value = false
    fetchList()
  } finally {
    submitting.value = false
  }
}

async function remove(row: Subject) {
  await ElMessageBox.confirm(`确定删除科目「${row.name}」吗？该科目下的题目将一并失效。`, "删除确认", {
    type: "warning"
  })
  await deleteSubjectApi(row.id)
  ElMessage.success("科目已删除")
  if (list.value.length === 1 && page.value > 1) page.value -= 1
  fetchList()
}

function handleSearch() {
  page.value = 1
  fetchList()
}

onMounted(fetchList)
</script>

<template>
  <div class="subject-container">
    <el-card shadow="never">
      <div class="toolbar">
        <el-input
          v-model="keyword"
          placeholder="搜索科目名称"
          clearable
          class="search-input"
          @keyup.enter="handleSearch"
          @clear="handleSearch"
        />
        <el-button @click="handleSearch">
          查询
        </el-button>
        <div class="toolbar-right">
          <el-button type="primary" @click="openCreate">
            新增科目
          </el-button>
        </div>
      </div>

      <el-table v-loading="loading" :data="list" border stripe>
        <el-table-column prop="name" label="科目名称" min-width="160" />
        <el-table-column prop="language" label="语言标签" width="120" />
        <el-table-column prop="sortOrder" label="排序" width="90" align="center" />
        <el-table-column label="状态" width="100" align="center">
          <template #default="{ row }">
            <el-tag :type="row.status === 'ENABLED' ? 'success' : 'info'">
              {{ row.status === "ENABLED" ? "启用" : "停用" }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="description" label="描述" min-width="200" show-overflow-tooltip />
        <el-table-column label="操作" width="150" fixed="right">
          <template #default="{ row }">
            <el-button link type="primary" @click="openEdit(row as Subject)">
              编辑
            </el-button>
            <el-button link type="danger" @click="remove(row as Subject)">
              删除
            </el-button>
          </template>
        </el-table-column>
        <template #empty>
          <el-empty description="暂无科目，点击右上角「新增科目」开始创建" />
        </template>
      </el-table>

      <div class="pagination">
        <el-pagination
          v-model:current-page="page"
          v-model:page-size="size"
          :total="total"
          :page-sizes="[10, 20, 50]"
          layout="total, sizes, prev, pager, next"
          @current-change="fetchList"
          @size-change="handleSearch"
        />
      </div>
    </el-card>

    <el-dialog
      v-model="dialogVisible"
      :title="editingId == null ? '新增科目' : '编辑科目'"
      width="520px"
      destroy-on-close
    >
      <el-form ref="formRef" :model="form" :rules="rules" label-width="90px">
        <el-form-item label="科目名称" prop="name">
          <el-input v-model.trim="form.name" placeholder="例如：高等数学" />
        </el-form-item>
        <el-form-item label="语言标签" prop="language">
          <el-select v-model="form.language" class="w-full">
            <el-option v-for="item in languageOptions" :key="item" :label="item" :value="item" />
          </el-select>
        </el-form-item>
        <el-form-item label="排序">
          <el-input-number v-model="form.sortOrder" :min="0" :max="9999" />
        </el-form-item>
        <el-form-item label="状态">
          <el-radio-group v-model="form.status">
            <el-radio value="ENABLED">
              启用
            </el-radio>
            <el-radio value="DISABLED">
              停用
            </el-radio>
          </el-radio-group>
        </el-form-item>
        <el-form-item label="描述">
          <el-input v-model="form.description" type="textarea" :rows="3" placeholder="可选" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="dialogVisible = false">
          取消
        </el-button>
        <el-button type="primary" :loading="submitting" @click="submit">
          保存
        </el-button>
      </template>
    </el-dialog>
  </div>
</template>

<style lang="scss" scoped>
.subject-container {
  .toolbar {
    display: flex;
    align-items: center;
    gap: 8px;
    margin-bottom: 12px;
    .search-input {
      width: 240px;
    }
    .toolbar-right {
      margin-left: auto;
    }
  }
  .pagination {
    display: flex;
    justify-content: flex-end;
    margin-top: 12px;
  }
  .w-full {
    width: 100%;
  }
}
</style>
