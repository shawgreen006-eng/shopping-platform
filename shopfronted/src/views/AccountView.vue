<script setup>
import { computed, ref, watch, onUnmounted } from 'vue'
import { RouterLink, useRoute, useRouter } from 'vue-router'
import { accountReady, accountError, currentUser, closeAccount, send, getOrders, loginAccount, logoutAccount, registerAccount } from '../account'
import { clearCart, formatPrice } from '../cart'

const route = useRoute()
const router = useRouter()
const showingOrders = computed(() => route.path === '/account/orders')
const showingMail = computed(() => route.path === '/account/mail')
const mail = ref([])
const unread = computed(() => mail.value.filter(m=>!m.readAt).length)
const opened = ref(null)
const mailError = ref('')
const fetchingMail = ref(false)
let requestId = 0
async function loadMail() {
  const id = ++requestId
  if (!currentUser.value) return
  fetchingMail.value = true
  mailError.value = ''
  try {
    const res = await fetch('/api/account/mail')
    if (!res.ok) throw new Error()
    const list = await res.json()
    if (id === requestId) mail.value = list
  } catch {
    if (id === requestId) mailError.value = '邮件加载失败，请刷新重试'
  } finally {
    if (id === requestId) fetchingMail.value = false
  }
}
watch([currentUser, showingMail], ([user], previous) => {
  if (user?.id !== previous?.[0]?.id) mail.value = []
  opened.value = null
  loadMail()
}, { immediate:true })
const timer = setInterval(()=>{
  if (!document.hidden && currentUser.value && !fetchingMail.value) loadMail()
}, 30000)
onUnmounted(()=>clearInterval(timer))
async function toggleMail(item) {
  opened.value = opened.value === item.id ? null : item.id
  if (!opened.value || item.readAt) return
  try {
    await send('/api/account/mail/'+item.id+'/read',{})
    item.readAt = true
  } catch {
    mailError.value = '未能标为已读，请重新打开邮件'
  }
}
const mode = ref(route.query.mode === 'register' ? 'register' : 'login')
const email = ref('')
const displayName = ref('')
const password = ref('')
const pending = ref(false)
const message = ref('')
const orders = ref([])
const ordersLoading = ref(false)
const ordersError = ref('')

function statusLabel(status) {
  return {
    PENDING_PAYMENT: '待模拟支付',
    PAID: '已付款，等待发货',
    SHIPPED: '已发货，运输中', ARRIVED: '已到货，待确认',
    COMPLETED: '已完成',
    CANCELLED: '已取消',
    CONFIRMED: '已确认（旧版演示）',
  }[status] || status
}

async function receive(order) {
  if (!confirm('确认已收到订单 #'+order.id+' 的全部商品吗？')) return
  pending.value = true
  message.value = ''
  try {
    Object.assign(order, await send('/api/orders/'+order.id+'/receive', {}))
  } catch (e) {
    message.value = e.message
  } finally {
    pending.value = false
  }
}

async function submitAccount() {
  closed.value = false
  pending.value = true
  message.value = ''

  try {
    if (mode.value === 'register') {
      await registerAccount(
        email.value,
        displayName.value,
        password.value
      )
    } else {
      await loginAccount(email.value, password.value)
    }

    password.value = ''

    // 销售人员登录后直接进入管理后台
    if (currentUser.value?.role === 'SELLER') {
      await router.replace('/seller')
      return
    }

    // 普通顾客保持原来的跳转逻辑
    const redirect = route.query.redirect

    if (!showingOrders.value && !showingMail.value) {
      const isPayment =
        typeof redirect === 'string' &&
        /^\/payment\/\d+$/.test(redirect)

      await router.replace(
        redirect === '/cart' || isPayment
          ? redirect
          : '/account'
      )
    }
  } catch (error) {
    message.value = error.message
  } finally {
    pending.value = false
  }
}

const closeDialog = ref(null)
const closePassword = ref('')
const understood = ref(false)
const closeError = ref('')
const closed = ref(false)

