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
            }
          ],
          affectedFiles: [
            'backend/src/main/java/com/example/codereview/controller/ReviewController.java'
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
    await wrapper.get('button').trigger('click');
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
    await wrapper.get('button').trigger('click');
    await flushPromises();

    expect(fetchMock).toHaveBeenCalledTimes(1);
    expect(wrapper.text()).toContain('FAILED');
    expect(wrapper.text()).toContain('GitHub pull request not found');
  });
});

function jsonResponse(payload: unknown) {
  return {
    ok: true,
    json: async () => payload
  } satisfies Pick<Response, 'ok' | 'json'>;
}
