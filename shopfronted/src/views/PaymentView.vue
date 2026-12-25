<script setup>
import { ref, watch } from 'vue'
import { RouterLink, useRoute } from 'vue-router'
import { accountReady, currentUser, cancelOrder, getOrder, simulatePayment } from '../account'
import { formatPrice } from '../cart'

const route = useRoute()
const order = ref(null)
const loading = ref(true)
const pending = ref(false)
const error = ref('')

async function loadOrder() {
  if (!accountReady.value) return
  loading.value = false
  if (!currentUser.value) return
  loading.value = true
  error.value = ''
  try {
    order.value = await getOrder(route.params.id)
  } catch (cause) {
    error.value = cause.message
  } finally {
    loading.value = false
  }
}

async function completePayment() {
  pending.value = true
  error.value = ''
  try {
    order.value = await simulatePayment(order.value.id)
  } catch (cause) {
    error.value = cause.message
  } finally {
    pending.value = false
  }
}

async function cancel() {
  pending.value = true
  error.value = ''
  try {
    order.value = await cancelOrder(order.value.id)
  } catch (cause) {
    error.value = cause.message
  } finally {
    pending.value = false
  }
}

watch([accountReady, currentUser, () => route.params.id], loadOrder, { immediate: true })
</script>

<template>
  <section class="content-width payment-page">
    <RouterLink to="/account/orders" class="secondary-link">← 我的订单</RouterLink>
    <p class="eyebrow">DEMO CHECKOUT</p>
    <h1>模拟支付</h1>
    <p class="notice">课程演示功能：点击按钮只会更新本站订单状态和库存，不会向任何账户扣款。请勿填写银行卡信息。</p>

    <p v-if="!accountReady || loading" class="status">正在加载订单……</p>
    <div v-else-if="!currentUser" class="payment-card">
      <p>请先登录，才能查看这笔订单。</p>
      <RouterLink :to="`/account?redirect=${encodeURIComponent(route.fullPath)}`" class="primary-button">去登录</RouterLink>
    </div>
    <p v-else-if="error && !order" class="status error" role="alert">{{ error }}</p>
    <div v-else-if="order" class="payment-card">
      <div class="order-heading"><h2>订单 #{{ order.id }}</h2><strong>{{ order.status === 'PENDING_PAYMENT' ? '待模拟支付' : order.status === 'PAID' ? '模拟支付成功' : order.status === 'CANCELLED' ? '已取消' : order.status === 'SHIPPED' ? '已发货' : order.status === 'ARRIVED' ? '已到货' : order.status === 'COMPLETED' ? '已完成' : '已确认（旧版演示）' }}</strong></div>
      <div v-for="item in order.items" :key="item.productId" class="payment-item">
        <RouterLink :to="`/products/${item.productId}`"><img v-if="item.imageUrl" :src="item.imageUrl" :alt="item.productName" /></RouterLink>
        <span>{{ item.productName }} × {{ item.quantity }}</span>
        <strong>¥{{ formatPrice(item.unitPrice * item.quantity) }}</strong>
      </div>
      <div class="payment-total"><span>应付金额</span><strong>¥{{ formatPrice(order.total) }}</strong></div>
      <p v-if="error" class="payment-error" role="alert">{{ error }}</p>
      <div v-if="order.status === 'PENDING_PAYMENT'" class="actions">
        <button type="button" class="primary-button" :disabled="pending" @click="completePayment">{{ pending ? '正在处理……' : '确认模拟支付' }}</button>
        <button type="button" class="cancel-button" :disabled="pending" @click="cancel">取消订单</button>
      </div>
      <div v-else class="actions"><RouterLink to="/account/orders" class="primary-button">查看我的订单</RouterLink><RouterLink to="/" class="secondary-link">继续选购</RouterLink></div>
      <p v-if="order.status === 'PENDING_PAYMENT'" class="hint">商品库存会在模拟支付成功时扣减。如果此时库存不足，订单会保留为待支付，您可以稍后重试或取消。</p>
    </div>
  </section>
</template>

<style scoped>
.payment-page { max-width: 860px; }
.payment-page .eyebrow { margin-top: 30px; }
h1 { margin: 0 0 16px; font-size: clamp(34px, 4vw, 44px); }
.notice { padding: 16px 18px; border-radius: 12px; background: #eaf3eb; color: #315c40; line-height: 1.6; }
.payment-card { margin-top: 24px; padding: 28px; border-radius: 18px; background: #fff; }
.order-heading, .payment-item, .payment-total { display: flex; align-items: center; gap: 16px; }
.order-heading { justify-content: space-between; margin-bottom: 12px; }
.order-heading h2 { margin: 0; }
.order-heading strong { color: #2d654b; }
.payment-item { padding: 14px 0; border-bottom: 1px solid #e7ece6; }
.payment-item a { flex: 0 0 72px; width: 72px; height: 72px; overflow: hidden; border-radius: 9px; background: #f4f2ed; }
.payment-item img { width: 100%; height: 100%; object-fit: cover; }
.payment-item strong { margin-left: auto; white-space: nowrap; }
.payment-total { justify-content: space-between; padding: 22px 0; font-size: 20px; }
.payment-total strong { color: #2d654b; font-size: 26px; }
.payment-error { color: #ad4840; }
.actions { display: flex; align-items: center; gap: 18px; flex-wrap: wrap; }
.cancel-button { padding: 12px 18px; border: 1px solid #d7e1d8; border-radius: 10px; background: white; color: #59665c; }
.hint { margin-bottom: 0; color: #748078; font-size: 13px; line-height: 1.6; }
@media (max-width: 580px) { .payment-card { padding: 20px; } .payment-item { gap: 10px; font-size: 14px; } .payment-item a { flex-basis: 56px; width: 56px; height: 56px; } }
</style>
