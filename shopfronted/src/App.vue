<script setup>
import { onMounted } from 'vue'
import { RouterLink, RouterView } from 'vue-router'
import { totalCount } from './cart'
import { cartMessage, cartFeedbackSuccess } from './cartFeedback'
import { loadSession, currentUser } from './account'

onMounted(loadSession)
</script>

<template>
  <RouterView v-if="$route.meta.seller" />

  <div v-else class="page" :class="{ storefront: $route.path === '/' }">
    <header v-if="$route.path !== '/'" class="site-header">
      <RouterLink to="/" class="brand">GOOD CAMPUS LIFE <span>好物商店</span></RouterLink>
    </header>
    <main><RouterView /></main>
    <Transition name="toast">
      <div v-if="cartMessage" class="cart-toast" :class="{ warning: !cartFeedbackSuccess }" role="status" aria-live="polite">
        <span class="toast-symbol" aria-hidden="true">{{ cartFeedbackSuccess ? '✓' : '!' }}</span>
        <strong>{{ cartMessage }}</strong>
        <RouterLink v-if="cartFeedbackSuccess" to="/cart">查看购物车</RouterLink>
      </div>
    </Transition>
    <nav class="bottom-nav" aria-label="底部导航">
      <div class="bottom-nav-inner">
        <RouterLink to="/" class="bottom-nav-item">
          <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.8" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true"><path d="M3 10.5 12 3l9 7.5V21h-7v-6h-4v6H3z" /></svg>
          <span>商品</span>
        </RouterLink>
        <RouterLink to="/cart" class="bottom-nav-item">
          <span class="cart-icon-wrap">
            <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.8" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true"><path d="M3 4h2l2.2 11h12l2-8H6" /><circle cx="9" cy="20" r="1" /><circle cx="18" cy="20" r="1" /></svg>
            <span :key="totalCount" class="cart-badge">{{ totalCount }}</span>
          </span>
          <span>购物车</span>
        </RouterLink>
        <RouterLink to="/account" class="bottom-nav-item" :class="{ 'account-active': $route.path.startsWith('/account') }">
          <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.8" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true"><circle cx="12" cy="8" r="4" /><path d="M4.5 21c.5-4 3.1-6 7.5-6s7 2 7.5 6" /></svg>
          <span>{{ currentUser ? '我的' : '登录' }}</span>
        </RouterLink>
      </div>
    </nav>
  </div>
</template>

<style>
* { box-sizing: border-box; }
body { margin: 0; color: #22302c; background: #f6f7f3; font-family: -apple-system, BlinkMacSystemFont, 'Segoe UI', 'PingFang SC', 'Microsoft YaHei', sans-serif; }
button, input { font: inherit; }
button { cursor: pointer; }
button:disabled { cursor: not-allowed; opacity: .55; }
a { color: inherit; }
.page { min-height: 100vh; padding-bottom: calc(86px + env(safe-area-inset-bottom)); }
@media (min-width:961px) {
  .page.storefront { padding-bottom:0 }
  .storefront .bottom-nav { display:none }
  .storefront .cart-toast { bottom:28px; right:74px }
}
.site-header { display: flex; align-items: center; justify-content: space-between; gap: 18px; padding: 18px max(24px, calc((100vw - 1180px) / 2)); background: #fff; border-bottom: 1px solid #e6eae4; }
.brand { font-weight: 900; letter-spacing: .07em; color: #2d654b; text-decoration: none; white-space: nowrap; }
.brand span { margin-left: 10px; color: #263b2d; letter-spacing: 0; }
.bottom-nav { position: fixed; z-index: 20; bottom: 0; left: 0; right: 0; padding: 8px 18px calc(8px + env(safe-area-inset-bottom)); border-top: 1px solid #e1e8df; background: #fff; box-shadow: 0 -8px 30px #1a3c2815; }
.bottom-nav-inner { display: flex; max-width: 480px; margin: 0 auto; }
.bottom-nav-item { flex: 1; display: flex; flex-direction: column; align-items: center; justify-content: center; gap: 3px; min-height: 58px; border-radius: 12px; color: #68776d; font-size: 13px; font-weight: 700; text-decoration: none; }
.bottom-nav-item svg { width: 25px; height: 25px; }
.bottom-nav-item.router-link-exact-active { color: #2d654b; background: #edf5ee; }
.bottom-nav-item.account-active { color: #2d654b; background: #edf5ee; }
.cart-icon-wrap { position: relative; display: inline-flex; }
.cart-badge { position: absolute; top: -9px; right: -15px; display: inline-flex; min-width: 19px; height: 19px; padding: 0 4px; align-items: center; justify-content: center; border-radius: 999px; background: #e16c51; color: white; font-size: 11px; line-height: 1; animation: badge-pop .35s ease-out; }
.cart-toast { position: fixed; z-index: 30; right: 24px; bottom: calc(92px + env(safe-area-inset-bottom)); display: flex; align-items: center; gap: 11px; max-width: calc(100vw - 32px); padding: 14px 17px; border-radius: 13px; color: #fff; background: #24583e; box-shadow: 0 15px 38px #183d2d44; }
.cart-toast.warning { background: #8b5935; }
.cart-toast .toast-symbol { display: grid; place-items: center; flex: 0 0 24px; height: 24px; border-radius: 50%; color: #24583e; background: #d9f1df; font-weight: 900; }
.cart-toast.warning .toast-symbol { color: #8b5935; background: #fff3db; }
.cart-toast strong { font-size: 14px; }
.cart-toast a { margin-left: 7px; color: #fff; white-space: nowrap; font-size: 13px; font-weight: 700; }
.toast-enter-active, .toast-leave-active { transition: opacity .22s ease, transform .22s ease; }
.toast-enter-from, .toast-leave-to { opacity: 0; transform: translateY(18px); }
@keyframes badge-pop { 0% { transform: scale(.55); } 55% { transform: scale(1.35); } 100% { transform: scale(1); } }
.primary-button { display: inline-block; border: 0; border-radius: 10px; padding: 13px 20px; background: #2d654b; color: white; font-weight: 700; text-decoration: none; text-align: center; }
.primary-button:hover:not(:disabled) { background: #23523d; }
.secondary-link { color: #2d654b; font-weight: 700; text-decoration: none; }
.secondary-link:hover { text-decoration: underline; }
.content-width { max-width: 1228px; margin: 0 auto; padding: 48px 24px 90px; }
.eyebrow { margin: 0 0 15px; color: #477962; font-size: 12px; font-weight: 800; letter-spacing: .16em; }
.muted { color: #748078; }
.status { padding: 32px; border-radius: 14px; background: #fff; color: #627169; }
.error { color: #a13c3c; }
@media (max-width: 580px) { .site-header { padding: 15px 20px; } .brand { font-size: 13px; } .brand span { margin-left: 6px; } .content-width { padding: 35px 20px 70px; } .cart-toast { left: 16px; right: 16px; justify-content: center; } }
@media (prefers-reduced-motion: reduce) { .cart-badge { animation: none; } .toast-enter-active, .toast-leave-active { transition: none; } }
</style>
