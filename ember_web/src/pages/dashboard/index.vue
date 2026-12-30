<script lang="ts" setup>
import type { HealthResponseData } from "@@/apis/system"
import { getHealthApi } from "@@/apis/system"
import { useUserStore } from "@/pinia/stores/user"

const router = useRouter()

const userStore = useUserStore()

const quickLinks = computed(() => {
  const entries = [
    { label: "题库管理", path: "/question/list", permission: "question:view" },
    { label: "科目管理", path: "/subject/list", permission: "subject:manage" },
    { label: "分类管理", path: "/category/list", permission: "category:manage" },
    { label: "数据统计", path: "/analytics/overview", permission: "analytics:view" },
    { label: "操作日志", path: "/audit/logs", permission: "log:view" },
    { label: "系统管理", path: "/system/settings", permission: "system:manage" }
  ]
  const superAdmin = userStore.roles.includes("super_admin")
  return entries.filter(entry => superAdmin || userStore.permissions.includes(entry.permission))
})

const stageProgress = [
  { title: "第一阶段 · 基础框架", description: "科目/分类、RBAC 权限、操作审计", type: "success" as const },
  { title: "第二阶段 · 题库核心", description: "题目 CRUD、批量导入、判题与组卷", type: "success" as const },
  { title: "第三阶段 · 外语模块", description: "词汇背诵、翻译评分、SRS 复习", type: "success" as const },
  { title: "第四阶段 · 客户端", description: "学习报告、键盘快捷键、离线缓存", type: "success" as const },
  { title: "第五阶段 · 打磨上线", description: "性能优化、联调测试、灰度发布方案", type: "success" as const }
]

const loading = ref(false)

const health = ref<HealthResponseData>()

const healthError = ref("")

async function loadHealth() {
  loading.value = true
  healthError.value = ""
  try {
    const { data } = await getHealthApi()
    health.value = data
  } catch (error: any) {
    healthError.value = error?.message ?? "无法连接服务端"
  } finally {
    loading.value = false
  }
}

onMounted(loadHealth)
</script>

<template>
  <div class="dashboard-container">
    <el-card shadow="never" class="welcome-card">
      <div class="welcome">
        <div>
          <div class="welcome-title">
            你好，{{ userStore.username || "管理员" }}
          </div>
          <div class="welcome-sub">
            欢迎使用智学刷题系统的后台管理端
          </div>
        </div>
        <el-tag v-for="role in userStore.roles" :key="role" type="primary" effect="plain">
          {{ role }}
        </el-tag>
      </div>
    </el-card>

    <el-row :gutter="16" class="mt-4">
      <el-col :xs="24" :sm="12" :lg="8">
        <el-card v-loading="loading" shadow="never" header="服务端状态">
          <template v-if="health">
            <el-descriptions :column="1" border size="small">
              <el-descriptions-item label="状态">{{ health.status }}</el-descriptions-item>
              <el-descriptions-item label="应用">{{ health.application }}</el-descriptions-item>
              <el-descriptions-item label="版本">{{ health.version }}</el-descriptions-item>
              <el-descriptions-item label="环境">{{ health.env }}</el-descriptions-item>
            </el-descriptions>
          </template>
          <el-alert v-else-if="healthError" :title="healthError" type="error" :closable="false" />
          <el-skeleton v-else :rows="4" animated />
          <el-button class="mt-3" :loading="loading" @click="loadHealth">
            刷新
          </el-button>
        </el-card>
      </el-col>
      <el-col :xs="24" :sm="12" :lg="8">
        <el-card shadow="never" header="当前账号权限">
          <div class="mb-2 text-sm">
            权限标识
          </div>
          <div class="perm-list">
            <el-tag v-for="permission in userStore.permissions" :key="permission" size="small" class="mr-2 mb-2">
              {{ permission }}
            </el-tag>
            <span v-if="!userStore.permissions.length" class="text-xs text-secondary">暂无权限标识</span>
          </div>
        </el-card>
      </el-col>
      <el-col :xs="24" :sm="24" :lg="8">
        <el-card shadow="never" header="阶段进展">
          <el-timeline>
            <el-timeline-item
              v-for="stage in stageProgress"
              :key="stage.title"
              timestamp="已完成"
              :type="stage.type"
            >
              <div class="stage-title">
                {{ stage.title }}
              </div>
              <div class="stage-desc">
                {{ stage.description }}
              </div>
            </el-timeline-item>
          </el-timeline>
        </el-card>
      </el-col>
    </el-row>

    <el-card shadow="never" header="快捷入口" class="mt-4">
      <div class="quick-links">
        <el-button
          v-for="link in quickLinks"
          :key="link.path"
          type="primary"
          plain
          @click="router.push(link.path)"
        >
          {{ link.label }}
        </el-button>
        <span v-if="quickLinks.length === 0" class="text-xs text-secondary">当前账号暂无可访问的管理页面</span>
      </div>
    </el-card>
  </div>
</template>

<style lang="scss" scoped>
.dashboard-container {
  .welcome-card {
    border-radius: 12px;
  }
  .welcome {
    display: flex;
    flex-wrap: wrap;
    align-items: center;
    justify-content: space-between;
    gap: 12px;
    .welcome-title {
      font-size: 20px;
      font-weight: 600;
    }
    .welcome-sub {
      margin-top: 6px;
      color: var(--el-text-color-secondary);
      font-size: 13px;
    }
  }
  .perm-list {
    max-height: 180px;
    overflow: auto;
  }
  .stage-title {
    font-size: 13px;
    font-weight: 600;
  }
  .stage-desc {
    margin-top: 2px;
    color: var(--el-text-color-secondary);
    font-size: 12px;
  }
  .quick-links {
    display: flex;
    flex-wrap: wrap;
    gap: 10px;
  }
  .mt-3 {
    margin-top: 12px;
  }
  .mt-4 {
    margin-top: 16px;
  }
  .mb-2 {
    margin-bottom: 8px;
  }
  .mr-2 {
    margin-right: 8px;
  }
  .text-sm {
    font-size: 13px;
    color: var(--el-text-color-secondary);
  }
  .text-xs {
    font-size: 12px;
  }
  .text-secondary {
    color: var(--el-text-color-secondary);
  }
}
</style>
