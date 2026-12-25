<script setup>
import { ref, computed, onMounted, onUnmounted } from 'vue'
import { RouterLink } from 'vue-router'
import Icon from './ShopIcon.vue'

const props = defineProps({ products: Array })
const emit = defineEmits(['browse'])
const campaigns = [
  { item: '蓝牙耳机', label: '数码精选', title: '好声音，随身听', copy: '轻巧蓝牙耳机，通勤路上自在聆听', tone: 'sky' },
  { item: '机械键盘', label: '桌面好物', title: '敲出好灵感', copy: '紧凑机械键盘，为书桌留出更多空间', tone: 'lilac' },
  { item: '折叠手机', label: '随身数码', title: '展开新视界', copy: '折叠手机，让大屏轻松装进口袋', tone: 'sand' },
  { item: '无线鼠标', label: '学习装备', title: '轻巧随心动', copy: '无线鼠标，告别桌面线材束缚', tone: 'mint' },
]
const features = computed(() => [
  ['宿舍焕新', '家居生活', 'bedding'],
  ['元气零食', '食品饮料', 'cookies'],
  ['运动时光', '运动户外', 'sneakers'],
].filter(([,group]) => props.products.some(p => p.category === group)))
const slides = computed(() => campaigns.map(s => ({
  ...s, product: props.products.find(p => p.name === s.item && p.imageUrl),
})).filter(s => s.product))
const index = ref(0)
const active = computed(() => slides.value[index.value] || slides.value[0])
const hovering = ref(false)
const paused = ref(window.matchMedia('(prefers-reduced-motion: reduce)').matches)
let timer
onMounted(() => {
  timer = setInterval(() => {
    if (paused.value || hovering.value || document.hidden || !slides.value.length) return
    index.value = (index.value + 1) % slides.value.length
  }, 7500)
})
onUnmounted(() => clearInterval(timer))
</script>

<template>
  <section class="showcase" aria-label="主题推荐">
    <div class="carousel" :class="active?.tone" @mouseenter="hovering = true" @mouseleave="hovering = false">
      <RouterLink v-if="active" :key="active.item" :to="'/products/' + active.product.id" class="slide" @focus="paused = true">
        <div class="art">
          <img :src="active.product.imageUrl" :alt="active.item" fetchpriority="high" />
        </div>
        <div class="copy">
          <small>{{ active.label }}</small>
          <h1>{{ active.title }}</h1>
          <p>{{ active.copy }}</p>
          <span>立即选购 <Icon name="arrow"/></span>
        </div>
      </RouterLink>
      <div v-else class="copy"><h1>校园生活好物</h1><p>从教室到宿舍，找到日常所需</p></div>
      <div v-if="slides.length > 1" class="controls">
        <button v-for="(s,i) in slides" :key="s.item" :aria-label="'展示' + s.item" :aria-pressed="active.item === s.item" @click="index = i"><i /></button>
        <button :aria-label="paused ? '播放轮播' : '暂停轮播'" @click="paused = !paused"><Icon :name="paused ? 'play' : 'pause'"/></button>
      </div>
    </div>
    <div class="features">
      <button v-for="[label, category, key] in features" :key="key" @click="emit('browse', category)">
        <img :src="'/products/life/' + key + '.webp'" alt="" />
        <span>{{ label }}<small>去逛逛 <Icon name="right"/></small></span>
      </button>
    </div>
  </section>
</template>

<style scoped>
.showcase { display:grid; grid-template-rows:1fr 112px; gap:12px; min-width:0; container-type:inline-size; }
.carousel { position:relative; overflow:hidden; border-radius:14px; display:grid; align-items:center; isolation:isolate; background:linear-gradient(112deg,#dff7ff,#b2e0f6); color:#15385b; --accent:#1077a1; }
.lilac { background:linear-gradient(110deg,#f0eeff,#d4dafa); --accent:#5a59aa; }
.sand { background:linear-gradient(110deg,#fff4d9,#ffd8bb); --accent:#a74c20; color:#572e22; }
.mint { background:linear-gradient(110deg,#e4f9ec,#adebd6); --accent:#007566; color:#184639; }
.slide { display:flex; align-items:center; height:100%; text-decoration:none; animation:appear .45s ease-out; }
.art { position:absolute; inset:0 0 0 auto; width:52%; display:grid; place-items:center; }
.art::before,.art::after { content:''; position:absolute; width:82%; aspect-ratio:1; border:1px solid #ffffffcf; border-radius:50%; background:#ffffff29; }
.art::after { width:105%; height:42%; transform:rotate(-28deg); background:none; }
.art img { position:absolute; width:100%; height:118%; object-fit:contain; mix-blend-mode:multiply; mask-image:radial-gradient(ellipse closest-side,black 64%,transparent 100%); z-index:1; }
.copy { position:relative; margin-left:6%; max-width:53%; padding-bottom:10px; }
.copy small { color:var(--accent); font-weight:700; letter-spacing:3px; font-size:clamp(11px,2cqw,14px); display:flex; gap:10px; align-items:center; }
.copy small::after { content:''; width:25px; height:2px; background:currentColor; }
.copy h1 { font-size:clamp(20px,6.15cqw,48px); letter-spacing:-.045em; margin:10px 0 8px; line-height:1.25; }
.copy p { font-size:clamp(12px,2.2cqw,16px); margin:0 0 24px; opacity:.85; }
.copy span { background:var(--accent); color:white; display:inline-flex; align-items:center; gap:12px; border-radius:30px; padding:10px 19px; font-size:14px; font-weight:600; }
.slide:hover span { filter:brightness(1.12); }
.controls { position:absolute; bottom:7px; left:50%; transform:translateX(-50%); display:flex; align-items:center; }
.controls button { padding:0 4px; height:28px; display:grid; place-items:center; background:none; color:var(--accent); border:0; font-size:13px; }
.controls i { width:7px; height:7px; border-radius:6px; background:#fff; }
.controls button[aria-pressed=true] i { background:var(--accent); width:22px; }
.features { display:grid; grid-template-columns:repeat(3,1fr); gap:12px; }
.features button { position:relative; text-align:left; overflow:hidden; color:#624329; font-size:clamp(14px,2.65cqw,20px); font-weight:750; border:none; border-radius:12px; background:#fbefdb; padding:0 0 0 8%; }
.features button:nth-child(2) { background:#ffe7da; color:#8a391c; }
.features button:nth-child(3) { background:#e1f1e9; color:#24553d; }
.features img { width:65%; height:100%; object-fit:cover; position:absolute; top:0; right:0; mask-image:linear-gradient(to right,transparent,black 58%); transition:transform .3s; }
.features button:hover img { transform:scale(1.07); }
.features span { position:relative; }
.features small { display:flex; align-items:center; gap:3px; font-size:12px; margin-top:7px; font-weight:500; }
@keyframes appear { from { opacity:.4; transform:translateX(5px) } }
@media (max-width: 960px) { .showcase {grid-template-rows:260px 100px} }
@media (max-width: 620px) {
  .showcase { grid-template-rows:clamp(198px,52vw,260px) 78px; gap:9px; }
  .features { gap:7px; }
  .features button { font-size:clamp(12px,3.5vw,16px); }
  .features small { font-size:11px; }
  .features img { width:56%; }
  .copy p { font-size:11px; max-width:12em; margin-bottom:13px; }
  .copy h1 { margin:6px 0; }
  .copy span { font-size:12px; padding:7px 12px; }
  .controls { bottom:0; }
}
@media (prefers-reduced-motion: reduce) { .slide { animation:none } .features img { transition:none } }
</style>
