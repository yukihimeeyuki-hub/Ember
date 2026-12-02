<script lang="ts" setup>
import type { FormInstance, FormRules } from "element-plus"
import type { Category, CategoryPayload } from "@@/apis/categories/type"
import type { Subject } from "@@/apis/subjects/type"
import { createCategoryApi, deleteCategoryApi, getCategoryTreeApi, updateCategoryApi } from "@@/apis/categories"
import { getSubjectListApi } from "@@/apis/subjects"
import { ElMessage, ElMessageBox } from "element-plus"

const loading = ref(false)
const submitting = ref(false)
const subjects = ref<Subject[]>([])
const tree = ref<Category[]>([])
const selectedSubjectId = ref<number>()
const dialogVisible = ref(false)
const editingId = ref<number | null>(null)
const formRef = useTemplateRef<FormInstance>("formRef")
const form = reactive<CategoryPayload>({
  subjectId: 0,
  parentId: null,
  name: "",
  sortOrder: 0,
  description: ""
})

const rules: FormRules = {
  name: [{ required: true, message: "请输入分类名称", trigger: "blur" }]
}

const parentOptions = computed(() => {
  const options: Array<{ id: number, name: string, level: number }> = []
  function visit(items: Category[]) {
    for (const item of items) {
      if (item.id !== editingId.value) {
        options.push({ id: item.id, name: item.name, level: item.level })
        visit(item.children)
      }
    }
  }
  visit(tree.value)
  return options
})

async function fetchSubjects() {
  const first = await getSubjectListApi({ page: 1, size: 100 })
  const result = [...first.data.items]
  const pages = Math.ceil(first.data.total / 100)
  if (pages > 1) {
    const remaining = await Promise.all(
      Array.from({ length: pages - 1 }, (_, index) => getSubjectListApi({ page: index + 2, size: 100 }))
    )
    for (const page of remaining) result.push(...page.data.items)
  }
  subjects.value = result
  if (!selectedSubjectId.value && result.length > 0) selectedSubjectId.value = result[0].id
  if (selectedSubjectId.value) await fetchTree()
}

async function fetchTree() {
  if (!selectedSubjectId.value) {
    tree.value = []
    return
  }
  loading.value = true
  try {
    const { data } = await getCategoryTreeApi(selectedSubjectId.value)
    tree.value = data
  } finally {
    loading.value = false
  }
}

function resetForm() {
  form.subjectId = selectedSubjectId.value ?? 0
  form.parentId = null
  form.name = ""
  form.sortOrder = 0
  form.description = ""
  formRef.value?.clearValidate()
}

function openCreate(parentId: number | null = null) {
  editingId.value = null
  resetForm()
  form.parentId = parentId
  dialogVisible.value = true
}

function openEdit(category: Category) {
  editingId.value = category.id
  form.subjectId = category.subjectId
  form.parentId = category.parentId
  form.name = category.name
  form.sortOrder = category.sortOrder
  form.description = category.description ?? ""
  dialogVisible.value = true
}

async function submit() {
  const valid = await formRef.value?.validate().catch(() => false)
  if (!valid) return
  submitting.value = true
  try {
    if (editingId.value == null) {
      await createCategoryApi({ ...form })
      ElMessage.success("分类已创建")
    } else {
      await updateCategoryApi(editingId.value, { ...form })
      ElMessage.success("分类已更新")
    }
    dialogVisible.value = false
    await fetchTree()
  } finally {
    submitting.value = false
  }
}

async function remove(category: Category) {
  await ElMessageBox.confirm(`确定删除分类「${category.name}」吗？`, "删除确认", { type: "warning" })
  await deleteCategoryApi(category.id)
  ElMessage.success("分类已删除")
  await fetchTree()
}

onMounted(fetchSubjects)
</script>

<template>
  <div class="category-container">
    <el-card shadow="never">
      <div class="toolbar">
        <el-select
          v-model="selectedSubjectId"
          placeholder="选择科目"
          class="subject-select"
          @change="fetchTree"
        >
          <el-option v-for="subject in subjects" :key="subject.id" :label="subject.name" :value="subject.id" />
        </el-select>
        <el-button type="primary" :disabled="!selectedSubjectId" @click="openCreate()">
          新增一级分类
        </el-button>
      </div>

      <el-tree
        v-loading="loading"
        :data="tree"
        node-key="id"
        default-expand-all
        :expand-on-click-node="false"
        class="category-tree"
      >
        <template #default="{ data }">
          <div class="tree-node">
            <span>{{ data.name }}</span>
            <span class="node-actions">
              <el-button link type="primary" @click.stop="openCreate(data.id)">
                添加子分类
              </el-button>
              <el-button link type="primary" @click.stop="openEdit(data as Category)">
                编辑
              </el-button>
              <el-button link type="danger" @click.stop="remove(data as Category)">
                删除
              </el-button>
            </span>
          </div>
        </template>
        <template #empty>
          <el-empty description="暂无分类，点击「新增一级分类」开始创建" />
        </template>
      </el-tree>
    </el-card>

    <el-dialog
      v-model="dialogVisible"
      :title="editingId == null ? '新增分类' : '编辑分类'"
      width="520px"
      destroy-on-close
    >
      <el-form ref="formRef" :model="form" :rules="rules" label-width="90px">
        <el-form-item label="所属科目">
          <el-select v-model="form.subjectId" disabled class="w-full">
            <el-option v-for="subject in subjects" :key="subject.id" :label="subject.name" :value="subject.id" />
          </el-select>
        </el-form-item>
        <el-form-item label="父级分类">
          <el-select v-model="form.parentId" clearable class="w-full" placeholder="不选则为一级分类">
            <el-option
              v-for="option in parentOptions"
              :key="option.id"
              :label="`${'—'.repeat(option.level)} ${option.name}`"
              :value="option.id"
            />
          </el-select>
        </el-form-item>
        <el-form-item label="分类名称" prop="name">
          <el-input v-model.trim="form.name" placeholder="例如：函数与极限" />
        </el-form-item>
        <el-form-item label="排序">
          <el-input-number v-model="form.sortOrder" :min="0" :max="9999" />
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
.category-container {
  .toolbar {
    display: flex;
    gap: 12px;
    margin-bottom: 16px;
  }
  .subject-select {
    width: 240px;
  }
  .category-tree {
    min-height: 120px;
  }
  .tree-node {
    display: flex;
    align-items: center;
    width: 100%;
    min-height: 32px;
  }
  .node-actions {
    margin-left: auto;
  }
  .w-full {
    width: 100%;
  }
}
</style>
