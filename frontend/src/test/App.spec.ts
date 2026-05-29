import { mount } from '@vue/test-utils';
import { describe, expect, it } from 'vitest';
import { ElButton, ElForm, ElFormItem, ElInput } from 'element-plus';
import App from '../App.vue';

describe('App', () => {
  it('renders the review creation and result preview sections', () => {
    const wrapper = mount(App, {
      global: {
        components: {
          ElButton,
          ElForm,
          ElFormItem,
          ElInput
        }
      }
    });

    expect(wrapper.text()).toContain('创建 Review 任务');
    expect(wrapper.text()).toContain('Review 结果预览');
    expect(wrapper.text()).toContain('输入 GitHub Pull Request 链接');
  });
});
