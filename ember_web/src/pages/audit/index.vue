<script lang="ts" setup>
import type { AuditLog } from "@@/apis/audit/type"
import { getAuditLogsApi } from "@@/apis/audit"

const loading = ref(false)
const rows = ref<AuditLog[]>([])
const keyword = ref("")
const method = ref("")
const statusCode = ref<number | undefined>()
const dateRange = ref<[Date, Date] | null>(null)
const page = ref(1)
const size = ref(20)
const total = ref(0)

async function fetchLogs() {
  loading.value = true
  try {
    const { data } = await getAuditLogsApi({
      keyword: keyword.value || undefined,
      method: method.value || undefined,
      statusCode: statusCode.value,
      from: dateRange.value?.[0].toISOString(),
      to: dateRange.value?.[1].toISOString(),
      page: page.value,
      size: size.value
    })
    rows.value = data.items
    total.value = data.total
  } finally {
    loading.value = false
  }
}

function search() {
  page.value = 1
  fetchLogs()
}

function formatTime(value: string) {
  return new Date(value).toLocaleString()
}

onMounted(fetchLogs)
</script>

<template>
  <div class="audit-container">
    <el-card shadow="never">
      <div class="toolbar">
        <el-input
          v-model="keyword"
          placeholder="搜索用户名、接口路径或 IP"
          clearable
          class="keyword-input"
          @keyup.enter="search"
          @clear="search"
        />
        <el-select v-model="method" clearable placeholder="请求方法" class="filter-select">
          <el-option v-for="item in ['POST', 'PUT', 'PATCH', 'DELETE']" :key="item" :label="item" :value="item" />
        </el-select>
        <el-select v-model="statusCode" clearable placeholder="响应状态" class="filter-select">
          <el-option v-for="item in [200, 400, 401, 403, 404, 409, 500]" :key="item" :label="String(item)" :value="item" />
        </el-select>
        <el-date-picker
          v-model="dateRange"
          type="datetimerange"
          range-separator="至"
          start-placeholder="开始时间"
          end-placeholder="结束时间"
          class="date-filter"
        />
        <el-button type="primary" @click="search">
          查询
        </el-button>
      </div>

      <el-table v-loading="loading" :data="rows" border stripe>
        <el-table-column prop="createdAt" label="时间" min-width="180">
          <template #default="{ row }">
            {{ formatTime(row.createdAt) }}
          </template>
        </el-table-column>
        <el-table-column prop="username" label="操作人" width="140" />
        <el-table-column prop="method" label="方法" width="100" align="center" />
        <el-table-column prop="path" label="接口路径" min-width="260" show-overflow-tooltip />
        <el-table-column label="结果" width="100" align="center">
          <template #default="{ row }">
            <el-tag :type="row.statusCode < 400 ? 'success' : 'danger'">
              {{ row.statusCode }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="clientIp" label="客户端 IP" width="150" />
        <el-table-column prop="userAgent" label="客户端" min-width="220" show-overflow-tooltip />
        <template #empty>
          <el-empty description="暂无操作记录" />
        </template>
      </el-table>

      <div class="pagination">
        <el-pagination
          v-model:current-page="page"
          v-model:page-size="size"
          :total="total"
          :page-sizes="[20, 50, 100]"
          layout="total, sizes, prev, pager, next"
          @current-change="fetchLogs"
          @size-change="search"
        />
      </div>
    </el-card>
  </div>
</template>

<style lang="scss" scoped>
.audit-container {
  .toolbar {
    display: flex;
    flex-wrap: wrap;
    gap: 8px;
    margin-bottom: 12px;
  }
  .keyword-input {
    width: 280px;
  }
  .filter-select {
    width: 140px;
  }
  .date-filter {
    width: 360px;
  }
  .pagination {
    display: flex;
    justify-content: flex-end;
    margin-top: 12px;
  }
}
</style>
