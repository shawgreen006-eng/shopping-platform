<script setup>
import { computed, ref, onMounted, nextTick } from 'vue'
import { send } from '../../account'

const dialog = ref(null)
const draft = ref({})
const original = ref(null)
const saving = ref(false)
const problem = ref('')
const notice = ref('')
const images = ref([])
const imageBroken = ref(false)
const categoryRows = ref([])

async function openEditor(product = null) {
  notice.value = problem.value = ''
  imageBroken.value = false
  original.value = product
  draft.value = {
    name: product?.name ?? '',
    categoryId: categoryRows.value.find(c=>c.name===(product?.category || category.value))?.id ?? '',
    price: product?.price ?? '', stock: product?.stock ?? 0,
    imageUrl: product?.imageUrl ?? '', description: product?.description ?? '',
  }
  await nextTick()
  dialog.value.showModal()
}

async function save() {
  if (saving.value || imageBroken.value) return
  saving.value = true
  problem.value = ''
  const old = original.value
  try {
    await send(old ? '/api/seller/products/'+old.id+'/edit' : '/api/seller/products',
      { ...draft.value, original: old })
    dialog.value.close()
    notice.value = old ? '已更新商品' : '已新增商品'
    if (!old) keyword.value = category.value = ''
    await loadProducts(old ? currentPage.value : 1)
  } catch (e) {
    problem.value = e.message
  } finally {
    saving.value = false
  }
}

async function remove(product) {
  if (saving.value || !confirm('确定删除「'+product.name+'」吗？商品将从商城移除，历史订单保留。此操作无法撤销。')) return
  saving.value = true
  notice.value = problem.value = ''
  try {
    await send('/api/seller/products/'+product.id+'/delete',product)
    notice.value = '已删除「'+product.name+'」'
    await loadProducts(currentPage.value)
  } catch(e) {
    problem.value = e.message
  } finally {
    saving.value = false
  }
}

// 保存商品列表
const products = ref([])

// products 保留本次查询的全部结果，表格只显示当前页
const pageSize = 10
const currentPage = ref(1)
const tableContainer = ref(null)
const totalPages = computed(() => Math.ceil(products.value.length / pageSize))
const startIndex = computed(() => (currentPage.value - 1) * pageSize)
const pageProducts = computed(() =>
  products.value.slice(startIndex.value, startIndex.value + pageSize)
)

function changePage(page) {
  if (page < 1 || page > totalPages.value) return
  currentPage.value = page
  if (tableContainer.value) tableContainer.value.scrollTop = 0
}

// 保存搜索关键词
const keyword = ref('')

// 保存当前选择的分类
const category = ref('')

// 保存所有商品分类
const categories = ref([])

// 加载状态
const loading = ref(false)

// 错误提示
const error = ref('')

// 获取商品数据
async function loadProducts(page = 1) {
  if (loading.value) return
  loading.value = true
  error.value = ''

  try {
    const [catalog, groups] = await Promise.all([fetch('/api/products'),fetch('/api/seller/categories')])
    if (!catalog.ok || !groups.ok) throw new Error()
    const list = await catalog.json()
    categoryRows.value = (await groups.json()).categories
    categories.value = categoryRows.value.map(c => c.name)
    images.value = list.filter(p=>p.imageUrl)
    products.value = list.filter(p => (!category.value || p.category===category.value) &&
      p.name.toLowerCase().includes(keyword.value.trim().toLowerCase())).reverse()
    currentPage.value = Math.max(1,Math.min(page,totalPages.value))
    if (!dialog.value?.open) problem.value = ''
  } catch (err) {
    error.value = '商品加载失败，请检查后端服务'
  } finally {
    loading.value = false
  }
}

// 重置搜索条件
function resetSearch() {
  keyword.value = ''
  category.value = ''
  loadProducts()
}

