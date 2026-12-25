import { ref, onMounted } from 'vue'
import { send } from '../../account'
import './seller.css'

export const statuses = {
  PENDING_PAYMENT: '待付款', PAID: '待发货', SHIPPED: '已发货', ARRIVED: '已到货',
  COMPLETED: '已完成', CANCELLED: '已取消', CONFIRMED: '已确认（旧版）',
}
export const money = value => '¥' + Number(value).toFixed(2)
export const time = value => new Date(value).toLocaleString('zh-CN', { hour12: false })

export function useSeller(path) {
  const data = ref(null)
  const busy = ref(false)
  const error = ref('')
  const notice = ref('')
  async function run(action, payload, success) {
    if (busy.value) return false
    busy.value = true
    error.value = notice.value = ''
    try {
      if (action) {
        await send('/api/seller/' + action, payload)
        notice.value = success
      }
      const res = await fetch('/api/seller/' + path)
      if (!res.ok) {
        if ([401,403].includes(res.status)) data.value = null
        throw new Error([401,403].includes(res.status) ? '请重新登录销售账号' : '数据加载失败，请确认已重启后端')
      }
      data.value = await res.json()
      return true
    } catch (e) {
      error.value = e instanceof TypeError ? '网络异常，请刷新重试' : e.message
      return !!notice.value
    } finally {
      busy.value = false
    }
  }
  const refresh = () => run()
  onMounted(refresh)
  return { data, busy, error, notice, refresh, run }
}
