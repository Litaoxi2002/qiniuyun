import { flushPromises, mount } from '@vue/test-utils';
import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest';
import { ElButton, ElForm, ElFormItem, ElInput } from 'element-plus';
import App from '../App.vue';

describe('App', () => {
  beforeEach(() => {
    vi.useFakeTimers();
  });

  afterEach(() => {
    vi.useRealTimers();
    vi.restoreAllMocks();
  });

  it('submits a PR URL and renders the fetched review result', async () => {
    const fetchMock = vi.fn()
      .mockResolvedValueOnce(jsonResponse({
        taskId: 'task-001',
        prUrl: 'https://github.com/octocat/Hello-World/pull/1347',
        status: 'PENDING',
        pullRequest: null,
        reviewResult: null,
        errorMessage: null
      }))
      .mockResolvedValueOnce(jsonResponse({
        taskId: 'task-001',
        prUrl: 'https://github.com/octocat/Hello-World/pull/1347',
        status: 'SUCCESS',
        pullRequest: {
          owner: 'octocat',
          repo: 'Hello-World',
          number: 1347,
          title: 'Improve pull request coverage',
          author: 'monalisa',
          state: 'open',
          baseBranch: 'main',
          headBranch: 'feature/review-task',
          htmlUrl: 'https://github.com/octocat/Hello-World/pull/1347',
          changedFiles: 2,
          files: [
            {
              filename: 'backend/src/main/java/com/example/codereview/controller/ReviewController.java',
              status: 'modified',
              additions: 10,
              deletions: 0,
              changes: 10,
              patch: '@@ -28,6 +28,16 @@ public class ReviewController {'
            }
          ]
        },
        reviewResult: {
          summary: 'PR "Improve pull request coverage" changes 2 files with 32 additions and 1 deletion.',
          overallRiskLevel: 'HIGH',
          highRiskIssues: [
            {
              title: 'Controller contract change needs downstream verification',
              riskLevel: 'HIGH',
              filename: 'backend/src/main/java/com/example/codereview/controller/ReviewController.java',
              problem: 'The API response shape changed in production code.',
              reason: 'The PR modifies controller logic and related tests, which can affect frontend parsing and existing integrations.',
              suggestion: 'Validate response compatibility and add assertions for the new fields in end-to-end flows.'
            },
            {
              title: 'Additional regression scenario needs verification',
              riskLevel: 'MEDIUM',
              filename: 'backend/src/test/java/com/example/codereview/ReviewControllerTest.java',
              problem: 'Test coverage changed alongside controller behavior.',
              reason: 'The PR updates runtime code and related assertions, so stale test assumptions may hide edge cases.',
              suggestion: 'Re-check the changed assertions against the latest API response and add missing negative-path coverage.'
            }
          ],
          affectedFiles: [
            'backend/src/main/java/com/example/codereview/controller/ReviewController.java',
            'backend/src/test/java/com/example/codereview/ReviewControllerTest.java'
          ],
          reviewComments: [
            {
              filename: 'backend/src/main/java/com/example/codereview/controller/ReviewController.java',
              body: 'Please verify that clients consuming /api/reviews can handle the new response fields and nullable patch content.'
            }
          ]
        },
        errorMessage: null
      }));

    vi.stubGlobal('fetch', fetchMock);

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

    await wrapper.get('input').setValue('https://github.com/octocat/Hello-World/pull/1347');
    await wrapper.get('[data-testid="submit-review-task"]').trigger('click');
    await flushPromises();
    await vi.runAllTimersAsync();
    await flushPromises();

    expect(fetchMock).toHaveBeenNthCalledWith(
      1,
      '/api/reviews',
      expect.objectContaining({
        method: 'POST'
      })
    );
    expect(fetchMock).toHaveBeenNthCalledWith(2, '/api/reviews/task-001');
    expect(wrapper.text()).toContain('Improve pull request coverage');
    expect(wrapper.text()).toContain('SUCCESS');
    expect(wrapper.text()).toContain('HIGH');
    expect(wrapper.text()).toContain('Controller contract change needs downstream verification');
    expect(wrapper.text()).toContain('Additional regression scenario needs verification');
    expect(wrapper.text()).toContain('Please verify that clients consuming /api/reviews can handle the new response fields and nullable patch content.');
  });

  it('renders the backend error when review creation fails', async () => {
    const fetchMock = vi.fn()
      .mockResolvedValueOnce(jsonResponse({
        taskId: 'task-002',
        prUrl: 'https://github.com/octocat/Hello-World/pull/9999',
        status: 'FAILED',
        pullRequest: null,
        reviewResult: null,
        errorMessage: 'GitHub pull request not found'
      }));

    vi.stubGlobal('fetch', fetchMock);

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

    await wrapper.get('input').setValue('https://github.com/octocat/Hello-World/pull/9999');
    await wrapper.get('[data-testid="submit-review-task"]').trigger('click');
    await flushPromises();

    expect(fetchMock).toHaveBeenCalledTimes(1);
    expect(wrapper.text()).toContain('FAILED');
    expect(wrapper.text()).toContain('GitHub pull request not found');
  });

  it('ignores stale polling responses from an older task', async () => {
    let resolveFirstPoll!: (value: MockJsonResponse) => void;
    const firstPollPromise = new Promise<MockJsonResponse>((resolve) => {
      resolveFirstPoll = resolve;
    });

    const fetchMock = vi.fn()
      .mockResolvedValueOnce(jsonResponse({
        taskId: 'task-001',
        prUrl: 'https://github.com/octocat/Hello-World/pull/1347',
        status: 'PENDING',
        pullRequest: null,
        reviewResult: null,
        errorMessage: null
      }))
      .mockReturnValueOnce(firstPollPromise)
      .mockResolvedValueOnce(jsonResponse({
        taskId: 'task-002',
        prUrl: 'https://github.com/octocat/Hello-World/pull/9999',
        status: 'FAILED',
        pullRequest: null,
        reviewResult: null,
        errorMessage: 'GitHub pull request not found'
      }));

    vi.stubGlobal('fetch', fetchMock);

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

    await wrapper.get('input').setValue('https://github.com/octocat/Hello-World/pull/1347');
    await wrapper.get('[data-testid="submit-review-task"]').trigger('click');
    await flushPromises();
    await vi.runAllTimersAsync();
    await flushPromises();

    await wrapper.get('input').setValue('https://github.com/octocat/Hello-World/pull/9999');
    await wrapper.get('[data-testid="submit-review-task"]').trigger('click');
    await flushPromises();

    expect(wrapper.text()).toContain('GitHub pull request not found');
    expect(wrapper.text()).toContain('FAILED');

    resolveFirstPoll(jsonResponse({
      taskId: 'task-001',
      prUrl: 'https://github.com/octocat/Hello-World/pull/1347',
      status: 'SUCCESS',
      pullRequest: {
        owner: 'octocat',
        repo: 'Hello-World',
        number: 1347,
        title: 'Improve pull request coverage',
        author: 'monalisa',
        state: 'open',
        baseBranch: 'main',
        headBranch: 'feature/review-task',
        htmlUrl: 'https://github.com/octocat/Hello-World/pull/1347',
        changedFiles: 1,
        files: []
      },
      reviewResult: {
        summary: 'stale result',
        overallRiskLevel: 'HIGH',
        highRiskIssues: [],
        affectedFiles: [],
        reviewComments: []
      },
      errorMessage: null
    }));
    await flushPromises();

    expect(wrapper.text()).toContain('GitHub pull request not found');
    expect(wrapper.text()).not.toContain('Improve pull request coverage');
    expect(wrapper.text()).not.toContain('stale result');
  });

  it('fills the input with a recommended demo PR when the example button is clicked', async () => {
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

    await wrapper.get('[data-testid="fill-demo-pr"]').trigger('click');

    expect((wrapper.get('input').element as HTMLInputElement).value).toBe(
      'https://github.com/octocat/Hello-World/pull/1347'
    );
    expect(wrapper.text()).toContain('推荐演示用的公开 GitHub PR');
  });

  it('shows stronger empty-state guidance before the first task is created', () => {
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

    expect(wrapper.text()).toContain('填充示例 PR');
    expect(wrapper.text()).toContain('当前阶段使用真实 GitHub 数据 + Mock AI 结果');
    expect(wrapper.text()).toContain('先输入一个 GitHub PR 链接并创建任务');
  });

  it('shows next-step guidance when the review task fails', async () => {
    const fetchMock = vi.fn()
      .mockResolvedValueOnce(jsonResponse({
        taskId: 'task-003',
        prUrl: 'https://github.com/octocat/Hello-World/pull/404',
        status: 'FAILED',
        pullRequest: null,
        reviewResult: null,
        errorMessage: 'GitHub pull request not found'
      }));

    vi.stubGlobal('fetch', fetchMock);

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

    await wrapper.get('input').setValue('https://github.com/octocat/Hello-World/pull/404');
    await wrapper.get('[data-testid="submit-review-task"]').trigger('click');
    await flushPromises();

    expect(wrapper.text()).toContain('请确认该 PR 仍然存在');
    expect(wrapper.text()).toContain('仓库或 PR 编号是否正确');
  });

  it('shows request retry guidance when task creation fails before a task is created', async () => {
    const fetchMock = vi.fn()
      .mockResolvedValueOnce(errorResponse('请求失败，请稍后重试'));

    vi.stubGlobal('fetch', fetchMock);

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

    await wrapper.get('input').setValue('https://github.com/octocat/Hello-World/pull/404');
    await wrapper.get('[data-testid="submit-review-task"]').trigger('click');
    await flushPromises();

    expect(wrapper.text()).toContain('请检查后端服务或网络连接');
    expect(wrapper.text()).toContain('稍后重试');
  });
});

type MockJsonResponse = Pick<Response, 'ok' | 'json'>;

function jsonResponse(payload: unknown): MockJsonResponse {
  return {
    ok: true,
    json: async () => payload
  };
}

function errorResponse(message: string): MockJsonResponse {
  return {
    ok: false,
    json: async () => ({ message })
  };
}
