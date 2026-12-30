<script lang="ts" setup>
import type { AdminUser, Permission, Role } from "@@/apis/admin/type"
import type { ReviewConfig } from "@@/apis/review/type"
import type { Subject } from "@@/apis/subjects/type"
import type { FormInstance, FormRules } from "element-plus"
import {
  createAdminUserApi,
  createPermissionApi,
  createRoleApi,
  deletePermissionApi,
  deleteRoleApi,
  forceLogoutAdminApi,
  getAdminUsersApi,
  getPermissionsApi,
  getRolesApi,
  resetAdminPasswordApi,
  unlockAdminApi,
  updateAdminRolesApi,
  updateAdminStatusApi,
  updateAdminSubjectsApi,
  updatePermissionApi,
  updatePermissionStatusApi,
  updateRoleApi,
  updateRolePermissionsApi,
  updateRoleStatusApi
} from "@@/apis/admin"
import { getReviewConfigApi, updateReviewConfigApi } from "@@/apis/review"
import { getSubjectListApi } from "@@/apis/subjects"
import { ElMessage, ElMessageBox } from "element-plus"
import { useUserStore } from "@/pinia/stores/user"

interface PermissionTreeNode {
  id: string | number
  label: string
  type?: string
  status?: string
  children?: PermissionTreeNode[]
}

interface TreeInstance {
  setCheckedKeys: (keys: Array<string | number>, leafOnly?: boolean) => void
  getCheckedKeys: (leafOnly?: boolean) => Array<string | number>
}

const userStore = useUserStore()
const isSuperAdmin = computed(() => userStore.roles.includes("super_admin"))
const canViewUsers = computed(() => isSuperAdmin.value || userStore.permissions.includes("user:view"))
const canManageUsers = computed(() => isSuperAdmin.value || userStore.permissions.includes("user:manage"))
const canManageRoles = computed(() => isSuperAdmin.value || userStore.permissions.includes("role:manage"))
const canManageSystem = computed(() => isSuperAdmin.value || userStore.permissions.includes("system:manage"))

const activeTab = ref("admins")
const loading = ref(false)
const submitting = ref(false)
const users = ref<AdminUser[]>([])
const roles = ref<Role[]>([])
const permissions = ref<Permission[]>([])
const subjects = ref<Subject[]>([])
const keyword = ref("")
const permissionKeyword = ref("")
const page = ref(1)
const size = ref(10)
const total = ref(0)

const userDialogVisible = ref(false)
const roleDialogVisible = ref(false)
const subjectDialogVisible = ref(false)
const passwordDialogVisible = ref(false)
const permissionDialogVisible = ref(false)
const roleFormDialogVisible = ref(false)
const permissionFormDialogVisible = ref(false)

const selectedUser = ref<AdminUser | null>(null)
const selectedRole = ref<Role | null>(null)
const editingRoleId = ref<number | null>(null)
const editingPermissionId = ref<number | null>(null)

const userFormRef = useTemplateRef<FormInstance>("userFormRef")
const roleFormRef = useTemplateRef<FormInstance>("roleFormRef")
const permissionFormRef = useTemplateRef<FormInstance>("permissionFormRef")
const reviewFormRef = useTemplateRef<FormInstance>("reviewFormRef")
const permissionTreeRef = useTemplateRef<TreeInstance>("permissionTreeRef")
const reviewConfig = ref<ReviewConfig | null>(null)
const reviewConfigLoading = ref(false)
const reviewConfigSubmitting = ref(false)
const reviewForm = reactive({
  maxIntervalDays: 180,
  dailyLimit: 100,
  initialEase: 2.5,
  initialIntervalDays: 1
})
const reviewRules: FormRules = {
  maxIntervalDays: [{ required: true, message: "请输入最大间隔天数", trigger: "blur" }],
  dailyLimit: [{ required: true, message: "请输入每日复习上限", trigger: "blur" }],
  initialEase: [{ required: true, message: "请输入初始难度因子", trigger: "blur" }],
  initialIntervalDays: [{ required: true, message: "请输入初始间隔天数", trigger: "blur" }]
}

const userForm = reactive({
  username: "",
  nickname: "",
  password: "",
  roleIds: [] as number[],
  subjectIds: [] as number[]
})
const roleForm = reactive({
  code: "",
  name: "",
  description: ""
})
const permissionForm = reactive({
  code: "",
  name: "",
  module: "",
  type: "API",
  description: "",
  sortOrder: 0
})
const roleIds = ref<number[]>([])
const subjectIds = ref<number[]>([])
const pendingPermissionIds: number[] = []
const newPassword = ref("")

