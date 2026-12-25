<script setup>
import { computed, ref, watch, onMounted, nextTick } from 'vue'
import { RouterLink, useRoute, useRouter } from 'vue-router'
import { addToCart, formatPrice, totalCount } from '../cart'
import { recentlyAddedId, showCartFeedback } from '../cartFeedback'
import { currentUser } from '../account'
import Icon from '../components/ShopIcon.vue'
import StoreShowcase from '../components/StoreShowcase.vue'

const route = useRoute()
const router = useRouter()
const products = ref([])
const keyword = ref('')
const loading = ref(true)
const error = ref(false)
const catalog = ref(null)
const presets = [
  ['数码电子','digital','手机 / 电脑'],
  ['服饰鞋包','shirt','服装 / 箱包'],
  ['食品饮料','coffee','零食 / 饮品'],
  ['美妆个护','care','护肤 / 洗护'],
  ['家居生活','sofa','床品 / 收纳'],
  ['图书文具','book','图书 / 办公'],
  ['运动户外','ball','球类 / 健身'],
  ['家用电器','home','电器 / 厨具'],
]
const digital = ['手机数码', '电脑外设', '音频设备', '手机配件', '电脑配件']
const groups = computed(() => [...new Set(products.value.map(p => p.category))])
const digitalGroups = computed(() => digital.filter(name => groups.value.includes(name)))
const categories = computed(() => {
  const names = groups.value.filter(name => !digital.includes(name))
  if (digitalGroups.value.length) names.unshift('数码电子')
  return [
    ...presets.filter(([name]) => names.includes(name)),
    ...names.filter(name => !presets.some(([key]) => key === name)).map(name => [name,'home','']),
  ]
})
const nav = computed(() => [
  '首页','新品上架','百元好物',
  ...(digitalGroups.value.length ? ['数码电子'] : []),
  ...(groups.value.some(g=>['家居生活','家用电器'].includes(g)) ? ['宿舍必备'] : []),
  ...['运动户外','图书文具'].filter(g=>groups.value.includes(g)), '我的收藏',
])
const hot = ['蓝牙耳机','双肩背包','机械键盘','保温杯','篮球','护眼台灯']
const featured = ['机械键盘','运动鞋','咖啡','双肩背包','折叠手机','洗面奶','篮球','保温杯','笔记本','蓝牙耳机']
const category = computed(() => String(route.query.category || ''))
const search = computed(() => String(route.query.q || ''))
const sort = computed(() => String(route.query.sort || ''))
const isDigital = computed(() => category.value === '数码电子' || digital.includes(category.value))
const filtered = computed(() => !!(category.value || search.value))
const saved = ref([])
try {
  const ids = JSON.parse(localStorage.getItem('shop-favorites-v1') || '[]')
  if (Array.isArray(ids)) saved.value = ids
} catch { /* 浏览器禁用了存储时仅保存在本页 */ }
function favorite(id) {
  saved.value = saved.value.includes(id) ? saved.value.filter(x => x !== id) : [...saved.value, id]
  try { localStorage.setItem('shop-favorites-v1', JSON.stringify(saved.value)) } catch { /* 保留会话内收藏 */ }
}

async function loadProducts() {
  loading.value = true
  error.value = false
  try {
    const response = await fetch('/api/products')
    if (!response.ok) throw new Error()
    products.value = await response.json()
  } catch {
    error.value = true
  } finally {
    loading.value = false
  }
}

// 商品目录较小，全量加载一次，切换分类、关键词和排序时复用同一份数据。
const results = computed(() => {
  const group = category.value
  const term = search.value.toLowerCase()
  const list = products.value.filter(p => {
    if (term && !p.name.toLowerCase().includes(term)) return false
    switch (group) {
      case '': case '新品上架': return true
      case '数码电子': return digital.includes(p.category) || p.category === group
      case '百元好物': return Number(p.price) <= 100
      case '宿舍必备': return ['家居生活','家用电器'].includes(p.category)
      case '我的收藏': return saved.value.includes(p.id)
      default: return p.category === group
    }
  })
  if (sort.value === 'price_asc') return list.sort((a,b) => a.price - b.price)
  if (sort.value === 'price_desc') return list.sort((a,b) => b.price - a.price)
  if (group === '新品上架') return list.sort((a,b) => b.id - a.id)
  const rank = p => featured.includes(p.name) ? featured.indexOf(p.name) : featured.length
  if (!group && !term) list.sort((a,b) => rank(a) - rank(b))
  return list
})

