import Vue from 'vue';
import axios from "axios";
import App from './App.vue'
import './registerServiceWorker'
import plugins from './plugins'
import router from './router'
import store from './store'
import echarts from './assets/js/echarts.min.js'

Vue.config.productionTip = false;
Vue.prototype.$axios = axios;
Vue.use(plugins, {
	// 修正（2026-08-09）：API baseURL 改为相对路径
	// 原代码：host: "http://127.0.0.1:5000/",
	// 报错：GET http://127.0.0.1:5000/api/... net::ERR_CONNECTION_REFUSED
	// 修复：改为 "/"，让请求走当前页面的 host
	//      → https://192.168.33.61:30443/admin/api/...
	//      → 被 nginx gateway 反代到 agri-server:23500
	host: "/",
	// host: "http://localhost:5000/"
});

import JsonExcel from 'vue-json-excel'
Vue.component('downloadExcel', JsonExcel)

new Vue({
  router,
  store,
  echarts,
  render: h => h(App)
}).$mount('#app')