const permissionTypeOptions = [
  { label: "菜单", value: "MENU" },
  { label: "按钮", value: "BUTTON" },
  { label: "接口", value: "API" }
]
const permissionTypeMap: Record<string, string> = {
  MENU: "菜单",
  BUTTON: "按钮",
  API: "接口"
}

const userRules: FormRules = {
  username: [{ required: true, message: "请输入用户名", trigger: "blur" }],
  password: [
    { required: true, message: "请输入初始密码", trigger: "blur" },
    { min: 12, max: 72, message: "密码长度需为 12-72 个字符", trigger: "blur" }
  ],
  roleIds: [{ type: "array", required: true, min: 1, message: "请至少分配一个角色", trigger: "change" }]
}
const roleRules: FormRules = {
  code: [{ required: true, message: "请输入角色标识", trigger: "blur" }],
  name: [{ required: true, message: "请输入角色名称", trigger: "blur" }]
}
const permissionRules: FormRules = {
  code: [{ required: true, message: "请输入权限标识，例如 question:view", trigger: "blur" }],
  name: [{ required: true, message: "请输入权限名称", trigger: "blur" }],
  module: [{ required: true, message: "请输入所属模块", trigger: "blur" }],
  type: [{ required: true, message: "请选择权限类型", trigger: "change" }]
}

const permissionTreeData = computed<PermissionTreeNode[]>(() => {
  const grouped = new Map<string, Permission[]>()
  for (const permission of permissions.value) {
    const items = grouped.get(permission.module) ?? []
    items.push(permission)
    grouped.set(permission.module, items)
  }
  return [...grouped.entries()].map(([module, items]) => ({
    id: `module:${module}`,
    label: module,
    children: items.map(permission => ({
      id: permission.id,
      label: `${permission.name}（${permission.code}）`,
      type: permission.type,
      status: permission.status
    }))
  }))
})

const filteredPermissions = computed(() => {
  const keywordValue = permissionKeyword.value.trim().toLowerCase()
  if (!keywordValue) return permissions.value
  return permissions.value.filter(permission =>
    permission.code.toLowerCase().includes(keywordValue)
    || permission.name.toLowerCase().includes(keywordValue)
    || permission.module.toLowerCase().includes(keywordValue)
  )
})

function permissionTypeLabel(type?: string) {
  if (!type) return ""
  return permissionTypeMap[type] ?? type
}

function roleName(code: string) {
  return roles.value.find(role => role.code === code)?.name ?? code
}

function isLocked(user: AdminUser) {
  return !!user.lockedUntil && new Date(user.lockedUntil).getTime() > Date.now()
}

function subjectSummary(user: AdminUser) {
  if (user.roles.includes("super_admin")) return "全部科目（超级管理员）"
  const ids = user.subjectIds ?? []
  if (ids.length === 0) return "未分配"
  return ids.map(id => subjects.value.find(subject => subject.id === id)?.name ?? `#${id}`).join("、")
}

async function fetchUsers() {
  loading.value = true
  try {
    const { data } = await getAdminUsersApi({
      keyword: keyword.value || undefined,
      page: page.value,
      size: size.value
    })
    users.value = data.items
    total.value = data.total
  } finally {
    loading.value = false
  }
}

async function fetchRoles() {
  const { data } = await getRolesApi()
  roles.value = data
}

async function fetchPermissions() {
  const { data } = await getPermissionsApi()
  permissions.value = data
}

async function fetchAccessData() {
  await Promise.all([fetchRoles(), fetchPermissions()])
}

async function fetchAllSubjects() {
  const pageSize = 100
  const first = await getSubjectListApi({ page: 1, size: pageSize })
  const all = [...first.data.items]
  const pages = Math.ceil(first.data.total / pageSize)
  for (let index = 2; index <= pages; index++) {
    const next = await getSubjectListApi({ page: index, size: pageSize })
    all.push(...next.data.items)
  }
  subjects.value = all
}

async function fetchReviewConfig() {
  reviewConfigLoading.value = true
  try {
    const { data } = await getReviewConfigApi()
    reviewConfig.value = data
    reviewForm.maxIntervalDays = data.maxIntervalDays
    reviewForm.dailyLimit = data.dailyLimit
    reviewForm.initialEase = data.initialEase
    reviewForm.initialIntervalDays = data.initialIntervalDays
  } finally {
    reviewConfigLoading.value = false
  }
}

