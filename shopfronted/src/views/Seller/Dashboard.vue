<script setup>
import { computed } from 'vue'
import { useSeller, money, statuses, time } from './seller'
const { data, busy, error, refresh } = useSeller('dashboard')
const peak = computed(() => Math.max(1, ...data.value.trend.map(d => d.amount)))
const metrics = computed(() => {
  const s = data.value.summary
  return [
    ['累计实收（模拟）',money(s.revenue),'/seller/orders'],
    ['待发货',s.waiting,'/seller/orders?status=PAID'],
    ['全部订单',s.orders,'/seller/orders'],
    ['商品总数',s.products,'/seller/products'],
    ['商品分类',s.categories,'/seller/categories'],
    ['库存预警',s.lowStock,'/seller/products'],
  ]
})
</script>

<template>
  <section class="manage">
    <div class="line spread"><h2>数据概览</h2><button :disabled="busy" @click="refresh">{{ busy?'加载中…':'刷新数据' }}</button></div>
    <p v-if="error" role="alert" class="err">{{ error }}</p>
    <template v-if="data">
      <div class="metrics">
        <RouterLink v-for="[label,value,to] in metrics" :key="label" :to="to" class="metric">
          <small>{{ label }}</small><strong>{{ value }}</strong>
        </RouterLink>
      </div>
      <div class="columns">
        <article class="sheet">
          <h3>近七天下单量</h3>
          <div class="chart">
            <div v-for="day in data.trend" :key="day.label">
              <b>{{ day.amount }}</b><i :style="{height: 115 * day.amount / peak + 'px'}"></i>
              <small>{{ day.label }}</small>
            </div>
          </div>
          <small>按下单日期统计，包含未付款和已取消订单。</small>
        </article>
        <article class="sheet">
          <h3>库存预警 · 剩余 ≤ 10 件</h3>
          <p v-if="!data.alerts.length" class="sub">库存充足</p>
          <div v-for="p in data.alerts" :key="p.id" class="entry line spread">
            <span>{{ p.name }}</span><b class="err">{{ p.stock ? p.stock+' 件' : '已售罄' }}</b>
          </div>
        </article>
      </div>
      <article class="sheet">
        <div class="line spread"><h3>最近订单</h3><RouterLink to="/seller/orders">查看全部 →</RouterLink></div>
        <p v-if="!data.recent.length" class="sub">暂无订单</p>
        <div v-for="o in data.recent" :key="o.id" class="entry line spread">
          <RouterLink :to="'/seller/orders?id='+o.id">#{{ o.id }}</RouterLink>
          <small>{{ time(o.createdAt) }}</small><b>{{ money(o.total) }}</b>
          <span class="badge" :class="o.status">{{ statuses[o.status] || o.status }}</span>
        </div>
      </article>
    </template>
  </section>
</template>

<style scoped>
.metrics,.columns{display:grid;gap:16px;grid-template-columns:repeat(3,minmax(0,1fr))}
.metric{text-decoration:none}
.metric strong{display:block;margin-top:10px;font-size:clamp(18px,2vw,28px);overflow-wrap:anywhere}
.columns{grid-template-columns:1.6fr 1fr}
.chart{display:flex;gap:3px;align-items:end;min-height:175px}
.chart div{flex:1;text-align:center}
.chart i{display:block;width:56%;min-height:2px;border-radius:6px 6px 0 0;background:#89d4cc;margin:9px auto}
.chart div:last-child i{background:#008981}
.chart small{font-size:12px}
@media(max-width:1050px){.columns{grid-template-columns:1fr}.metrics{grid-template-columns:repeat(2,minmax(0,1fr));gap:10px}}
</style>