function resetCloseForm() {
  closePassword.value = ''
  understood.value = false
  closeError.value = ''
}

async function confirmClosure() {
  if (pending.value || !understood.value || !closePassword.value) return
  pending.value = true
  closeError.value = ''
  try {
    await closeAccount(currentUser.value.id, closePassword.value, understood.value)
    clearCart()
    try { localStorage.removeItem('shop-favorites-v1') } catch { /* 本地存储不可用 */ }
    resetCloseForm()
    email.value = password.value = displayName.value = message.value = ''
    mode.value = 'login'
    closed.value = true
    await router.replace('/account')
  } catch (e) {
    closeError.value = e.message
    closePassword.value = ''
  } finally {
    pending.value = false
  }
}

async function signOut() {
  pending.value = true
  message.value = ''
  try {
    await logoutAccount()
    orders.value = []
    await router.push('/account')
  } catch (error) {
    message.value = error.message
  } finally {
    pending.value = false
  }
}

watch([currentUser, showingOrders, () => route.query.id], async ([user, onOrders, target], previous, cleanup) => {
  let active = true
  cleanup(()=>{ active = false })
  orders.value = []
  if (!user || !onOrders) return
  ordersLoading.value = true
  ordersError.value = ''
  try {
    const list = await getOrders()
    if (active) orders.value = target ? list.filter(o=>String(o.id)===target) : list
  } catch (error) {
    if (active) ordersError.value = error.message
  } finally {
    if (active) ordersLoading.value = false
  }
}, { immediate: true })
</script>

