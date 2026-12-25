import { createRouter, createWebHistory } from 'vue-router'
import CatalogView from './views/CatalogView.vue'
import CartView from './views/CartView.vue'
import ProductView from './views/ProductView.vue'
import AccountView from './views/AccountView.vue'
import PaymentView from './views/PaymentView.vue'
import SellerView from './views/SellerView.vue'
import Dashboard from './views/Seller/Dashboard.vue'
import Products from './views/Seller/Products.vue'
import Categories from './views/Seller/Categories.vue'
import Orders from './views/Seller/Orders.vue'
import Statistics from './views/Seller/Statistics.vue'

export default createRouter({
  history: createWebHistory(import.meta.env.BASE_URL),
  routes: [
    { path: '/', component: CatalogView },
    { path: '/cart', component: CartView },
    { path: '/payment/:id', component: PaymentView },
    { path: '/products/:id', component: ProductView },
    { path: '/account', component: AccountView },
    { path: '/account/mail', component: AccountView },
    { path: '/account/orders', component: AccountView },
    { path: '/:pathMatch(.*)*', redirect: '/' },
    {
      path: '/seller',
      component: SellerView,
      meta: { seller: true },

      children: [
        { path: '', component: Dashboard },
        { path: 'products', component: Products },
        { path: 'categories', component: Categories },
        { path: 'orders', component: Orders },
        { path: 'statistics', component: Statistics },
      ]
    },
  ],
  scrollBehavior(to, from, savedPosition) {
    if (to.path === '/' && (from.path === '/' || savedPosition)) return false
    return savedPosition || { top: 0 }
  },
})