async function saveReviewConfig() {
  const valid = await reviewFormRef.value?.validate().catch(() => false)
  if (!valid) return
  reviewConfigSubmitting.value = true
  try {
    const { data } = await updateReviewConfigApi({ ...reviewForm })
    reviewConfig.value = data
    ElMessage.success("复习参数已保存")
  } finally {
    reviewConfigSubmitting.value = false
  }
}

function openCreateUser() {
  userForm.username = ""
  userForm.nickname = ""
  userForm.password = ""
  userForm.roleIds = []
  userForm.subjectIds = []
  userFormRef.value?.clearValidate()
  userDialogVisible.value = true
}

async function submitUser() {
  const valid = await userFormRef.value?.validate().catch(() => false)
  if (!valid) return
  submitting.value = true
  try {
    await createAdminUserApi({ ...userForm })
    ElMessage.success("管理员已创建")
    userDialogVisible.value = false
    await fetchUsers()
  } finally {
    submitting.value = false
  }
}

function openRoleAssignment(user: AdminUser) {
  selectedUser.value = user
  roleIds.value = roles.value.filter(role => user.roles.includes(role.code)).map(role => role.id)
  roleDialogVisible.value = true
}

async function saveUserRoles() {
  if (!selectedUser.value || roleIds.value.length === 0) return
  submitting.value = true
  try {
    await updateAdminRolesApi(selectedUser.value.id, roleIds.value)
    ElMessage.success("管理员角色已更新，该账号需重新登录")
    roleDialogVisible.value = false
    await fetchUsers()
  } finally {
    submitting.value = false
  }
}

function openSubjectAssignment(user: AdminUser) {
  selectedUser.value = user
  subjectIds.value = [...(user.subjectIds ?? [])]
  subjectDialogVisible.value = true
}

async function saveUserSubjects() {
  if (!selectedUser.value) return
  submitting.value = true
  try {
    await updateAdminSubjectsApi(selectedUser.value.id, subjectIds.value)
    ElMessage.success("科目范围已更新，该账号需重新登录")
    subjectDialogVisible.value = false
    await fetchUsers()
  } finally {
    submitting.value = false
  }
}

async function toggleStatus(user: AdminUser) {
  const status = user.status === "ENABLED" ? "DISABLED" : "ENABLED"
  await ElMessageBox.confirm(
    `确定${status === "ENABLED" ? "启用" : "停用"}管理员「${user.username}」吗？`,
    "确认操作",
    { type: "warning" }
  )
  await updateAdminStatusApi(user.id, status)
  ElMessage.success("账号状态已更新")
  await fetchUsers()
}

function openPasswordReset(user: AdminUser) {
  selectedUser.value = user
  newPassword.value = ""
  passwordDialogVisible.value = true
}

async function savePassword() {
  if (!selectedUser.value || newPassword.value.length < 12 || newPassword.value.length > 72) {
    ElMessage.warning("密码长度需为 12-72 个字符")
    return
  }
  submitting.value = true
  try {
    await resetAdminPasswordApi(selectedUser.value.id, newPassword.value)
    ElMessage.success("密码已重置，该账号需重新登录")
    passwordDialogVisible.value = false
  } finally {
    submitting.value = false
  }
}

async function unlockUser(user: AdminUser) {
  await unlockAdminApi(user.id)
  ElMessage.success("账号已解锁")
  await fetchUsers()
}

async function forceLogout(user: AdminUser) {
  await ElMessageBox.confirm(`确定强制下线管理员「${user.username}」吗？`, "确认操作", { type: "warning" })
  await forceLogoutAdminApi(user.id)
  ElMessage.success("已强制下线")
}

function openCreateRole() {
  editingRoleId.value = null
  roleForm.code = ""
  roleForm.name = ""
  roleForm.description = ""
  roleFormRef.value?.clearValidate()
  roleFormDialogVisible.value = true
}

function openEditRole(role: Role) {
  editingRoleId.value = role.id
  roleForm.code = role.code
  roleForm.name = role.name
  roleForm.description = role.description ?? ""
  roleFormRef.value?.clearValidate()
  roleFormDialogVisible.value = true
}

async function submitRole() {
  const valid = await roleFormRef.value?.validate().catch(() => false)
  if (!valid) return
  submitting.value = true
  try {
    if (editingRoleId.value == null) {
      await createRoleApi({ ...roleForm })
      ElMessage.success("角色已创建")
    } else {
      await updateRoleApi(editingRoleId.value, { ...roleForm })
      ElMessage.success("角色已更新")
    }
    roleFormDialogVisible.value = false
    await fetchAccessData()
  } finally {
    submitting.value = false
  }
}

