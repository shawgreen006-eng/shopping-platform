<script setup>
import { computed, ref, onMounted } from 'vue'
import { money } from './seller'

function dateKey(offset = 0) {
  const d = new Date()
  d.setDate(d.getDate()+offset)
  return [d.getFullYear(),String(d.getMonth()+1).padStart(2,'0'),String(d.getDate()).padStart(2,'0')].join('-')
}
const start = ref(dateKey(-29))
const end = ref(dateKey())
const report = ref(null)
const busy = ref(false)
const error = ref('')
const sort = ref('units')
const total = computed(() => {
  const { daily, ranking } = report.value
  const cents = daily.reduce((sum,row)=>sum+Math.round(row.revenue*100),0)
  const count = daily.reduce((sum,row)=>sum+row.orderCount,0)
  return [
    ['销售额（模拟）',money(cents/100)],
    ['已付款订单',count+' 笔'],
    ['售出商品',ranking.reduce((sum,row)=>sum+row.units,0)+' 件'],
    ['平均客单价',count ? money(Math.round(cents/count)/100) : '—'],
  ]
})
const ranking = computed(()=>[...report.value.ranking].sort((a,b)=>b[sort.value]-a[sort.value]))
const trend = computed(()=>{
  const values = new Map(report.value.daily.map(row=>[row.dayLabel,row]))
  const rows = []
  for (let t = Date.parse(report.value.start); t <= Date.parse(report.value.end); t+=86400000) {
    const dayLabel = new Date(t).toISOString().slice(0,10)
    rows.push(values.get(dayLabel) || { dayLabel, revenue:0, orderCount:0 })
  }
  return rows
})
const peak = computed(()=>Math.max(...trend.value.map(d=>d.revenue),0.01))

async function load(days) {
  if (busy.value) return
  if (days) {
    start.value = dateKey(1-days)
    end.value = dateKey()
  }
  error.value = ''
  if (!start.value || !end.value || start.value>end.value || Date.parse(end.value)-Date.parse(start.value)>365*86400000) {
    error.value = '请按先后顺序选择日期，最多查询 366 天'
    return
  }
  busy.value = true
  try {
    const range = {start:start.value,end:end.value}
    const res = await fetch('/api/seller/statistics?'+new URLSearchParams(range))
    if (!res.ok) throw new Error()
    report.value = { ...await res.json(), ...range }
  } catch {
    report.value = null
    error.value = '报表加载失败，请确认销售账号已登录且新版后端已启动'
  } finally {
    busy.value = false
  }
}
onMounted(()=>load())

function download() {
  const r = report.value
  const lines = [
    ['销售统计（按下单日期，仅含已付款订单）',r.start,r.end],
    total.value.map(pair=>pair[0]),total.value.map(pair=>pair[1]),[],
    ['日期','已付款订单数','销售额（元）'],
    ...trend.value.map(d=>[d.dayLabel,d.orderCount,d.revenue.toFixed(2)]),[],
    ['商品编号','商品名称','销量（件）','销售额（元）'],
    ...ranking.value.map(p=>[p.id,p.name,p.units,p.revenue.toFixed(2)]),
  ]
  function cell(value) {
    let text = String(value)
    if (/^\s*[=+@-]/.test(text)) text = "'"+text
    return '"'+text.replaceAll('"','""')+'"'
  }
  const csv = lines.map(row=>row.map(cell).join(',')).join('\r\n')
  const a = document.createElement('a')
  a.href = URL.createObjectURL(new Blob(['\uFEFF',csv],{type:'text/csv;charset=utf-8'}))
  a.download = '销售报表_'+r.start+'_'+r.end+'.csv'
  a.click()
  setTimeout(()=>URL.revokeObjectURL(a.href),1000)
}
</script>

