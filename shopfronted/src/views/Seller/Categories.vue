<script setup>
import { computed, ref } from 'vue'
import { useSeller } from './seller'
const { data, busy, error, notice, refresh, run } = useSeller('categories')
const name = ref('')
const editing = ref(null)
const draft = ref('')
const filter = ref('')
const product = ref('')
const target = ref('')
const options = computed(() => data.value.products.filter(p => p.name.includes(filter.value.trim())))
const rows = computed(() => data.value.categories.map(c => {
  const items = data.value.products.filter(p => p.categoryId === c.id)
  return { ...c, count: items.length, stock: items.reduce((n,p) => n + p.stock,0) }
}))
async function create() {
  if (await run('categories',{name:name.value.trim()},'已创建分类，可在下方转入商品')) name.value = ''
}
async function rename(c) {
  if (await run('categories/'+c.id+'/rename',{name:draft.value.trim()},'分类及关联商品已更新')) editing.value = null
}
function remove(c) {
  if (confirm('确定删除空分类「'+c.name+'」吗？')) run('categories/'+c.id+'/delete',{},'已删除空分类')
}
async function move() {
  if (await run('categories/'+target.value+'/products/'+product.value,{},'已更新商品所属分类')) {
    product.value = target.value = filter.value = ''
  }
}
</script>

<template>
  <section class="manage">
    <div class="line spread"><h2>分类管理</h2><button :disabled="busy" @click="refresh">{{ busy?'加载中…':'刷新' }}</button></div>
    <p v-if="notice" role="status" class="ok">{{ notice }}</p>
    <p v-if="error" role="alert" class="err">{{ error }}</p>
    <template v-if="data">
      <article class="sheet">
        <form class="line" @submit.prevent="create">
          <input v-model="name" placeholder="新分类名称" aria-label="新分类名称" maxlength="50" required>
          <button class="action" :disabled="busy || !name.trim()">＋ 新增分类</button>
        </form>
        <h3 class="entry">调整商品所属分类</h3>
        <form class="line" @submit.prevent="move">
          <input v-model="filter" type="search" placeholder="按名称筛选商品" aria-label="筛选商品" @input="product=''">
          <select v-model="product" aria-label="选择商品" required>
            <option disabled value="">{{ options.length?'选择商品':'无匹配商品' }}</option>
            <option v-for="p in options" :key="p.id" :value="p.id">#{{ p.id }} {{ p.name }} · {{ rows.find(c=>c.id===p.categoryId)?.name }}</option>
          </select>
          <select v-model="target" aria-label="目标分类" required>
            <option disabled value="">转入分类</option>
            <option v-for="c in rows" :key="c.id" :value="c.id">{{ c.name }}</option>
          </select>
          <button class="action" :disabled="busy || !target || !product || options.find(p=>p.id===product)?.categoryId===target">确认转移</button>
        </form>
      </article>
      <article class="sheet">
        <div class="line spread"><h3>全部分类 · {{ rows.length }}</h3><small>空分类不在商城展示，仅空分类可删除。</small></div>
        <div v-for="c in rows" :key="c.id" class="line entry spread">
          <div><strong>{{ c.name }}</strong><p class="sub">{{ c.count }} 款商品 · 共 {{ c.stock }} 件库存</p></div>
          <form v-if="editing===c.id" class="line" @submit.prevent="rename(c)">
            <input v-model="draft" aria-label="修改分类名" maxlength="50" required>
            <button class="action" :disabled="busy || !draft.trim() || draft.trim()===c.name">保存</button>
            <button type="button" @click="editing=null">取消</button>
          </form>
          <div v-else class="line">
            <button :disabled="busy" @click="editing=c.id;draft=c.name">重命名</button>
            <button class="danger" :disabled="busy || !!c.count" @click="remove(c)">删除</button>
          </div>
        </div>
      </article>
    </template>
  </section>
</template>
<style scoped>
.sub{margin-top:6px}
input{flex:1;min-width:160px}
</style>
