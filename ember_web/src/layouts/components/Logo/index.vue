<script lang="ts" setup>
import { useLayoutMode } from "@@/composables/useLayoutMode"

interface Props {
  collapse?: boolean
}

const { collapse = true } = defineProps<Props>()

const { isTop } = useLayoutMode()

const title = import.meta.env.VITE_APP_TITLE
</script>

<template>
  <div class="layout-logo-container" :class="{ 'collapse': collapse, 'layout-mode-top': isTop }">
    <router-link to="/">
      <span class="layout-logo-mark">智</span>
      <span v-if="!collapse" class="layout-logo-text">{{ title }}</span>
    </router-link>
  </div>
</template>

<style lang="scss" scoped>
.layout-logo-container {
  position: relative;
  width: 100%;
  height: var(--v3-header-height);
  display: flex;
  justify-content: center;
  overflow: hidden;
  a {
    display: flex;
    align-items: center;
    gap: 8px;
    text-decoration: none;
    .layout-logo-mark {
      display: inline-flex;
      justify-content: center;
      align-items: center;
      width: 32px;
      height: 32px;
      border-radius: 10px;
      background: linear-gradient(135deg, var(--el-color-primary), var(--el-color-primary-light-3));
      color: #fff;
      font-weight: 600;
      font-size: 16px;
      flex-shrink: 0;
    }
    .layout-logo-text {
      font-size: 16px;
      font-weight: 600;
      color: var(--el-text-color-primary);
      white-space: nowrap;
    }
  }
}

.layout-mode-top {
  height: var(--v3-navigationbar-height);
}
</style>