// 页面加载时获取商品
onMounted(() => loadProducts())
</script>
<template>
  <div class="products-page">

    <!-- 页面标题 -->
    <div class="page-header">
      <h2>商品管理</h2>
      <span v-if="!loading && !error">共 {{ products.length }} 件商品</span>
      <button class="search-btn" :disabled="loading || saving || !!error" @click="openEditor()">＋ 新增商品</button>
    </div>

    <p v-if="notice" role="status" class="success">{{ notice }}</p>
    <p v-if="problem && !dialog?.open" role="alert" class="error">{{ problem }}</p>
    <dialog ref="dialog" aria-labelledby="productTitle" @cancel="saving && $event.preventDefault()" @close="problem=''">
      <form class="editor" @submit.prevent="save">
        <h2 id="productTitle">{{ original ? '编辑商品 #'+original.id : '新增商品' }}</h2>
        <label>商品名称<input required maxlength="100" v-model.trim="draft.name" autofocus></label>
        <label>商品分类<select required v-model="draft.categoryId">
          <option value="" disabled>选择分类</option>
          <option v-for="c in categoryRows" :key="c.id" :value="c.id">{{ c.name }}</option>
        </select></label>
        <label>售价（元）<input type="number" min="0.01" max="99999999.99" step="0.01" required v-model.number="draft.price"></label>
        <label>库存（件）<input type="number" min="0" max="2147483647" step="1" required v-model.number="draft.stock"></label>
        <label class="wide">商品描述<textarea v-model="draft.description" rows="3" maxlength="255"></textarea></label>
        <label class="wide">商品图片（选填）
          <input v-model.trim="draft.imageUrl" list="library" maxlength="255" placeholder="/products/文件名.webp" @input="imageBroken=false">
          <datalist id="library"><option v-for="p in images" :key="p.id" :value="p.imageUrl">{{ p.name }}</option></datalist>
          <small>可选已有图片，或将新图放入 shopfronted/public/products 后填写路径。</small>
        </label>
        <div class="wide" v-if="draft.imageUrl">
          <img v-if="draft.imageUrl.startsWith('/products/') && !draft.imageUrl.includes('..')" :key="draft.imageUrl" :src="draft.imageUrl" alt="商品预览" class="product-image" @load="imageBroken=false" @error="imageBroken=true">
          <span v-if="imageBroken || !draft.imageUrl.startsWith('/products/')" class="error">请检查图片路径和文件名</span>
        </div>
        <span v-if="problem" role="alert" class="error wide">{{ problem }}</span>
        <button type="button" class="reset-btn" :disabled="saving" @click="dialog.close()">取消</button>
        <button class="search-btn" :disabled="saving || imageBroken || !draft.name?.trim()">{{ saving?'保存中…':'保存商品' }}</button>
      </form>
    </dialog>
    <!-- 搜索区域 -->
    <form class="search-bar" @submit.prevent="loadProducts()">

      <input
        v-model="keyword"
        type="search"
        placeholder="请输入商品名称"
      />

      <select v-model="category">
        <option value="">全部分类</option>

        <option
          v-for="item in categories"
          :key="item"
          :value="item"
        >
          {{ item }}
        </option>
      </select>

      <button
        type="submit"
        class="search-btn"
        :disabled="loading"
      >
        搜索
      </button>

      <button
        type="button"
        class="reset-btn"
        :disabled="loading"
        @click="resetSearch"
      >
        重置
      </button>

    </form>

    <!-- 加载状态 -->
    <p v-if="loading">正在加载商品……</p>

    <!-- 错误提示 -->
    <p v-else-if="error" class="error">
      {{ error }}
    </p>

    <!-- 没有商品 -->
    <p v-else-if="products.length === 0">
      没有找到相关商品
    </p>

    <!-- 商品表格 -->
    <template v-else>
      <div ref="tableContainer" class="table-container" tabindex="0"
           role="region" aria-label="商品列表">

        <table>
          <thead>
            <tr>
              <th>商品编号</th>
              <th>商品图片</th>
              <th>商品名称</th>
              <th>商品分类</th>
              <th>商品价格</th>
              <th>商品库存</th>
              <th>库存状态</th><th>操作</th>
            </tr>
          </thead>

          <tbody>
            <tr
              v-for="product in pageProducts"
              :key="product.id"
            >

              <td>{{ product.id }}</td>

              <td>
                <img
                  v-if="product.imageUrl"
                  :src="product.imageUrl"
                  :alt="product.name"
                  class="product-image"
                  loading="lazy"
                />
                <span v-else>暂无图片</span>
              </td>

              <td>{{ product.name }}</td>

              <td>{{ product.category }}</td>

              <td class="price">
                ¥{{ Number(product.price).toFixed(2) }}
              </td>

              <td>{{ product.stock }}</td>

              <td>
                <span v-if="product.stock <= 0" class="sold-out">
                  已售罄
                </span>

                <span v-else-if="product.stock <= 10" class="low-stock">
                  库存不足
                </span>

                <span v-else class="normal-stock">
                  库存正常
                </span>
              </td>

              <td class="operations">
                <button class="reset-btn" :disabled="saving" @click="openEditor(product)">编辑</button>
                <button class="remove" :disabled="saving" @click="remove(product)">删除</button>
              </td>
            </tr>
          </tbody>

        </table>

      </div>

      <nav class="pagination" aria-label="商品分页">
        <span aria-live="polite">
          第 {{ startIndex + 1 }}–{{ startIndex + pageProducts.length }} 件
          · 第 {{ currentPage }} / {{ totalPages }} 页
        </span>
        <div class="page-buttons">
          <button :disabled="currentPage === 1" @click="changePage(currentPage - 1)">上一页</button>
          <button v-for="page in totalPages" :key="page"
                  :aria-current="page === currentPage ? 'page' : undefined"
                  :aria-label="'第 ' + page + ' 页'"
                  @click="changePage(page)">
            {{ page }}
          </button>
          <button :disabled="currentPage === totalPages" @click="changePage(currentPage + 1)">下一页</button>
        </div>
      </nav>
    </template>

  </div>
