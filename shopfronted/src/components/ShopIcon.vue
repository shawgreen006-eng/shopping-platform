<script setup>
defineProps({ name: { type: String, required: true } })
const paths = {
  user: 'M16 7a4 4 0 1 1-8 0 4 4 0 0 1 8 0ZM4 21v-1a8 6 0 0 1 16 0v1Z',
  orders: 'M8 5H5v16h14V5h-3M9 3h6v4H9zM9 12h6M9 16h4',
  heart: 'M12 21 3.9 13C-1 8 5 0 10.2 4.9L12 6.6l1.8-1.7C19 0 25 8 20.1 13Z',
  cart: 'M2 3h3l3 13h11l2.5-9H6M11 20a1 1 0 1 1-2 0 1 1 0 1 1 2 0m8 0a1 1 0 1 1-2 0 1 1 0 1 1 2 0',
  search: 'M18 10.5a7.5 7.5 0 1 1-15 0 7.5 7.5 0 1 1 15 0ZM16 16l5 5',
  grid: 'M3 3h7v7H3zM14 3h7v7h-7zM3 14h7v7H3zM14 14h7v7h-7z',
  right: 'm9 6 6 6-6 6', arrow: 'M4 12h16m-6-6 6 6-6 6', top:'M5 4h14M12 21V8m-6 6 6-6 6 6',
  digital: 'M2 5h14v12H2zM9 17v3m-4 0h8M15 9h7v12h-7zM18 18h1',
  shirt: 'm8 3-6 3 2 5 3-1v11h10V10l3 1 2-5-6-3c-1 5-7 5-8 0Z',
  coffee: 'M3 8h14v5a7 7 0 0 1-7 7 7 7 0 0 1-7-7ZM17 9h2a3 3 0 0 1 0 6h-2M6 3l1 2m4-2 1 2M3 21h15',
  care: 'M4 21V10h6v11zM5 10V5l4-2v7m5-2h7v13h-7zM16 8V4h3v4m-3-4V2h6M14 13h7M4 16h6',
  sofa: 'M5 10V7c0-4 14-4 14 0v3M6 14v-2a2 2 0 0 0-4 0v6h20v-6a2 2 0 0 0-4 0v2ZM5 18v2m14-2v2',
  book: 'M12 6Q8 3 2 5v14q5-2 10 1 5-3 10-1V5q-6-2-10 1v14',
  ball: 'M22 12a10 10 0 1 1-20 0 10 10 0 1 1 20 0ZM5 5l14 14M5 19 19 5M2 10q11 2 12 12m-4-20q1 10 12 12',
  home: 'M4 3h16v18H4zM4 8h16M7 5.5h1m4 0h4m0 9a4 4 0 1 1-8 0 4 4 0 0 1 8 0Z',
  bell: 'M3 10h4l12-5v14L7 14H3zM7 14l2 6H6l-2-6m17-4v4',
  pause: 'M8 5v14m8-14v14', play:'M7 5v14l11-7Z', check:'m4 12 5 5L20 6',
}
</script>

<template>
  <svg class="shop-icon" viewBox="0 0 24 24" width="1em" height="1em" fill="none"
    stroke="currentColor" stroke-width="1.7" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true">
    <path :d="paths[name]" />
  </svg>
</template>
