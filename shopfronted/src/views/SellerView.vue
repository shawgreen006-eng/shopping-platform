<script setup>
import { ref, onMounted } from 'vue'
import { RouterLink, RouterView } from 'vue-router'
import { currentUser } from '../account'

const authorized = ref(false)
const message = ref('正在验证身份……')

const menus = [
  { name: '数据概览', path: '/seller' },
  { name: '商品管理', path: '/seller/products' },
  { name: '分类管理', path: '/seller/categories' },
  { name: '订单管理', path: '/seller/orders' },
  { name: '销售统计', path: '/seller/statistics' }
]

onMounted(async () => {
  try {
    const response = await fetch('/api/seller/check')

    if (response.ok) {
      authorized.value = true
      message.value = await response.text()
    } else if (response.status === 401) {
      message.value = '请先登录'
    } else if (response.status === 403) {
      message.value = '你没有销售管理权限'
    } else {
      message.value = '服务器异常'
    }
  } catch {
    message.value = '无法连接后端服务器'
  }
})
</script>

<template>
  <div v-if="authorized" class="seller-layout">

    <!-- 左侧导航栏 -->
    <aside class="sidebar">

      <div class="logo">
        <h2>好物商店</h2>
        <p>GOOD CAMPUS LIFE</p>
      </div>

      <nav class="menu">
        <RouterLink
          v-for="item in menus"
          :key="item.path"
          :to="item.path"
          class="menu-item"
          exact-active-class="active"
        >
          {{ item.name }}
        </RouterLink>
      </nav>

      <RouterLink to="/" class="back-home">
        ← 返回商城
      </RouterLink>

    </aside>

    <!-- 右侧主体 -->
    <div class="seller-main">

      <!-- 顶部导航栏 -->
      <header class="seller-header">
        <h2>销售管理系统</h2>

        <div class="user-info">
          {{ currentUser?.displayName || '销售人员' }}
        </div>
      </header>

      <!-- 动态内容区域 -->
      <div class="seller-content">
        <RouterView />
      </div>

    </div>

  </div>

  <!-- 权限验证失败 -->
  <div v-else class="permission-message">
    <h2>{{ message }}</h2>

    <RouterLink to="/account">
      前往登录
    </RouterLink>
  </div>
</template>

<style scoped>
.seller-layout {
  display: flex;
  min-height: 100vh;
  background: #f3f6f9;
}

.sidebar {
  /* 保留原有栏宽，让菜单跟随视口，短屏可单独滚动 */
  position: sticky;
  top: 0;
  align-self: flex-start;
  height: 100vh;
  height: 100dvh;
  overflow-y: auto;
  z-index: 2;
  width: 230px;
  flex-shrink: 0;
  background: #142f35;
  color: white;
  display: flex;
  flex-direction: column;
  padding: 24px 15px;
}

.logo {
  text-align: center;
  margin-bottom: 40px;
}

.logo h2 {
  margin: 0;
  font-size: 26px;
}

.logo p {
  font-size: 11px;
  letter-spacing: 2px;
  color: #8edbd3;
}

.menu {
  display: flex;
  flex-direction: column;
  gap: 8px;
}

.menu-item {
  display: block;
  padding: 15px 22px;
  color: #c4d6d8;
  text-decoration: none;
  border-radius: 8px;
  transition: 0.2s;
}

.menu-item:hover {
  background: #23474d;
  color: white;
}

.menu-item.active {
  background: #079e98;
  color: white;
  font-weight: bold;
}

.back-home {
  margin-top: auto;
  padding: 15px;
  color: #a9c7ca;
  text-decoration: none;
}

.seller-main {
  flex: 1;
  min-width: 0;
}

.seller-header {
  height: 75px;
  background: white;
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 0 30px;
  border-bottom: 1px solid #e5eaed;
}

.seller-header h2 {
  font-size: 20px;
}

.user-info {
  color: #008e88;
  font-weight: bold;
}

.seller-content {
  padding: 30px;
}

.permission-message {
  text-align: center;
  padding: 100px 20px;
}

@media (max-width: 768px) {
  .seller-layout {
    flex-direction: column;
  }

  .sidebar {
    position: static;
    height: auto;
    width: 100%;
    padding: 15px;
  }

  .logo {
    margin-bottom: 15px;
  }

  .menu {
    flex-direction: row;
    overflow-x: auto;
  }

  .menu-item {
    white-space: nowrap;
    padding: 10px 14px;
  }

  .back-home {
    margin-top: 10px;
  }

  .seller-content {
    padding: 16px;
  }

  .seller-header {
    padding: 0 16px;
  }
}
</style>
