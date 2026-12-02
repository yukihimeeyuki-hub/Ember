<script lang="ts" setup>
import type { FormInstance, FormRules } from "element-plus"
import type { AdminUser, Permission, Role } from "@@/apis/admin/type"
import {
  createAdminUserApi,
  getAdminUsersApi,
  getPermissionsApi,
  getRolesApi,
  resetAdminPasswordApi,
  updateAdminRolesApi,
  updateAdminStatusApi,
  updateRolePermissionsApi
} from "@@/apis/admin"
import { ElMessage, ElMessageBox } from "element-plus"
import { useUserStore } from "@/pinia/stores/user"

const userStore = useUserStore()
const activeTab = ref("admins")
const loading = ref(false)
const submitting = ref(false)
const users = ref<AdminUser[]>([])
const roles = ref<Role[]>([])
const permissions = ref<Permission[]>([])
const keyword = ref("")
const page = ref(1)
const size = ref(10)
const total = ref(0)
const userDialogVisible = ref(false)
const roleDialogVisible = ref(false)
const passwordDialogVisible = ref(false)
const permissionDialogVisible = ref(false)
const selectedUser = ref<AdminUser | null>(null)
const selectedRole = ref<Role | null>(null)
const userFormRef = useTemplateRef<FormInstance>("userFormRef")
const userForm = reactive({
  username: "",
  nickname: "",
  password: "",
  roleIds: [] as number[]
})
const roleIds = ref<number[]>([])
const permissionIds = ref<number[]>([])
const newPassword = ref("")

const userRules: FormRules = {
  username: [{ required: true, message: "请输入用户名", trigger: "blur" }],
  password: [
    { required: true, message: "请输入初始密码", trigger: "blur" },
    { min: 12, max: 72, message: "密码长度需为 12-72 个字符", trigger: "blur" }
  ],
  roleIds: [{ type: "array", required: true, min: 1, message: "请至少分配一个角色", trigger: "change" }]
}

const groupedPermissions = computed(() => {
  const grouped = new Map<string, Permission[]>()
  for (const permission of permissions.value) {
    const items = grouped.get(permission.module) ?? []
    items.push(permission)
    grouped.set(permission.module, items)
  }
  return [...grouped.entries()]
})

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

async function fetchAccessData() {
  const [roleResult, permissionResult] = await Promise.all([getRolesApi(), getPermissionsApi()])
  roles.value = roleResult.data
  permissions.value = permissionResult.data
}

function openCreateUser() {
  userForm.username = ""
  userForm.nickname = ""
  userForm.password = ""
  userForm.roleIds = []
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
    ElMessage.success("管理员角色已更新")
    roleDialogVisible.value = false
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
    ElMessage.success("密码已重置")
    passwordDialogVisible.value = false
  } finally {
    submitting.value = false
  }
}

function openPermissionEditor(role: Role) {
  selectedRole.value = role
  permissionIds.value = role.permissions.map(permission => permission.id)
  permissionDialogVisible.value = true
}

async function saveRolePermissions() {
  if (!selectedRole.value) return
  submitting.value = true
  try {
    const { data } = await updateRolePermissionsApi(selectedRole.value.id, permissionIds.value)
    const index = roles.value.findIndex(role => role.id === data.id)
    if (index >= 0) roles.value[index] = data
    ElMessage.success("角色权限已更新")
    permissionDialogVisible.value = false
  } finally {
    submitting.value = false
  }
}

function handleSearch() {
  page.value = 1
  fetchUsers()
}

onMounted(async () => {
  await Promise.all([fetchUsers(), fetchAccessData()])
})
</script>

<template>
  <div class="system-container">
    <el-tabs v-model="activeTab">
      <el-tab-pane label="管理员账号" name="admins">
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
            <el-button type="primary" @click="openCreateUser">
              新增管理员
            </el-button>
          </div>
        </div>
        <el-table v-loading="loading" :data="users" border stripe>
          <el-table-column prop="username" label="用户名" min-width="150" />
          <el-table-column prop="nickname" label="昵称" min-width="140" />
          <el-table-column label="角色" min-width="200">
            <template #default="{ row }">
              <el-tag v-for="code in row.roles" :key="code" class="role-tag">
                {{ roles.find(role => role.code === code)?.name ?? code }}
              </el-tag>
            </template>
          </el-table-column>
          <el-table-column label="状态" width="100" align="center">
            <template #default="{ row }">
              <el-tag :type="row.status === 'ENABLED' ? 'success' : 'info'">
                {{ row.status === "ENABLED" ? "启用" : "停用" }}
              </el-tag>
            </template>
          </el-table-column>
          <el-table-column prop="createdAt" label="创建时间" min-width="180" />
          <el-table-column label="操作" min-width="230" fixed="right">
            <template #default="{ row }">
              <el-button link type="primary" @click="openRoleAssignment(row as AdminUser)">
                分配角色
              </el-button>
              <el-button link type="primary" :disabled="row.username === userStore.username" @click="openPasswordReset(row as AdminUser)">
                重置密码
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

      <el-tab-pane label="角色与权限" name="roles">
        <el-table :data="roles" border>
          <el-table-column prop="code" label="角色标识" width="180" />
          <el-table-column prop="name" label="角色名称" width="160" />
          <el-table-column label="权限数量" width="120" align="center">
            <template #default="{ row }">
              {{ row.permissions.length }}
            </template>
          </el-table-column>
          <el-table-column label="权限标识" min-width="300">
            <template #default="{ row }">
              <el-tag v-for="permission in row.permissions" :key="permission.id" class="role-tag">
                {{ permission.code }}
              </el-tag>
            </template>
          </el-table-column>
          <el-table-column label="操作" width="120" fixed="right">
            <template #default="{ row }">
              <el-button
                link
                type="primary"
                :disabled="row.code === 'super_admin'"
                @click="openPermissionEditor(row as Role)"
              >
                配置权限
              </el-button>
            </template>
          </el-table-column>
        </el-table>
      </el-tab-pane>
      <el-tab-pane label="复习参数" name="review">
        <el-empty description="复习参数将在 SRS 模块实施时开放配置" />
      </el-tab-pane>
    </el-tabs>

    <el-dialog v-model="userDialogVisible" title="新增管理员" width="520px" destroy-on-close>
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
      v-model="permissionDialogVisible"
      :title="`配置「${selectedRole?.name ?? ''}」的权限`"
      width="640px"
      destroy-on-close
    >
      <el-scrollbar max-height="55vh">
        <el-card v-for="[module, items] in groupedPermissions" :key="module" shadow="never" class="permission-card">
          <template #header>
            {{ module }}
          </template>
          <el-checkbox-group v-model="permissionIds">
            <el-checkbox v-for="permission in items" :key="permission.id" :value="permission.id">
              {{ permission.name }}（{{ permission.code }}）
            </el-checkbox>
          </el-checkbox-group>
        </el-card>
      </el-scrollbar>
      <template #footer>
        <el-button @click="permissionDialogVisible = false">
          取消
        </el-button>
        <el-button type="primary" :loading="submitting" @click="saveRolePermissions">
          保存权限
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
  .permission-card {
    margin-bottom: 10px;
  }
  .w-full {
    width: 100%;
  }
}
</style>
