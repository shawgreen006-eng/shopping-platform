import { ref } from 'vue'

export const currentUser = ref(null)
export const accountReady = ref(false)
export const accountError = ref('')
let csrfToken = ''

export async function loadSession() {
  try {
    const response = await fetch('/api/account/session')
    if (!response.ok) throw new Error('账号服务暂时不可用')
    const data = await response.json()
    csrfToken = data.csrfToken
    currentUser.value = data.user
    accountError.value = ''
  } catch {
    accountError.value = '账号服务暂时不可用，请确认新版 Java 后端已经运行。'
  } finally {
    accountReady.value = true
  }
}

export async function send(url, body) {
  if (!csrfToken) await loadSession()
  if (!csrfToken) throw new Error('账号服务暂时不可用')
  const response = await fetch(url, {
    method: 'POST',
    headers: { 'Content-Type': 'application/json', 'X-CSRF-Token': csrfToken },
    body: JSON.stringify(body),
  })
  if (!response.ok) {
    if (url === '/api/account/close') {
      if (response.status === 422) throw new Error('当前密码不正确，请重新输入')
      if (response.status === 409) throw new Error('还有未完成的订单。请先取消待付款订单，或等待已付款订单到货并确认收货。')
      if (response.status === 404) throw new Error('注销服务不可用，请检查新版后端是否已启动')
      throw new Error('无法注销，请刷新页面并确认当前登录的是顾客账号')
    }
    if (url.startsWith('/api/seller/')) {
      if (url.startsWith('/api/seller/products')) {
        if (response.status === 400) throw new Error('请检查名称、价格、库存和图片路径')
        if (response.status === 409) throw new Error('商品或库存已变化，请刷新后重新操作')
        if (response.status === 422) throw new Error('该商品还有待付款订单，请等订单付款或取消后再删除')
      }
      if (response.status === 404) throw new Error('记录不存在，请刷新列表')
      if (response.status === 400) throw new Error('请使用 1 至 50 字的分类名，避开首页、数码电子等导航名称')
      if (response.status === 409) throw new Error((url.endsWith('/ship') || url.endsWith('/arrive')) ? '订单状态已变化，请刷新后重试' :
        url.endsWith('/delete') ? '分类中仍有商品，请先移出' : '分类名称已存在')
    }
    if (response.status === 409) throw new Error(url.endsWith('/register') ? '这个邮箱已经注册，请直接登录' : url.endsWith('/pay') ? '商品库存不足或订单状态已变化，请查看订单后重试' : '商品库存已经变化或订单状态已变化，请刷新后重试')
    if (response.status === 401) throw new Error(url.endsWith('/login') ? '邮箱或密码不正确，请重新登录' : '请先登录')
    if (response.status === 403) throw new Error('会话已过期，请刷新页面重试')
    throw new Error('操作失败，请检查输入后重试')
  }
  if (response.status === 204 || response.headers.get('content-length') === '0') return null
  const text = await response.text()
  return text ? JSON.parse(text) : null
}

export async function registerAccount(email, displayName, password) {
  const user = await send('/api/account/register', { email, displayName, password })
  currentUser.value = user
  return user
}

export async function loginAccount(email, password) {
  const user = await send('/api/account/login', { email, password })
  currentUser.value = user
  return user
}

export async function logoutAccount() {
  await send('/api/account/logout', {})
  currentUser.value = null
  csrfToken = ''
  await loadSession()
}

export async function getOrders() {
  const response = await fetch('/api/orders')
  if (!response.ok) throw new Error(response.status === 401 ? '请先登录' : '订单加载失败')
  return response.json()
}

export function placeOrder(items) {
  return send('/api/orders', { items })
}

export async function getOrder(id) {
  const response = await fetch(`/api/orders/${encodeURIComponent(id)}`)
  if (!response.ok) throw new Error(response.status === 401 ? '请先登录' : response.status === 404 ? '订单不存在' : '订单加载失败')
  return response.json()
}

export function simulatePayment(id) {
  return send(`/api/orders/${encodeURIComponent(id)}/pay`, {})
}

export function cancelOrder(id) {
  return send(`/api/orders/${encodeURIComponent(id)}/cancel`, {})
}

export async function closeAccount(accountId, password, confirmed) {
  await send('/api/account/close', { accountId, password, confirmed })
  csrfToken = ''
  currentUser.value = null
  await loadSession()
}
