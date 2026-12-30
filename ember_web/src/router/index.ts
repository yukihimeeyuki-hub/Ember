import type { RouteRecordRaw } from "vue-router"
import { createRouter } from "vue-router"
import { DASHBOARD_PATH, REDIRECT_PATH, routerConfig } from "@/router/config"
import { registerNavigationGuard } from "@/router/guard"
import { flatMultiLevelRoutes } from "./helper"

const Layouts = () => import("@/layouts/index.vue")

/**
 * @name 常驻路由
 * @description 除了 redirect/403/404/login 等隐藏页面，其他页面建议设置唯一的 Name 属性
 */
export const constantRoutes: RouteRecordRaw[] = [
  {
    path: REDIRECT_PATH,
    component: Layouts,
    meta: {
      hidden: true
    },
    children: [
      {
        path: ":path(.*)",
        component: () => import("@/pages/redirect/index.vue")
      }
    ]
  },
  {
    path: "/403",
    component: () => import("@/pages/error/403.vue"),
    meta: {
      hidden: true
    }
  },
  {
    path: "/404",
    component: () => import("@/pages/error/404.vue"),
    meta: {
      hidden: true
    },
    alias: "/:pathMatch(.*)*"
  },
  {
    path: "/login",
    component: () => import("@/pages/login/index.vue"),
    meta: {
      hidden: true
    }
  },
  {
    path: "/",
    component: Layouts,
    redirect: DASHBOARD_PATH,
    children: [
      {
        path: "dashboard",
        component: () => import("@/pages/dashboard/index.vue"),
        name: "Dashboard",
        meta: {
          title: "工作台",
          elIcon: "HomeFilled",
          affix: true
        }
      }
    ]
  }
]

/**
 * @name 动态路由
 * @description 用来放置有权限 (roles / permissions 属性) 的路由
 * @description 必须带有唯一的 Name 属性
 */
export const dynamicRoutes: RouteRecordRaw[] = [
  {
    path: "/subject",
    component: Layouts,
    redirect: "/subject/list",
    name: "Subject",
    meta: {
      title: "科目管理",
      elIcon: "Notebook",
      alwaysShow: true,
      permissions: ["subject:manage"]
    },
    children: [
      {
        path: "list",
        component: () => import("@/pages/subject/index.vue"),
        name: "SubjectList",
        meta: {
          title: "科目列表",
          keepAlive: true,
          permissions: ["subject:manage"]
        }
      }
    ]
  },
  {
    path: "/analytics",
    component: Layouts,
    redirect: "/analytics/overview",
    name: "Analytics",
    meta: {
      title: "数据统计",
      elIcon: "DataAnalysis",
      alwaysShow: true,
      permissions: ["analytics:view"]
    },
    children: [
      {
        path: "overview",
        component: () => import("@/pages/analytics/index.vue"),
        name: "AnalyticsOverview",
        meta: {
          title: "学习数据",
          permissions: ["analytics:view"]
        }
      }
    ]
  },
  {
    path: "/question",
    component: Layouts,
    redirect: "/question/list",
    name: "Question",
    meta: {
      title: "题库管理",
      elIcon: "Collection",
      alwaysShow: true,
      permissions: ["question:view"]
    },
    children: [
      {
        path: "list",
        component: () => import("@/pages/question/index.vue"),
        name: "QuestionList",
        meta: {
          title: "题目列表",
          keepAlive: true,
          permissions: ["question:view"]
        }
      },
      {
        path: "practice",
        component: () => import("@/pages/question/practice.vue"),
        name: "QuestionPractice",
        meta: {
          title: "随机练习",
          permissions: ["question:view"]
        }
      }
    ]
  },
  {
    path: "/audit",
    component: Layouts,
    redirect: "/audit/logs",
    name: "Audit",
    meta: {
      title: "操作日志",
      elIcon: "Document",
      alwaysShow: true,
      permissions: ["log:view"]
    },
    children: [
      {
        path: "logs",
        component: () => import("@/pages/audit/index.vue"),
        name: "AuditLogs",
        meta: {
          title: "日志查询",
          permissions: ["log:view"]
        }
      }
    ]
  },
  {
    path: "/category",
    component: Layouts,
    redirect: "/category/list",
    name: "Category",
    meta: {
      title: "分类管理",
      elIcon: "Files",
      alwaysShow: true,
      permissions: ["category:manage"]
    },
    children: [
      {
        path: "list",
        component: () => import("@/pages/category/index.vue"),
        name: "CategoryList",
        meta: {
          title: "分类列表",
          permissions: ["category:manage"]
        }
      }
    ]
  },
  {
    path: "/system",
    component: Layouts,
    redirect: "/system/settings",
    name: "System",
    meta: {
      title: "系统管理",
      elIcon: "Setting",
      alwaysShow: true,
      permissions: ["user:view", "role:manage", "system:manage"]
    },
    children: [
      {
        path: "settings",
        component: () => import("@/pages/system/index.vue"),
        name: "SystemSettings",
        meta: {
          title: "账号与权限",
          permissions: ["user:view", "role:manage", "system:manage"]
        }
      }
    ]
  }
]

/** 路由实例 */
export const router = createRouter({
  history: routerConfig.history,
  routes: routerConfig.thirdLevelRouteCache ? flatMultiLevelRoutes(constantRoutes) : constantRoutes
})

/** 重置路由 */
export function resetRouter() {
  try {
    // 注意：所有动态路由路由必须带有 Name 属性，否则可能会不能完全重置干净
    router.getRoutes().forEach((route) => {
      const { name, meta } = route
      if (name && (meta.roles?.length || meta.permissions?.length)) {
        router.hasRoute(name) && router.removeRoute(name)
      }
    })
  } catch {
    // 强制刷新浏览器也行，只是交互体验不是很好
    location.reload()
  }
}

// 注册路由导航守卫
registerNavigationGuard(router)
