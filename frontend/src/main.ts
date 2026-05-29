import { createApp } from 'vue';
import { ElButton, ElForm, ElFormItem, ElInput } from 'element-plus';
import 'element-plus/es/components/button/style/css';
import 'element-plus/es/components/form/style/css';
import 'element-plus/es/components/form-item/style/css';
import 'element-plus/es/components/input/style/css';
import App from './App.vue';
import './styles.css';

createApp(App)
  .component('ElButton', ElButton)
  .component('ElForm', ElForm)
  .component('ElFormItem', ElFormItem)
  .component('ElInput', ElInput)
  .mount('#app');
