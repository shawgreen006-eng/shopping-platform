<script setup>
import { ref, watch } from 'vue'
import { useRoute, RouterLink } from 'vue-router'
import { addToCart, formatPrice } from '../cart'
import { recentlyAddedId, showCartFeedback } from '../cartFeedback'

const route = useRoute()
const product = ref(null)
const loading = ref(true)
const error = ref('')

async function loadProduct() {
  loading.value = true
  error.value = ''
  product.value = null
  try {
    // 当前后端提供商品列表接口；以后可改成按 ID 查询的详情接口。
    const response = await fetch('/api/products')
    if (!response.ok) throw new Error('请求失败')
    const products = await response.json()
    product.value = products.find(item => String(item.id) === String(route.params.id)) || null
    if (!product.value) error.value = '这件商品不存在或已下架。'
  } catch {
    error.value = '商品加载失败，请检查 Java 后端和 MySQL 是否正在运行。'
  } finally {
    loading.value = false
  }
}

function add() {
  showCartFeedback(product.value, addToCart(product.value))
}

watch(() => route.params.id, loadProduct, { immediate: true })
</script>

<template>
  <section class="content-width">
    <RouterLink to="/" class="secondary-link">← 返回商品列表</RouterLink>
    <p v-if="loading" class="status top-gap">正在加载商品……</p>
    <p v-else-if="error" class="status error top-gap">{{ error }}</p>
    <div v-else-if="product" class="detail">
      <div class="detail-image">
        <img v-if="product.imageUrl" :src="product.imageUrl" :alt="product.name" />
        <span v-else>暂无图片</span>
      </div>
      <div class="detail-info">
        <p class="eyebrow">{{ product.category || '其他' }}</p>
        <h1>{{ product.name }}</h1>
        <p class="description">{{ product.description || '精选生活好物。' }}</p>
        <p class="price">¥{{ formatPrice(product.price) }}</p>
        <p class="muted">库存 {{ product.stock }} 件</p>
        <button type="button" class="primary-button" :class="{ added: recentlyAddedId === product.id }" :disabled="product.stock <= 0 || recentlyAddedId === product.id" @click="add">
          {{ product.stock <= 0 ? '已售罄' : recentlyAddedId === product.id ? '✓ 已加入购物车' : '加入购物车' }}
        </button>
      </div>
    </div>
  </section>
</template>

<style scoped>
.top-gap { margin-top: 25px; }
.detail { display: grid; grid-template-columns: minmax(0, 1.1fr) minmax(0, 1fr); gap: 50px; margin-top: 25px; padding: 32px; border-radius: 18px; background: white; }
.detail-image { display: flex; align-items: center; justify-content: center; min-height: 400px; overflow: hidden; border-radius: 14px; background: #f4f2ed; color: #87958d; }
.detail-image img { width: 100%; height: 100%; max-height: 520px; object-fit: contain; }
.detail-info { padding: 25px 5px; }
h1 { margin: 0 0 20px; font-size: clamp(34px, 4vw, 52px); }
.description { color: #617168; line-height: 1.8; }
.price { margin: 32px 0 8px; color: #224e38; font-size: 34px; font-weight: 800; }
.detail-info .primary-button { margin-top: 24px; min-width: 190px; }
.detail-info .primary-button.added { background: #438467; opacity: 1; animation: added-pulse .4s ease-out; }
@keyframes added-pulse { 50% { transform: scale(1.035); } }
@media (prefers-reduced-motion: reduce) { .detail-info .primary-button.added { animation: none; } }
@media (max-width: 780px) { .detail { grid-template-columns: 1fr; gap: 12px; padding: 20px; } .detail-image { min-height: 260px; } .detail-info { padding: 16px 4px; } }
</style>