<template>
  <section class="content-width account-page">
    <p class="eyebrow">MY ACCOUNT</p>
    <h1>个人中心</h1>

    <p v-if="!accountReady" class="status">正在检查登录状态……</p>
    <p v-else-if="accountError" class="status error">{{ accountError }}</p>

    <div v-if="accountReady && !currentUser" class="auth-card">
      <p v-if="closed" class="shipping-note" role="status">账号已注销。原邮箱可重新注册，新账号不会继承原订单。</p>
      <div class="auth-tabs">
        <button type="button" :class="{ selected: mode === 'login' }" @click="mode = 'login'; message = ''">登录</button>
        <button type="button" :class="{ selected: mode === 'register' }" @click="mode = 'register'; message = ''">注册</button>
      </div>
      <h2>{{ mode === 'login' ? '欢迎回来' : '创建一个账号' }}</h2>
      <p class="muted">{{ mode === 'login' ? '登录后可以查看自己的订单。' : '注册后即可用购物车创建订单并体验模拟支付。' }}</p>
      <form @submit.prevent="submitAccount">
        <label>邮箱<input v-model.trim="email" type="email" autocomplete="email" required maxlength="254" /></label>
        <label v-if="mode === 'register'">昵称<input v-model.trim="displayName" type="text" autocomplete="nickname" required minlength="2" maxlength="50" /></label>
        <label>密码<input v-model="password" type="password" :autocomplete="mode === 'register' ? 'new-password' : 'current-password'" required minlength="8" maxlength="128" /></label>
        <p v-if="message" class="form-error" role="alert">{{ message }}</p>
        <button type="submit" class="primary-button" :disabled="pending || !!accountError">{{ pending ? '请稍候……' : mode === 'login' ? '登录' : '注册并登录' }}</button>
      </form>
      <p class="privacy-note">当前是本机演示版本，请使用测试密码；公开部署账号功能前需要先启用 HTTPS。</p>
    </div>

    <template v-if="accountReady && currentUser">
      <div class="profile-card">
        <div class="avatar" aria-hidden="true">{{ currentUser.displayName.slice(0, 1) }}</div>
        <div><h2>{{ currentUser.displayName }}</h2><p class="muted">{{ currentUser.email }}</p></div>
        <button type="button" class="sign-out" :disabled="pending" @click="signOut">退出登录</button>
      </div>
      <p v-if="message" class="form-error" role="alert">{{ message }}</p>
      <div class="account-links">
        <RouterLink to="/account" :class="{ active: !showingOrders && !showingMail }">账户概览</RouterLink>
        <RouterLink to="/account/orders" :class="{ active: showingOrders }">我的订单</RouterLink>
        <RouterLink to="/account/mail" :class="{active:showingMail}">收件箱 <b v-if="unread" class="count">{{ unread }}</b></RouterLink>
      </div>

      <section v-if="showingMail" class="orders-panel">
        <div class="mail-head"><h2>收件箱</h2><button class="sign-out" :disabled="fetchingMail" @click="loadMail">刷新</button></div>
        <p class="muted">站内模拟邮件 · {{ unread }} 封未读 · 不会投递至外部邮箱</p>
        <p v-if="mailError" role="alert" class="form-error">{{ mailError }}</p>
        <p v-else-if="!mail.length" class="empty-orders">{{ fetchingMail ? '正在收取邮件…' : '暂无邮件。商品发货或到货时，你会在这里收到通知。' }}</p>
        <article v-for="m in mail" :key="m.id" class="letter">
          <button class="subject" :aria-expanded="opened===m.id" @click="toggleMail(m)">
            <span><b v-if="!m.readAt" class="dot">未读</b>{{ m.subject }}</span>
            <small>{{ new Date(m.sentAt).toLocaleString('zh-CN') }}</small>
          </button>
          <div v-if="opened===m.id" class="shipping-note">
            <small>发件人　好物商店 · GOOD CAMPUS LIFE<br>收件人　{{ m.recipient }}</small>
            <p style="white-space:pre-wrap">{{ m.body }}</p>
            <RouterLink :to="'/account/orders?id='+m.orderId" class="card-action">查看这笔订单 →</RouterLink>
          </div>
        </article>
      </section>
      <div v-else-if="!showingOrders" class="overview-grid">
        <RouterLink to="/account/orders" class="overview-card"><span class="card-symbol">▣</span><h3>我的订单</h3><p class="muted">查看演示订单的商品、金额和状态</p><span class="card-action">查看订单 →</span></RouterLink>
        <RouterLink to="/cart" class="overview-card"><span class="card-symbol">▤</span><h3>购物车</h3><p class="muted">继续编辑商品数量，再确认下单</p><span class="card-action">打开购物车 →</span></RouterLink>
        <div class="overview-card"><span class="card-symbol">◉</span><h3>账户资料</h3><p class="muted">昵称：{{ currentUser.displayName }}<br />邮箱：{{ currentUser.email }}</p></div>
        <div class="overview-card"><span class="card-symbol">?</span><h3>帮助与说明</h3><p class="muted">本项目是课程演示网站，不收取真实费用，也不保存银行卡信息。</p></div>
        <section v-if="currentUser.role==='CUSTOMER'" class="close-card">
          <div><h3>注销账号</h3><p class="muted">永久关闭当前顾客账号。如需切换账号，请使用上方的退出登录。</p></div>
          <button class="close-entry" type="button" :disabled="pending" @click="closeDialog.showModal()">注销账号</button>
          <dialog ref="closeDialog" aria-labelledby="close-title" @cancel="pending && $event.preventDefault()" @close="resetCloseForm">
            <form @submit.prevent="confirmClosure">
              <h2 id="close-title">确认永久注销账号？</h2>
              <strong>{{ currentUser.email }}</strong>
              <ul>
                <li>注销后无法恢复，所有设备的登录权限都会失效。</li>
                <li>清除昵称、邮箱、登录凭据、站内邮件，以及本浏览器的购物车和收藏。</li>
                <li>保留匿名订单用于销售统计。重新注册也无法找回旧订单。</li>
              </ul>
              <label>当前登录密码
                <input v-model="closePassword" type="password" required minlength="8" maxlength="128" autocomplete="current-password">
              </label>
              <label class="agree"><input v-model="understood" required type="checkbox">我已了解上述影响，确认注销</label>
              <p v-if="closeError" class="form-error" role="alert">{{ closeError }}</p>
              <div class="actions">
                <button class="sign-out" type="button" :disabled="pending" @click="closeDialog.close()">取消</button>
                <button class="destroy" :disabled="pending || !understood || closePassword.length<8">{{ pending?'正在注销…':'永久注销' }}</button>
              </div>
            </form>
          </dialog>
        </section>
      </div>

      <div v-else class="orders-panel">
        <h2>我的订单</h2>
        <RouterLink v-if="route.query.id" to="/account/orders">← 查看全部订单</RouterLink>
        <p v-if="ordersLoading" class="status">正在加载订单……</p>
        <p v-else-if="ordersError" class="status error">{{ ordersError }}</p>
        <div v-else-if="orders.length === 0" class="empty-orders"><p>还没有订单。</p><RouterLink to="/" class="primary-button">去选商品</RouterLink></div>
        <article v-for="order in orders" :key="order.id" class="order-card">
          <header><strong>订单 #{{ order.id }}</strong><span class="order-status">{{ statusLabel(order.status) }}</span></header>
          <p class="muted">{{ new Date(order.createdAt).toLocaleString('zh-CN') }}</p>
          <div v-for="item in order.items" :key="item.productId" class="order-item">
            <RouterLink :to="`/products/${item.productId}`" :aria-label="`查看${item.productName}详情`"><img v-if="item.imageUrl" :src="item.imageUrl" :alt="item.productName" /></RouterLink>
            <span>{{ item.productName }} × {{ item.quantity }}</span><span>¥{{ formatPrice(item.unitPrice * item.quantity) }}</span>
          </div>
          <div v-if="['SHIPPED','ARRIVED','COMPLETED'].includes(order.status)" class="shipping-note">
            <RouterLink to="/account/mail" class="card-action">查看站内邮件 →</RouterLink>
            <p v-if="order.status==='SHIPPED'">商品运输中，请留意到货提醒。</p>
            <p v-if="order.status==='ARRIVED'">商品已到达，核对无误后请确认收货。</p>
            <button v-if="order.status==='ARRIVED'" class="primary-button" :disabled="pending" @click="receive(order)">确认收货</button>
          </div>
          <p class="order-total">订单金额：¥{{ formatPrice(order.total) }}</p>
          <RouterLink v-if="order.status === 'PENDING_PAYMENT'" :to="`/payment/${order.id}`" class="primary-button">继续模拟支付</RouterLink>
        </article>
      </div>
    </template>
  </section>
