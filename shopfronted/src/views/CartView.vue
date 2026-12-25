<script setup>
import { ref } from 'vue'
import { RouterLink, useRouter } from 'vue-router'
import { cart, totalCount, totalPrice, changeQuantity, removeFromCart, clearCart, formatPrice } from '../cart'
import { currentUser, placeOrder } from '../account'

const router = useRouter()
const pending = ref(false)
const checkoutError = ref('')

async function checkout() {
  checkoutError.value = ''
  if (!currentUser.value) {
    await router.push('/account?redirect=/cart')
    return
  }
  pending.value = true
  try {
    const order = await placeOrder(cart.value.map(item => ({ productId: item.product.id, quantity: item.quantity })))
    clearCart()
    await router.push(`/payment/${order.id}`)
  } catch (error) {
    checkoutError.value = error.message
  } finally {
    pending.value = false
  }
}
</script>

<template>
  <section class="content-width">
    <RouterLink to="/" class="secondary-link">← 继续选购</RouterLink>
    <div class="heading"><div><p class="eyebrow">YOUR CART</p><h1>我的购物车</h1></div><span class="muted">共 {{ totalCount }} 件</span></div>

    <div v-if="cart.length === 0" class="empty-cart">
      <h2>购物车还是空的</h2>
      <p class="muted">去看看有没有喜欢的商品吧。</p>
      <RouterLink to="/" class="primary-button">浏览商品</RouterLink>
    </div>

    <div v-else class="cart-layout">
      <div class="cart-items">
        <article v-for="item in cart" :key="item.product.id" class="cart-item">
          <RouterLink :to="`/products/${item.product.id}`" class="item-image" :aria-label="`查看${item.product.name}详情`">
            <img v-if="item.product.imageUrl" :src="item.product.imageUrl" :alt="item.product.name" />
            <span v-else>暂无图片</span>
          </RouterLink>
          <div class="item-info">
            <p class="category">{{ item.product.category }}</p>
            <h2><RouterLink :to="`/products/${item.product.id}`">{{ item.product.name }}</RouterLink></h2>
            <p class="muted">单价 ¥{{ formatPrice(item.product.price) }}</p>
            <button type="button" class="remove" @click="removeFromCart(item.product.id)">删除商品</button>
          </div>
          <div class="item-actions">
            <div class="quantity" :aria-label="`${item.product.name}购买数量`">
              <button type="button" :aria-label="`减少${item.product.name}数量`" @click="changeQuantity(item, -1)">−</button>
              <span>{{ item.quantity }}</span>
              <button type="button" :aria-label="`增加${item.product.name}数量`" :disabled="item.quantity >= item.product.stock" @click="changeQuantity(item, 1)">＋</button>
            </div>
            <strong class="subtotal">¥{{ formatPrice(Number(item.product.price) * item.quantity) }}</strong>
          </div>
        </article>
      </div>
      <aside class="summary">
        <h2>订单合计</h2>
        <div class="summary-row"><span>商品数量</span><span>{{ totalCount }} 件</span></div>
        <div class="summary-row total"><span>合计</span><strong>¥{{ formatPrice(totalPrice) }}</strong></div>
        <p class="muted">先生成待支付订单，再进入模拟支付页。不会产生真实付款；支付时后端会重新核对库存。</p>
        <p v-if="checkoutError" class="checkout-error" role="alert">{{ checkoutError }}</p>
        <button type="button" class="primary-button" :disabled="pending" @click="checkout">{{ pending ? '正在提交……' : currentUser ? '生成订单并去模拟支付' : '登录后下单' }}</button>
        <RouterLink to="/" class="continue-link">继续选购</RouterLink>
      </aside>
    </div>
  </section>
</template>

<style scoped>
.heading { display: flex; align-items: end; justify-content: space-between; gap: 15px; margin: 24px 0 28px; }
h1 { margin: 0; font-size: clamp(32px, 4vw, 44px); }
.empty-cart { padding: 65px 25px; border-radius: 18px; background: white; text-align: center; }
.empty-cart h2 { margin: 0; }
.empty-cart .primary-button { margin-top: 18px; }
.cart-layout { display: grid; grid-template-columns: minmax(0, 1fr) 300px; gap: 24px; align-items: start; }
.cart-items { overflow: hidden; border-radius: 18px; background: white; }
.cart-item { display: flex; gap: 20px; align-items: center; padding: 22px; border-bottom: 1px solid #edf0eb; }
.cart-item:last-child { border-bottom: 0; }
.item-image { flex: 0 0 132px; height: 120px; display: flex; align-items: center; justify-content: center; overflow: hidden; border-radius: 12px; background: #f4f2ed; color: #87958d; font-size: 13px; }
.item-image img { width: 100%; height: 100%; object-fit: cover; }
.item-info { min-width: 0; flex: 1; }
.category { margin: 0; color: #477962; font-size: 12px; font-weight: 700; }
.item-info h2 { margin: 8px 0; font-size: 20px; }
.item-info h2 a { text-decoration: none; }
.item-info h2 a:hover { color: #2d654b; }
.item-info .muted { margin: 0 0 13px; font-size: 14px; }
.remove { padding: 0; border: 0; color: #8a5b50; background: none; font-size: 13px; }
.item-actions { display: flex; flex-direction: column; align-items: end; gap: 15px; }
.quantity { display: flex; align-items: center; border: 1px solid #dce3da; border-radius: 9px; }
.quantity button { width: 34px; height: 34px; border: 0; background: none; }
.quantity span { min-width: 30px; text-align: center; }
.subtotal { color: #224e38; font-size: 20px; white-space: nowrap; }
.summary { padding: 26px; border-radius: 18px; background: white; }
.summary h2 { margin: 0 0 22px; font-size: 21px; }
.summary-row { display: flex; justify-content: space-between; gap: 10px; margin: 17px 0; }
.summary-row.total { padding-top: 20px; border-top: 1px solid #e7ece6; font-size: 20px; }
.summary-row.total strong { color: #224e38; }
.summary .muted { font-size: 13px; line-height: 1.6; }
.summary .primary-button { width: 100%; }
.continue-link { display: block; margin-top: 15px; color: #2d654b; text-align: center; text-decoration: none; font-weight: 700; }
.checkout-error { color: #ad4840; font-size: 14px; }
@media (max-width: 900px) { .cart-layout { grid-template-columns: 1fr; } }
@media (max-width: 580px) { .cart-item { align-items: start; flex-wrap: wrap; gap: 14px; } .item-image { flex-basis: 95px; height: 95px; } .item-info { flex-basis: calc(100% - 110px); } .item-actions { width: 100%; flex-direction: row; justify-content: space-between; align-items: center; } }
</style>
