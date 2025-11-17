import { createApp } from 'vue'
import ElementPlus from 'element-plus'
import 'element-plus/dist/index.css'
import './style.css'
import App from './App.vue'


import * as ElementPlusIconsVue from '@element-plus/icons-vue'

// 创建Vue应用实例
const app = createApp(App)
for (const [key, component] of Object.entries(ElementPlusIconsVue)) {
  app.component(key, component)
}
// 使用Element Plus
app.use(ElementPlus, { zIndex: 3000 })

// 挂载应用到DOM元素
app.mount('#app')

// 添加全局对象polyfill以解决sockjs-client在浏览器中的兼容性问题
if (typeof global === 'undefined') {
  window.global = window;
}
// 添加Element Plus消息提示全局配置
app.config.globalProperties.$message = ElementPlus.Message
app.config.globalProperties.$confirm = ElementPlus.MessageBox