<template>
  <section class="manage">
    <div class="line spread">
      <h2>销售统计</h2>
      <button class="action" :disabled="busy || !report" @click="download">导出 CSV 报表</button>
    </div>
    <article class="sheet">
      <form class="line" @submit.prevent="load()">
        <button v-for="n in [1,7,30]" :key="n" type="button" :disabled="busy" @click="load(n)">{{ n===1?'今天':'近'+n+'天' }}</button>
        <input v-model="start" type="date" aria-label="开始日期" required :disabled="busy">
        <span>至</span>
        <input v-model="end" type="date" aria-label="结束日期" required :disabled="busy">
        <button class="action" :disabled="busy">{{ busy?'查询中…':'查询' }}</button>
      </form>
      <p v-if="error" class="err" role="alert">{{ error }}</p>
      <small v-if="report">{{ report.start }} 至 {{ report.end }} · 按下单日期统计，仅含待发货、已发货、已到货和已完成订单。</small>
    </article>
    <template v-if="report">
      <div class="totals">
        <div v-for="[key,value] in total" :key="key" class="metric">
          <small>{{ key }}</small><strong>{{ value }}</strong>
        </div>
      </div>
      <article v-if="!report.daily.length" class="sheet empty">
        <h3>这段时间没有已付款订单</h3><p class="sub">可以扩大日期范围，或完成一笔模拟支付后重新查询。</p>
      </article>
      <template v-else>
        <article class="sheet">
          <div class="line spread"><h3>每日销售额</h3><small>单日最高 {{ money(peak) }}</small></div>
          <div class="scroll">
            <div class="bars">
              <div v-for="(day,index) in trend" :key="day.dayLabel" :title="day.dayLabel+' · '+money(day.revenue)+' · '+day.orderCount+' 笔'">
                <i :style="{height:Math.max(2,day.revenue/peak*148)+'px'}" :class="{zero: !day.revenue}"></i>
                <small :style="{visibility:trend.length<=14 || index%3===0 ? 'visible' : 'hidden'}">{{ day.dayLabel.slice(5) }}</small>
              </div>
            </div>
          </div>
          <details>
            <summary>查看每日明细</summary>
            <div class="scroll">
              <table>
                <thead><tr><th>日期</th><th>已付款订单</th><th>销售额</th></tr></thead>
                <tbody><tr v-for="d in trend" :key="d.dayLabel"><td>{{ d.dayLabel }}</td><td>{{ d.orderCount }}</td><td>{{ money(d.revenue) }}</td></tr></tbody>
              </table>
            </div>
          </details>
        </article>
        <article class="sheet">
          <div class="line spread">
            <h3>商品销售排行</h3>
            <select v-model="sort" aria-label="排行方式"><option value="units">按销量排序</option><option value="revenue">按销售额排序</option></select>
          </div>
          <div class="scroll">
            <table>
              <thead><tr><th>排名</th><th>商品</th><th>销量（件）</th><th>销售额</th></tr></thead>
              <tbody>
                <tr v-for="(p,i) in ranking" :key="p.id">
                  <td><b>{{ i+1 }}</b></td><td>{{ p.name }} <small>#{{ p.id }}</small></td>
                  <td>{{ p.units }}</td><td>{{ money(p.revenue) }}</td>
                </tr>
              </tbody>
            </table>
          </div>
          <small>按商品编号汇总，显示所选时段内最后一次下单时的名称。已删除商品保留历史销售记录。</small>
        </article>
      </template>
    </template>
  </section>
</template>

<style scoped>
.totals{display:grid;grid-template-columns:repeat(4,minmax(0,1fr));gap:14px}
.metric strong{display:block;margin-top:12px;color:#00786e;font-size:clamp(18px,2vw,26px);overflow-wrap:anywhere}
.empty{text-align:center;padding:48px 18px}
.sheet{grid-template-columns:minmax(0,1fr)}
.scroll{overflow:auto;max-height:420px}
.bars{display:flex;align-items:end;min-height:190px;background:repeating-linear-gradient(to top,transparent 0 36px,#edf3f3 36px 37px);background-position:0 -30px}
.bars div{flex:1;text-align:center;min-width:22px}
.bars i{display:block;margin:0 auto 8px;width:min(52%,54px);border-radius:5px 5px 0 0;background:#0a9d95}
.bars i.zero{background:#c5d9d8}
.bars small{font-size:11px;display:block;white-space:nowrap;width:34px;margin:0 calc(50% - 17px)}.bars{padding:0 8px}
summary{color:#00786e;cursor:pointer}
table{border-collapse:collapse;width:100%;font-size:14px}
th,td{text-align:right;padding:13px 10px;border-bottom:1px solid #eaf0f1;white-space:nowrap}
th{position:sticky;top:0;background:#f4f8f9;color:#53636b}
:is(td,th):first-child,:is(td,th):nth-child(2){text-align:left}
tr:nth-child(-n+3) b{color:#008981}
@media(max-width:1040px){.totals{grid-template-columns:repeat(2,minmax(0,1fr));gap:10px}}
</style>
