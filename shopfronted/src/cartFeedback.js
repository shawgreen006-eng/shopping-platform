import { ref } from 'vue'

export const cartMessage = ref('')
export const cartFeedbackSuccess = ref(false)
export const recentlyAddedId = ref(null)

let buttonTimer
let messageTimer

export function showCartFeedback(product, added) {
  clearTimeout(buttonTimer)
  clearTimeout(messageTimer)

  cartMessage.value = added ? `${product.name}已加入购物车` : '已达到库存上限'
  cartFeedbackSuccess.value = added
  recentlyAddedId.value = added ? product.id : null

  buttonTimer = setTimeout(() => { recentlyAddedId.value = null }, 1200)
  messageTimer = setTimeout(() => { cartMessage.value = '' }, 3000)
}