</template>

<style scoped>
.account-page > h1 { margin: 0 0 30px; font-size: clamp(34px, 4vw, 44px); }
.auth-card { max-width: 480px; padding: 30px; border-radius: 18px; background: #fff; box-shadow: 0 12px 32px #2d4b3910; }
.auth-tabs { display: flex; gap: 8px; margin-bottom: 25px; border-bottom: 1px solid #e7ece6; }
.auth-tabs button { padding: 10px 20px; border: 0; background: none; color: #6c7c71; font-weight: 700; }
.auth-tabs button.selected { border-bottom: 3px solid #2d654b; color: #2d654b; }
.auth-card h2 { margin-bottom: 6px; }
.auth-card form { display: grid; gap: 16px; margin-top: 26px; }
.auth-card label { display: grid; gap: 7px; font-size: 14px; font-weight: 700; }
.auth-card input { width: 100%; padding: 12px 14px; border: 1px solid #d1ddd3; border-radius: 10px; background: #fff; }
.auth-card .primary-button { margin-top: 5px; }
.privacy-note { margin: 20px 0 0; color: #7c887e; font-size: 12px; line-height: 1.6; }
.form-error { color: #ad4840; }
.profile-card { display: flex; align-items: center; gap: 20px; padding: 26px; border-radius: 18px; background: #fff; }
.avatar { display: grid; place-items: center; flex: 0 0 58px; height: 58px; border-radius: 50%; background: #dcebdd; color: #24583e; font-size: 27px; font-weight: 800; }
.profile-card h2 { margin: 0; }
.profile-card p { margin: 5px 0 0; }
.sign-out { margin-left: auto; padding: 9px 15px; border: 1px solid #d7e1d8; border-radius: 8px; color: #496555; background: #fff; white-space: nowrap; }
.count {background:#de613f;color:white;border-radius:16px;padding:2px 7px;font-size:12px}
.mail-head,.subject {display:flex;align-items:center;justify-content:space-between;gap:10px;flex-wrap:wrap}
.mail-head h2 {margin:0}
.letter {border-top:1px solid #e1ece5;padding-bottom:8px}
.subject {width:100%;padding:18px 0;text-align:left;border:0;background:none;color:#1e4839;font:inherit;font-weight:600;cursor:pointer}
.subject small,.letter small {font-weight:400;color:#5b7067;line-height:1.8}
.dot {color:#a74624;background:#ffede5;padding:4px 7px;border-radius:6px;font-size:12px;margin-right:8px}
.letter p {line-height:1.65}
.account-links { display: flex;flex-wrap:wrap; gap: 12px; margin: 24px 0; }
.account-links a { padding: 12px 18px; border-radius: 10px; background: #fff; text-decoration: none; font-weight: 700; }
.account-links a.active { color: #fff; background: #2d654b; }
.overview-grid { display: grid; grid-template-columns: repeat(2, minmax(0, 1fr)); gap: 18px; }
.overview-card { min-height: 170px; padding: 25px; border-radius: 16px; background: #fff; text-decoration: none; }
.card-symbol { color: #477962; font-size: 25px; }
.overview-card h3 { margin: 10px 0 6px; }
.overview-card p { line-height: 1.6; }
.card-action { color: #2d654b; font-weight: 700; }
.orders-panel { padding: 26px; border-radius: 18px; background: #fff; }
.orders-panel h2 { margin-top: 0; }
.empty-orders { padding: 35px; text-align: center; }
.order-card { padding: 20px 0; border-top: 1px solid #e7ece6; }
.order-card header { display: flex; justify-content: space-between; gap: 12px; }
.shipping-note { background:#eff8f3; padding:14px; border-radius:10px; overflow-wrap:anywhere; }
.order-status { color: #2d654b; font-weight: 700; }
.order-item { display: flex; align-items: center; gap: 15px; padding: 10px 0; }
.order-item a { flex: 0 0 64px; width: 64px; height: 64px; overflow: hidden; border-radius: 8px; background: #f4f2ed; }
.order-item img { width: 100%; height: 100%; object-fit: cover; }
.order-item span:last-child { margin-left: auto; white-space: nowrap; }
.order-total { text-align: right; font-weight: 800; }
@media (max-width: 650px) { .profile-card { flex-wrap: wrap; } .sign-out { margin-left: 78px; } .overview-grid { grid-template-columns: 1fr; } .orders-panel { padding: 18px; } }
.close-card {grid-column:1/-1;display:flex;align-items:center;justify-content:space-between;gap:15px;flex-wrap:wrap;background:white;padding:22px 25px;border-radius:16px}
.close-card h3,.close-card h2 {margin:0}
.close-card p {margin:6px 0 0}
.close-entry,.destroy {padding:10px 16px;border-radius:9px;background:white;color:#ad392e;border:1px solid #edc6bd;cursor:pointer}
.close-card dialog {border:none;border-radius:18px;box-sizing:border-box;width:min(450px,92vw);padding:26px;color:#24362e;overflow-wrap:anywhere}
.close-card dialog::backdrop {background:#102d3466}
.close-card form,.close-card label {display:grid;gap:12px}
.close-card ul {padding-left:20px;margin:0;color:#58655f;line-height:1.75}
.close-card input[type=password] {min-width:0;padding:11px;border:1px solid #bfd4cc;border-radius:8px;font:inherit}
.close-card .agree,.close-card .actions {display:flex;align-items:center;gap:10px}
.close-card .sign-out {margin-left:auto}
.destroy {background:#ad392e;color:white;border:none}
.destroy:disabled {opacity:.45;cursor:not-allowed}
</style>
