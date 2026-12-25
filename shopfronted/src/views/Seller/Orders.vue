<script setup>
import { computed, ref, watch } from 'vue'
import { useRoute } from 'vue-router'
import { useSeller, time, money, statuses } from './seller'
const route = useRoute()
const { data, busy, error, notice, refresh, run } = useSeller('orders')
const search = ref(route.query.id ? '#'+route.query.id : '')
const status = ref(route.query.status || '')
const page = ref(1)
const expanded = ref(null)
const matches = computed(() => {
  const term = search.value.trim().toLowerCase()
  return (data.value || []).filter(o => {
    if (status.value && status.value !== o.status) return false
    if (term.startsWith('#')) return '#'+o.id === term
    return [o.id,o.customer,o.email,...o.items.map(i=>i.name)].some(x=>String(x).toLowerCase().includes(term))
  })
})
const pages = computed(() => Math.max(1,Math.ceil(matches.value.length/10)))
watch([search,status],()=>{ page.value = 1 })
watch(pages,n=>{ page.value = Math.min(page.value,n) })
async function ship(o) {
  if (!confirm('确认订单 #'+o.id+' 已发货？顾客将看到模拟邮件通知。')) return
  if (await run('orders/'+o.id+'/ship',{},'订单 #'+o.id+' 已标记发货')) expanded.value = null
}
async function arrive(o) {
  if (!confirm('确认订单 #'+o.id+' 已到货？系统将向顾客的站内收件箱投递到货提醒。')) return
  if (await run('orders/'+o.id+'/arrive',{},'订单 #'+o.id+' 已到货，模拟邮件已投递')) expanded.value = null
}
</script>

<template>
  <section class="manage">
    <div class="line spread"><h2>订单管理</h2><button :disabled="busy" @click="refresh">{{ busy?'加载中…':'刷新' }}</button></div>
    <p v-if="notice" class="ok" role="status">{{ notice }}</p>
    <p v-if="error" class="err" role="alert">{{ error }}</p>
    <article v-if="data" class="sheet">
      <div class="line">
        <input v-model="search" type="search" aria-label="搜索订单" placeholder="订单号、顾客、邮箱或商品">
        <select v-model="status" aria-label="订单状态">
          <option value="">全部状态</option>
          <option v-for="(label,key) in statuses" :key="key" :value="key">{{ label }}</option>
        </select>
        <button @click="search='';status=''">重置</button>
        <small>共 {{ matches.length }} 笔</small>
      </div>
      <p v-if="!matches.length" class="sub">暂无符合条件的订单</p>
      <div v-for="o in matches.slice((page-1)*10,page*10)" :key="o.id" class="entry">
        <div class="line spread">
          <div><b>#{{ o.id }} · {{ o.customer }}</b><small>{{ time(o.createdAt) }}</small></div>
          <div class="line">
            <b>{{ money(o.total) }}</b>
            <span class="badge" :class="o.status">{{ statuses[o.status] || o.status }}</span>
            <button :aria-expanded="expanded===o.id" @click="expanded=expanded===o.id?null:o.id">{{ expanded===o.id?'收起':'详情' }}</button>
            <button v-if="o.status==='PAID'" :disabled="busy" class="action" @click="ship(o)">模拟发货</button>
            <button v-if="o.status==='SHIPPED'" :disabled="busy" class="action" @click="arrive(o)">模拟到货</button>
          </div>
        </div>
        <div v-if="expanded===o.id" class="details">
          <p class="sub">顾客邮箱 · {{ o.email }}</p>
          <div v-for="(item,i) in o.items" :key="i" class="line">
            <img v-if="item.imageUrl" :src="item.imageUrl" alt="">
            <span>{{ item.name }} × {{ item.quantity }}</span><b>{{ money(item.price*item.quantity) }}</b>
          </div>
        </div>
      </div>
      <div v-if="pages>1" class="line spread">
        <button :disabled="page<=1" @click="page--">上一页</button>
        <span>{{ page }} / {{ pages }}</span>
        <button :disabled="page>=pages" @click="page++">下一页</button>
      </div>
    </article>
  </section>
</template>
<style scoped>
input{flex:1;min-width:220px}
.entry small{display:block;margin-top:5px}
.details{margin-top:14px;background:#f5f8f9;padding:15px;border-radius:10px}
.details .line{margin-top:10px}
.details b{margin-left:auto}
img{width:48px;height:48px;object-fit:cover;border-radius:8px}
</style>