</template>

<style scoped>
.products-page {
  background: white;
  border-radius: 14px;
  padding: 28px;
  box-shadow: 0 3px 12px rgba(0, 0, 0, 0.04);
}

.page-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-bottom: 25px;
}

.page-header h2 {
  margin: 0;
  font-size: 22px;
  color: #20343b;
}

.page-header span {
  color: #849298;
  font-size: 14px;
}

.search-bar {
  display: flex;
  gap: 12px;
  margin-bottom: 25px;
  flex-wrap: wrap;
}

.search-bar input,
.search-bar select {
  padding: 10px 15px;
  border: 1px solid #dce3e7;
  border-radius: 8px;
  font-size: 14px;
  background: white;
}

.search-bar input {
  width: 260px;
  max-width: 100%;
}

.search-bar input:focus,
.search-bar select:focus {
  outline: 2px solid #079e98;
}

button {
  padding: 10px 22px;
  border: none;
  border-radius: 8px;
  cursor: pointer;
  transition: 0.2s;
}

.search-btn {
  background: #079e98;
  color: white;
}

.search-btn:hover {
  background: #007e79;
}

.reset-btn {
  background: #edf1f4;
  color: #53636b;
}

.reset-btn:hover {
  background: #dfe7ec;
}

.table-container {
  /* 给表格独立的滚动区域，表头始终贴着区域顶部 */
  max-height: max(280px, calc(100vh - 385px));
  max-height: max(280px, calc(100dvh - 385px));
  overflow: auto;
  border-radius: 8px;
}

table {
  width: 100%;
  min-width: 760px;
  border-collapse: separate;
  border-spacing: 0;
  text-align: left;
}

th {
  position: sticky;
  top: 0;
  z-index: 1;
  box-shadow: 0 1px 0 #dce3e7;
  background: #f5f8fa;
  color: #52646d;
  padding: 16px;
  font-size: 14px;
  white-space: nowrap;
}

td {
  padding: 14px 16px;
  border-bottom: 1px solid #edf1f3;
  font-size: 14px;
  color: #34454e;
}

tbody tr:hover {
  background: #f5fbfa;
}

.product-image {
  width: 60px;
  height: 60px;
  object-fit: cover;
  border-radius: 8px;
  background: #f4f4f4;
}

.price {
  color: #e85d3e;
  font-weight: bold;
}

.normal-stock,
.low-stock,
.sold-out {
  display: inline-block;
  padding: 5px 10px;
  border-radius: 6px;
  font-size: 12px;
  white-space: nowrap;
}

.normal-stock {
  color: #16875b;
  background: #e4f7ed;
}

.low-stock {
  color: #b77913;
  background: #fff3d6;
}

.sold-out {
  color: #d03939;
  background: #ffe6e6;
}

.error {
  color: red;
}

.pagination {
  display: flex;
  flex-wrap: wrap;
  justify-content: space-between;
  align-items: center;
  gap: 12px;
  margin-top: 18px;
  color: #52646d;
  font-size: 14px;
}

.page-buttons {
  display: flex;
  flex-wrap: wrap;
  gap: 6px;
}

.page-buttons button {
  min-width: 34px;
  min-height: 34px;
  padding: 6px 9px;
  background: white;
  color: #34454e;
  border: 1px solid #dce3e7;
}

.page-buttons button:hover:not(:disabled) {
  border-color: #007e79;
}

.page-buttons button[aria-current="page"] {
  background: #007e79;
  border-color: #007e79;
  color: white;
}

.page-buttons button:disabled {
  opacity: .45;
  cursor: not-allowed;
}

@media (max-width: 768px) {
  .products-page {
    padding: 15px;
  }

  .table-container {
    max-height: 55vh;
  }

  .search-bar input {
    width: 100%;
  }
}
.page-header{flex-wrap:wrap;gap:12px}
.operations{white-space:nowrap;position:sticky;right:0;background:white}
th:last-child{right:0;z-index:2}
.operations button{padding:8px 12px}
.remove{margin-left:6px;background:#fff0ec;color:#b43b24}
.success{color:#00786e}
button:disabled{opacity:.5;cursor:not-allowed}
dialog{width:min(520px,92vw);border:0;border-radius:18px;padding:24px;color:#20343b;box-sizing:border-box}
dialog::backdrop{background:#102d3466}
.editor{display:grid;grid-template-columns:repeat(2,minmax(0,1fr));gap:16px}
.editor h2,.wide{grid-column:1/-1;margin:0}
.editor label{display:grid;gap:7px;font-size:14px}
.editor :is(input,textarea,select){width:100%;min-width:0;box-sizing:border-box;border:1px solid #cedcde;border-radius:8px;padding:10px;font:inherit;background:white}
.editor small{color:#53636b;overflow-wrap:anywhere}
@media(max-width:540px){.editor label{grid-column:1/-1}}
</style>