async function toggleRoleStatus(role: Role) {
  const status = role.status === "ENABLED" ? "DISABLED" : "ENABLED"
  await ElMessageBox.confirm(
    `确定${status === "ENABLED" ? "启用" : "停用"}角色「${role.name}」吗？停用后该角色下的管理员将失去对应权限并需要重新登录。`,
    "确认操作",
    { type: "warning" }
  )
  await updateRoleStatusApi(role.id, status)
  ElMessage.success("角色状态已更新")
  await fetchAccessData()
}

async function removeRole(role: Role) {
  await ElMessageBox.confirm(`确定删除角色「${role.name}」吗？`, "删除确认", { type: "warning" })
  await deleteRoleApi(role.id)
  ElMessage.success("角色已删除")
  await fetchAccessData()
}

async function openPermissionEditor(role: Role) {
  selectedRole.value = role
  pendingPermissionIds.splice(0, pendingPermissionIds.length, ...role.permissions.map(permission => permission.id))
  permissionDialogVisible.value = true
  await nextTick()
  const checkedKeys = permissionTreeData.value
    .flatMap(node => node.children ?? [])
    .filter(node => pendingPermissionIds.includes(Number(node.id)))
    .map(node => node.id)
  permissionTreeRef.value?.setCheckedKeys(checkedKeys, false)
}

async function saveRolePermissions() {
  if (!selectedRole.value) return
  submitting.value = true
  try {
    const keys = permissionTreeRef.value?.getCheckedKeys(true) ?? []
    const permissionIds = keys.map(key => Number(key)).filter(id => Number.isFinite(id))
    const { data } = await updateRolePermissionsApi(selectedRole.value.id, permissionIds)
    const index = roles.value.findIndex(role => role.id === data.id)
    if (index >= 0) roles.value[index] = data
    ElMessage.success("角色权限已更新，相关账号需重新登录")
    permissionDialogVisible.value = false
  } finally {
    submitting.value = false
  }
}

function openCreatePermission() {
  editingPermissionId.value = null
  permissionForm.code = ""
  permissionForm.name = ""
  permissionForm.module = ""
  permissionForm.type = "API"
  permissionForm.description = ""
  permissionForm.sortOrder = 0
  permissionFormRef.value?.clearValidate()
  permissionFormDialogVisible.value = true
}

function openEditPermission(permission: Permission) {
  editingPermissionId.value = permission.id
  permissionForm.code = permission.code
  permissionForm.name = permission.name
  permissionForm.module = permission.module
  permissionForm.type = permission.type
  permissionForm.description = permission.description ?? ""
  permissionForm.sortOrder = permission.sortOrder
  permissionFormRef.value?.clearValidate()
  permissionFormDialogVisible.value = true
}

async function submitPermission() {
  const valid = await permissionFormRef.value?.validate().catch(() => false)
  if (!valid) return
  submitting.value = true
  try {
    if (editingPermissionId.value == null) {
      await createPermissionApi({ ...permissionForm })
      ElMessage.success("权限点已创建")
    } else {
      await updatePermissionApi(editingPermissionId.value, { ...permissionForm })
      ElMessage.success("权限点已更新")
    }
    permissionFormDialogVisible.value = false
    await fetchPermissions()
    if (canManageRoles.value) await fetchRoles()
  } finally {
    submitting.value = false
  }
}

async function togglePermissionStatus(permission: Permission) {
  const status = permission.status === "ENABLED" ? "DISABLED" : "ENABLED"
  await ElMessageBox.confirm(
    `确定${status === "ENABLED" ? "启用" : "停用"}权限点「${permission.name}」吗？停用后该权限不再生效。`,
    "确认操作",
    { type: "warning" }
  )
  await updatePermissionStatusApi(permission.id, status)
  ElMessage.success("权限点状态已更新")
  await fetchPermissions()
}

async function removePermission(permission: Permission) {
  await ElMessageBox.confirm(
    `确定删除权限点「${permission.name}」吗？该操作会同时从所有角色中移除该权限。`,
    "删除确认",
    { type: "warning" }
  )
  await deletePermissionApi(permission.id)
  ElMessage.success("权限点已删除")
  await Promise.all([fetchPermissions(), canManageRoles.value ? fetchRoles() : Promise.resolve()])
}

function handleSearch() {
  page.value = 1
  fetchUsers()
}

function handlePermissionSearch() {
  permissionKeyword.value = permissionKeyword.value.trim()
}

