import { computed, ref, watch } from 'vue'

const storageKey = 'shopping-cart-v1'

function restoreCart() {
  try {
    const saved = JSON.parse(localStorage.getItem(storageKey) || '[]')
    return Array.isArray(saved) ? saved.filter(item => item?.product?.id && Number.isInteger(item.quantity) && item.quantity > 0) : []
  } catch {
    return []
  }
}

export const cart = ref(restoreCart())
export const totalCount = computed(() => cart.value.reduce((sum, item) => sum + item.quantity, 0))
export const totalPrice = computed(() => cart.value.reduce((sum, item) => sum + Number(item.product.price) * item.quantity, 0))

watch(cart, value => {
  try {
    localStorage.setItem(storageKey, JSON.stringify(value))
  } catch {
    // 浏览器禁用本地存储时，购物车仍可在当前页面使用。
  }
}, { deep: true })

export function addToCart(product) {
  if (!product || product.stock <= 0) return false
  const item = cart.value.find(item => item.product.id === product.id)
  if (item) {
    if (item.quantity >= product.stock) return false
    item.quantity += 1
    item.product = product
  } else {
    cart.value.push({ product, quantity: 1 })
  }
  return true
}

export function changeQuantity(item, change) {
  const nextQuantity = item.quantity + change
  if (nextQuantity < 1) {
    removeFromCart(item.product.id)
  } else if (nextQuantity <= item.product.stock) {
    item.quantity = nextQuantity
  }
}

export function removeFromCart(productId) {
  cart.value = cart.value.filter(item => item.product.id !== productId)
}

export function clearCart() {
  cart.value = []
}

export function formatPrice(price) {
  return Number(price).toFixed(2)
}