function top() { window.scrollTo({ top: 0 }) }
function goToResults() { catalog.value?.scrollIntoView({block:'start'}) }
function browse(group, q = '') {
  const query = {}
  if (group && group !== '首页') query.category = group
  if (q.trim()) query.q = q.trim()
  keyword.value = q.trim()
  router.push({path:'/',query}).then(() => nextTick(group === '首页' ? top : goToResults))
}
function orderBy(value) {
  router.replace({query:{...route.query, sort:value || undefined}})
}
watch(search, value => { keyword.value = value }, {immediate:true})
onMounted(async () => {
  await loadProducts()
  if (filtered.value && !window.scrollY) await nextTick(goToResults)
})
</script>

<template>
  <div class="store">
    <div class="utility">
      <div class="wrap row">
        <span>欢迎来到好物商店！</span>
        <RouterLink v-if="currentUser" to="/account" class="accent">{{ currentUser.displayName }}</RouterLink>
        <template v-else>
          <RouterLink class="accent" to="/account">请登录</RouterLink>
          <RouterLink to="/account?mode=register">免费注册</RouterLink>
        </template>
        <div class="links row">
          <RouterLink to="/account"><Icon name="user"/>个人中心</RouterLink>
          <RouterLink to="/account/orders"><Icon name="orders"/>我的订单</RouterLink>
          <button @click="browse('我的收藏')"><Icon name="heart"/>我的收藏</button>
        </div>
      </div>
    </div>
    <header>
      <div class="wrap mast">
        <button class="logo" @click="browse('首页')" aria-label="好物商店首页">
          <svg viewBox="0 0 52 56" aria-hidden="true">
            <path d="M15 19V14a11 11 0 0 1 22 0v5" stroke="currentColor" stroke-width="4" fill="none"/>
            <path fill="currentColor" d="M5 17q0-4 5-4h32q5 0 5 4l3 29q0 7-7 7H9q-7 0-7-7Z"/>
            <path d="M15 29c3 14 19 14 22 0" fill="none" stroke="white" stroke-width="4" stroke-linecap="round"/>
          </svg>
          <span>好物商店<small>GOOD CAMPUS LIFE</small></span>
        </button>
        <div class="search-area">
          <form role="search" @submit.prevent="browse(category,keyword)">
            <Icon name="search"/>
            <input v-model="keyword" type="search" aria-label="搜索商品" :placeholder="category ? '在「'+category+'」中搜索' : '搜索你想要的好物'" />
            <button>搜索</button>
          </form>
          <div class="hot row"><span>热搜</span><button v-for="word in hot" :key="word" @click="browse('',word)">{{ word }}</button></div>
        </div>
        <RouterLink to="/cart" class="basket"><Icon name="cart"/>我的购物车<b>{{ totalCount }}</b></RouterLink>
      </div>
      <nav aria-label="商城导航">
        <div class="wrap row">
          <button class="all" @click="browse('')"><Icon name="grid"/>全部商品分类</button>
          <div class="tabs row">
            <button v-for="item in nav" :key="item" :class="{selected: item === (isDigital ? '数码电子' : category || '首页')}" @click="browse(item)">{{ item }}</button>
          </div>
        </div>
      </nav>
    </header>

    <div class="wrap">
      <div class="market">
        <aside class="menu" aria-label="商品分类">
          <button v-for="[group,icon,hint] in categories" :key="group" :class="{picked: category === group || (group === '数码电子' && isDigital)}" @click="browse(group)">
            <Icon :name="icon"/><strong :title="group">{{ group }}</strong><small>{{ hint }}</small><Icon name="right"/>
          </button>
        </aside>
        <StoreShowcase :products="products" @browse="browse"/>
        <aside class="panel">
          <section class="profile">
            <svg class="avatar" viewBox="0 0 80 80" aria-hidden="true">
              <circle cx="40" cy="40" r="39" fill="#d0f4ee"/>
              <path d="M19 33q0-5 5-5h32q5 0 5 5l4 26q0 5-6 5H21q-6 0-6-5Z" fill="#ffb151"/>
              <path d="M30 32V24a10 10 0 1 1 20 0v8" stroke="#c47427" stroke-width="4" stroke-linecap="round" fill="none"/>
              <g fill="#543625"><circle cx="31" cy="44" r="2.4"/><circle cx="49" cy="44" r="2.4"/></g>
              <path d="M34 51q6 8 12 0" fill="none" stroke="#543625" stroke-width="2.8" stroke-linecap="round"/>
              <path d="m64 11 2 6 6 2-6 2-2 6-2-6-6-2 6-2Z" fill="#10aea0"/>
            </svg>
            <strong>Hi，{{ currentUser?.displayName || '欢迎来到好物商店' }}</strong>
            <div class="entry row" v-if="currentUser"><RouterLink to="/account">进入个人中心</RouterLink></div>
            <div class="entry row" v-else><RouterLink to="/account">登录</RouterLink><RouterLink to="/account?mode=register">免费注册</RouterLink></div>
          </section>
          <div class="shortcuts row">
            <RouterLink to="/account/orders"><Icon name="orders"/>我的订单</RouterLink>
            <button @click="browse('我的收藏')"><Icon name="heart"/>我的收藏</button>
            <RouterLink to="/cart"><Icon name="cart"/>购物车</RouterLink>
          </div>
          <section class="news">
            <h2><Icon name="bell"/>商城快讯</h2>
            <button @click="browse('新品上架')"><b>上新</b>校园生活好物上架啦</button>
            <button @click="browse('百元好物')"><b>精选</b>百元以内实用好物</button>
            <button @click="browse('宿舍必备')"><b>推荐</b>宿舍焕新购物清单</button>
          </section>
        </aside>
      </div>

      <section ref="catalog" class="catalog" aria-labelledby="catalog-title">
        <div class="heading row">
          <h2 id="catalog-title">{{ search ? (category ? category+' · ' : '') + '“' + search + '” 的搜索结果' : category || '为你推荐' }}</h2>
          <span v-if="!loading && !error" aria-live="polite">共 {{ results.length }} 件</span>
          <button class="accent" v-if="filtered" @click="browse('')">查看全部</button>
          <select aria-label="商品排序" :value="sort" @change="orderBy($event.target.value)">
            <option value="">综合排序</option><option value="price_asc">价格从低到高</option><option value="price_desc">价格从高到低</option>
          </select>
        </div>
        <div v-if="isDigital" class="sub row">
          <button v-for="item in ['数码电子',...digitalGroups]" :key="item" :class="{picked:category===item}" @click="browse(item)">{{ item==='数码电子'?'全部数码':item }}</button>
        </div>
        <p v-if="category==='我的收藏'" class="muted">收藏保存在当前浏览器中。</p>
        <p v-if="loading" class="status">正在加载商品……</p>
        <p v-else-if="error" class="status error">商品加载失败，请检查 Java 后端和 MySQL。<button @click="loadProducts">重新加载</button></p>
        <p v-else-if="!results.length" class="status">{{ category==='我的收藏' ? '点击商品右上角的爱心，就可以在这里找到它。' : '没有找到相关商品，换个关键词试试。' }}</p>
        <div v-else class="products">
          <article v-for="product in results" :key="product.id">
            <button class="favorite" :aria-label="'收藏' + product.name" :aria-pressed="saved.includes(product.id)" @click="favorite(product.id)"><Icon name="heart"/></button>
            <RouterLink :to="'/products/'+product.id">
              <div class="photo"><img v-if="product.imageUrl" :src="product.imageUrl" :alt="product.name" loading="lazy"/><span v-else>暂无图片</span></div>
              <div class="info">
                <h3>{{ product.name }}</h3>
                <p>{{ product.description }}</p>
              </div>
            </RouterLink>
            <div class="buy row">
              <strong><small>¥</small>{{ formatPrice(product.price) }}</strong>
              <span>库存 {{ product.stock }}</span>
              <button :disabled="product.stock <= 0 || recentlyAddedId === product.id" :aria-label="product.name+'加入购物车'" :title="product.stock > 0 ? '加入购物车' : '已售罄'" @click="showCartFeedback(product,addToCart(product))">
                <Icon :name="recentlyAddedId === product.id ? 'check':'cart'"/>
              </button>
            </div>
          </article>
        </div>
        <button class="return" title="返回顶部" @click="top"><Icon name="top"/>返回顶部</button>
      </section>
    </div>
  </div>
</template>

<style scoped src="./catalog.css"></style>