onMounted(async () => {
  if (canViewUsers.value) {
    activeTab.value = "admins"
  } else if (canManageRoles.value) {
    activeTab.value = "roles"
  } else if (canManageSystem.value) {
    activeTab.value = "review"
  }
  if (canManageRoles.value) {
    await fetchAccessData()
  } else if (canManageUsers.value) {
    await fetchRoles()
  }
  if (canViewUsers.value || canManageUsers.value) await fetchAllSubjects()
  if (canViewUsers.value) await fetchUsers()
  if (canManageSystem.value) await fetchReviewConfig()
})
</script>

<template>
  <div class="system-container">
    <el-tabs v-model="activeTab">
      <el-tab-pane v-if="canViewUsers" label="管理员账号" name="admins">
        <div class="toolbar">
          <el-input
            v-model="keyword"
            placeholder="搜索用户名或昵称"
            clearable
            class="search-input"
            @keyup.enter="handleSearch"
            @clear="handleSearch"
          />
          <el-button @click="handleSearch">
            查询
          </el-button>
          <div class="toolbar-right">
            <el-button v-if="canManageUsers" type="primary" @click="openCreateUser">
              新增管理员
            </el-button>
          </div>
        </div>
        <el-table v-loading="loading" :data="users" border stripe>
          <el-table-column prop="username" label="用户名" min-width="140" />
          <el-table-column prop="nickname" label="昵称" min-width="120" />
          <el-table-column label="角色" min-width="180">
            <template #default="{ row }">
              <el-tag v-for="code in row.roles" :key="code" class="role-tag">
                {{ roleName(code) }}
              </el-tag>
            </template>
          </el-table-column>
          <el-table-column label="科目范围" min-width="180" show-overflow-tooltip>
            <template #default="{ row }">
              {{ subjectSummary(row as AdminUser) }}
            </template>
          </el-table-column>
          <el-table-column label="状态" width="110" align="center">
            <template #default="{ row }">
              <el-tag v-if="isLocked(row as AdminUser)" type="danger">
                已锁定
              </el-tag>
              <el-tag v-else :type="row.status === 'ENABLED' ? 'success' : 'info'">
                {{ row.status === "ENABLED" ? "启用" : "停用" }}
              </el-tag>
            </template>
          </el-table-column>
          <el-table-column prop="createdAt" label="创建时间" min-width="180" />
          <el-table-column v-if="canManageUsers" label="操作" width="420" fixed="right">
            <template #default="{ row }">
              <el-button link type="primary" @click="openRoleAssignment(row as AdminUser)">
                分配角色
              </el-button>
              <el-button link type="primary" @click="openSubjectAssignment(row as AdminUser)">
                分配科目
              </el-button>
              <el-button link type="primary" :disabled="row.username === userStore.username" @click="openPasswordReset(row as AdminUser)">
                重置密码
              </el-button>
              <el-button
                v-if="isLocked(row as AdminUser)"
                link
                type="warning"
                @click="unlockUser(row as AdminUser)"
              >
                解锁
              </el-button>
              <el-button
                link
                type="warning"
                :disabled="row.username === userStore.username"
                @click="forceLogout(row as AdminUser)"
              >
                强制下线
              </el-button>
              <el-button
                link
                :type="row.status === 'ENABLED' ? 'danger' : 'success'"
                :disabled="row.username === userStore.username"
                @click="toggleStatus(row as AdminUser)"
              >
                {{ row.status === "ENABLED" ? "停用" : "启用" }}
              </el-button>
            </template>
          </el-table-column>
          <template #empty>
            <el-empty description="暂无管理员账号" />
          </template>
        </el-table>
        <div class="pagination">
          <el-pagination
            v-model:current-page="page"
            v-model:page-size="size"
            :total="total"
            :page-sizes="[10, 20, 50]"
            layout="total, sizes, prev, pager, next"
            @current-change="fetchUsers"
            @size-change="handleSearch"
          />
        </div>
      </el-tab-pane>

      <el-tab-pane v-if="canManageRoles" label="角色管理" name="roles">
        <div class="toolbar">
          <div class="toolbar-right">
            <el-button type="primary" @click="openCreateRole">
              新增角色
            </el-button>
          </div>
        </div>
        <el-table :data="roles" border>
          <el-table-column prop="code" label="角色标识" min-width="150" />
          <el-table-column prop="name" label="角色名称" min-width="140" />
          <el-table-column prop="description" label="描述" min-width="180" show-overflow-tooltip />
          <el-table-column label="状态" width="100" align="center">
            <template #default="{ row }">
              <el-tag :type="row.status === 'ENABLED' ? 'success' : 'info'">
                {{ row.status === "ENABLED" ? "启用" : "停用" }}
              </el-tag>
            </template>
          </el-table-column>
          <el-table-column label="权限数量" width="110" align="center">
            <template #default="{ row }">
              {{ row.permissions.length }}
            </template>
          </el-table-column>
          <el-table-column label="权限标识" min-width="280">
            <template #default="{ row }">
              <el-tag v-for="permission in row.permissions" :key="permission.id" class="role-tag">
                {{ permission.code }}
              </el-tag>
            </template>
          </el-table-column>
          <el-table-column label="操作" width="300" fixed="right">
            <template #default="{ row }">
              <el-button link type="primary" @click="openEditRole(row as Role)">
                编辑
              </el-button>
              <el-button
                link
                type="primary"
                :disabled="row.code === 'super_admin'"
                @click="openPermissionEditor(row as Role)"
              >
                配置权限
              </el-button>
              <el-button
                link
                :type="row.status === 'ENABLED' ? 'warning' : 'success'"
                :disabled="row.code === 'super_admin'"
                @click="toggleRoleStatus(row as Role)"
              >
                {{ row.status === "ENABLED" ? "停用" : "启用" }}
              </el-button>
              <el-button
                link
                type="danger"
                :disabled="row.code === 'super_admin'"
                @click="removeRole(row as Role)"
              >
                删除
              </el-button>
            </template>
          </el-table-column>
        </el-table>
      </el-tab-pane>

      <el-tab-pane v-if="canManageRoles" label="权限管理" name="permissions">
        <div class="toolbar">
          <el-input
            v-model="permissionKeyword"
            placeholder="搜索权限名称、标识或模块"
            clearable
            class="search-input"
            @keyup.enter="handlePermissionSearch"
            @clear="handlePermissionSearch"
          />
          <el-button @click="handlePermissionSearch">
            查询
          </el-button>
          <div class="toolbar-right">
            <el-button type="primary" @click="openCreatePermission">
              新增权限点
            </el-button>
          </div>
        </div>
        <el-table :data="filteredPermissions" border stripe>
          <el-table-column prop="module" label="模块" width="120" />
          <el-table-column prop="name" label="权限名称" min-width="160" />
          <el-table-column prop="code" label="权限标识" min-width="180" />
          <el-table-column label="类型" width="90" align="center">
            <template #default="{ row }">
              <el-tag :type="row.type === 'MENU' ? 'primary' : row.type === 'BUTTON' ? 'success' : 'info'" size="small">
                {{ permissionTypeLabel(row.type) }}
              </el-tag>
            </template>
          </el-table-column>
          <el-table-column prop="sortOrder" label="排序" width="80" align="center" />
          <el-table-column prop="description" label="描述" min-width="180" show-overflow-tooltip />
          <el-table-column label="状态" width="100" align="center">
            <template #default="{ row }">
              <el-tag :type="row.status === 'ENABLED' ? 'success' : 'info'">
                {{ row.status === "ENABLED" ? "启用" : "停用" }}
              </el-tag>
            </template>
          </el-table-column>
          <el-table-column label="操作" width="240" fixed="right">
            <template #default="{ row }">
              <el-button link type="primary" @click="openEditPermission(row as Permission)">
                编辑
              </el-button>
              <el-button
                link
                :type="row.status === 'ENABLED' ? 'warning' : 'success'"
                @click="togglePermissionStatus(row as Permission)"
              >
                {{ row.status === "ENABLED" ? "停用" : "启用" }}
              </el-button>
              <el-button link type="danger" @click="removePermission(row as Permission)">
                删除
              </el-button>
            </template>
          </el-table-column>
          <template #empty>
            <el-empty description="暂无权限点" />
          </template>
        </el-table>
      </el-tab-pane>

      <el-tab-pane v-if="canManageSystem" label="复习参数" name="review">
        <el-card v-loading="reviewConfigLoading" shadow="never" class="review-config-card">
          <el-form ref="reviewFormRef" :model="reviewForm" :rules="reviewRules" label-width="150px">
            <el-form-item label="最大间隔天数" prop="maxIntervalDays">
              <el-input-number v-model="reviewForm.maxIntervalDays" :min="1" :max="3650" />
              <span class="form-tip">单题复习间隔上限，超出后按上限排期</span>
            </el-form-item>
            <el-form-item label="每日复习上限" prop="dailyLimit">
              <el-input-number v-model="reviewForm.dailyLimit" :min="1" :max="1000" />
              <span class="form-tip">到期队列与外语背诵队列每日最多呈现的题目数</span>
            </el-form-item>
            <el-form-item label="初始难度因子" prop="initialEase">
              <el-input-number v-model="reviewForm.initialEase" :min="1.3" :max="3" :step="0.1" :precision="2" />
              <span class="form-tip">SM-2 初始 EF，范围 1.3 - 3.0</span>
            </el-form-item>
            <el-form-item label="初始间隔天数" prop="initialIntervalDays">
              <el-input-number v-model="reviewForm.initialIntervalDays" :min="1" :max="60" />
              <span class="form-tip">新题首次答对后的复习间隔</span>
            </el-form-item>
            <el-form-item>
              <el-button type="primary" :loading="reviewConfigSubmitting" @click="saveReviewConfig">
                保存参数
              </el-button>
              <span v-if="reviewConfig?.updatedAt" class="form-tip">
                最近更新：{{ reviewConfig.updatedAt }}
              </span>
            </el-form-item>
          </el-form>
        </el-card>
      </el-tab-pane>
    </el-tabs>

    <el-dialog v-model="userDialogVisible" title="新增管理员" width="560px" destroy-on-close>
      <el-form ref="userFormRef" :model="userForm" :rules="userRules" label-width="100px">
        <el-form-item label="用户名" prop="username">
          <el-input v-model.trim="userForm.username" maxlength="64" />
        </el-form-item>
        <el-form-item label="昵称">
          <el-input v-model.trim="userForm.nickname" maxlength="64" />
        </el-form-item>
        <el-form-item label="初始密码" prop="password">
          <el-input v-model="userForm.password" type="password" show-password autocomplete="new-password" />
        </el-form-item>
        <el-form-item label="分配角色" prop="roleIds">
          <el-select v-model="userForm.roleIds" multiple class="w-full">
            <el-option
              v-for="role in roles.filter(item => item.status === 'ENABLED')"
              :key="role.id"
              :label="role.name"
              :value="role.id"
            />
          </el-select>
        </el-form-item>
        <el-form-item label="科目范围">
          <el-select
            v-model="userForm.subjectIds"
            multiple
            filterable
            class="w-full"
            placeholder="不选择则无科目数据权限（超级管理员不受限）"
          >
            <el-option v-for="subject in subjects" :key="subject.id" :label="subject.name" :value="subject.id" />
          </el-select>
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="userDialogVisible = false">
          取消
        </el-button>
        <el-button type="primary" :loading="submitting" @click="submitUser">
          创建
        </el-button>
      </template>
    </el-dialog>

    <el-dialog v-model="roleDialogVisible" title="分配管理员角色" width="480px">
      <el-checkbox-group v-model="roleIds" class="checkbox-list">
        <el-checkbox v-for="role in roles" :key="role.id" :value="role.id" :disabled="role.status !== 'ENABLED'">
          {{ role.name }}（{{ role.code }}）
        </el-checkbox>
      </el-checkbox-group>
      <template #footer>
        <el-button @click="roleDialogVisible = false">
          取消
        </el-button>
        <el-button type="primary" :loading="submitting" :disabled="roleIds.length === 0" @click="saveUserRoles">
          保存
        </el-button>
      </template>
    </el-dialog>

    <el-dialog v-model="subjectDialogVisible" title="分配科目范围" width="520px">
      <p class="dialog-hint">
        非超级管理员仅能访问被授权科目的科目、分类、题目、组卷与统计数据。
      </p>
      <el-select v-model="subjectIds" multiple filterable class="w-full" placeholder="请选择可访问的科目">
        <el-option v-for="subject in subjects" :key="subject.id" :label="subject.name" :value="subject.id" />
      </el-select>
      <template #footer>
        <el-button @click="subjectDialogVisible = false">
          取消
        </el-button>
        <el-button type="primary" :loading="submitting" @click="saveUserSubjects">
          保存
        </el-button>
      </template>
    </el-dialog>

    <el-dialog v-model="passwordDialogVisible" title="重置管理员密码" width="440px">
      <el-input
        v-model="newPassword"
        type="password"
        show-password
        autocomplete="new-password"
        placeholder="请输入 12-72 个字符的新密码"
      />
      <template #footer>
        <el-button @click="passwordDialogVisible = false">
          取消
        </el-button>
        <el-button type="primary" :loading="submitting" @click="savePassword">
          重置
        </el-button>
      </template>
    </el-dialog>

    <el-dialog
      v-model="roleFormDialogVisible"
      :title="editingRoleId == null ? '新增角色' : '编辑角色'"
      width="520px"
      destroy-on-close
    >
      <el-form ref="roleFormRef" :model="roleForm" :rules="roleRules" label-width="90px">
        <el-form-item label="角色标识" prop="code">
          <el-input
            v-model.trim="roleForm.code"
            maxlength="32"
            placeholder="例如 auditor，仅小写字母、数字、下划线"
          />
        </el-form-item>
        <el-form-item label="角色名称" prop="name">
          <el-input v-model.trim="roleForm.name" maxlength="64" />
        </el-form-item>
        <el-form-item label="描述">
          <el-input v-model="roleForm.description" type="textarea" :rows="3" maxlength="255" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="roleFormDialogVisible = false">
          取消
        </el-button>
        <el-button type="primary" :loading="submitting" @click="submitRole">
          保存
        </el-button>
      </template>
    </el-dialog>

    <el-dialog
      v-model="permissionDialogVisible"
      :title="`配置「${selectedRole?.name ?? ''}」的权限`"
      width="680px"
      destroy-on-close
    >
      <el-tree
        ref="permissionTreeRef"
        :data="permissionTreeData"
        node-key="id"
        show-checkbox
        default-expand-all
      >
        <template #default="{ data }">
          <span :class="{ 'disabled-node': data.status === 'DISABLED' }">
            {{ data.label }}
            <el-tag v-if="data.type" size="small" class="tree-tag">
              {{ permissionTypeLabel(data.type) }}
            </el-tag>
          </span>
        </template>
      </el-tree>
      <template #footer>
        <el-button @click="permissionDialogVisible = false">
          取消
        </el-button>
        <el-button type="primary" :loading="submitting" @click="saveRolePermissions">
          保存权限
        </el-button>
      </template>
    </el-dialog>

    <el-dialog
      v-model="permissionFormDialogVisible"
      :title="editingPermissionId == null ? '新增权限点' : '编辑权限点'"
      width="560px"
      destroy-on-close
    >
      <el-form ref="permissionFormRef" :model="permissionForm" :rules="permissionRules" label-width="90px">
        <el-form-item label="权限标识" prop="code">
          <el-input v-model.trim="permissionForm.code" maxlength="64" placeholder="例如 question:view" />
        </el-form-item>
        <el-form-item label="权限名称" prop="name">
          <el-input v-model.trim="permissionForm.name" maxlength="64" />
        </el-form-item>
        <el-form-item label="所属模块" prop="module">
          <el-input v-model.trim="permissionForm.module" maxlength="32" placeholder="例如 题库" />
        </el-form-item>
        <el-form-item label="权限类型" prop="type">
          <el-select v-model="permissionForm.type" class="w-full">
            <el-option
              v-for="option in permissionTypeOptions"
              :key="option.value"
              :label="option.label"
              :value="option.value"
            />
          </el-select>
        </el-form-item>
        <el-form-item label="排序">
          <el-input-number v-model="permissionForm.sortOrder" :min="0" :max="9999" />
        </el-form-item>
        <el-form-item label="描述">
          <el-input v-model="permissionForm.description" type="textarea" :rows="3" maxlength="255" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="permissionFormDialogVisible = false">
          取消
        </el-button>
        <el-button type="primary" :loading="submitting" @click="submitPermission">
          保存
        </el-button>
      </template>
    </el-dialog>
  </div>
</template>

<style lang="scss" scoped>
.system-container {
  .toolbar {
    display: flex;
    align-items: center;
    gap: 8px;
    margin-bottom: 12px;
  }
  .search-input {
    width: 260px;
  }
  .toolbar-right {
    margin-left: auto;
  }
  .pagination {
    display: flex;
    justify-content: flex-end;
    margin-top: 12px;
  }
  .role-tag {
    margin: 2px 4px 2px 0;
  }
  .checkbox-list {
    display: flex;
    flex-direction: column;
    gap: 12px;
  }
  .dialog-hint {
    margin: 0 0 12px;
    color: var(--el-text-color-secondary);
    font-size: 13px;
  }
  .disabled-node {
    color: var(--el-text-color-disabled);
    text-decoration: line-through;
  }
  .tree-tag {
    margin-left: 6px;
  }
  .w-full {
    width: 100%;
  }
  .review-config-card {
    max-width: 760px;
  }
  .form-tip {
    margin-left: 12px;
    color: var(--el-text-color-secondary);
    font-size: 12px;
  }
}
</style>
