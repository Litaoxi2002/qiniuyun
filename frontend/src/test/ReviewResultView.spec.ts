import { mount } from '@vue/test-utils';
import { describe, expect, it, vi } from 'vitest';
import ReviewResultView from '../views/ReviewResultView.vue';
import type { ReviewTaskResponse } from '../types/review';

describe('ReviewResultView', () => {
  it('renders a risk-first dashboard for successful review tasks', async () => {
    const writeText = vi.fn().mockResolvedValue(undefined);
    Object.assign(navigator, {
      clipboard: {
        writeText
      }
    });

    const wrapper = mount(ReviewResultView, {
      props: {
        task: buildSuccessTask(),
        loading: false,
        requestError: null
      }
    });

    expect(wrapper.text()).toContain('风险总览');
    expect(wrapper.text()).toContain('HIGH');
    expect(wrapper.text()).toContain('SUCCESS');
    expect(wrapper.text()).toContain('octocat/Hello-World');
    expect(wrapper.text()).toContain('main ← feature/review-task');
    expect(wrapper.text()).toContain('2 个文件');
    expect(wrapper.text()).toContain('+13');
    expect(wrapper.text()).toContain('-1');
    expect(wrapper.text()).toContain('Controller contract change needs downstream verification');
    expect(wrapper.text()).toContain('Additional regression scenario needs verification');
    expect(wrapper.text()).toContain('优先关注文件');
    expect(wrapper.text()).toContain('基于结构化结果和变更上下文');
    expect(wrapper.text()).not.toContain('docs/phase1-notes.md');
    expect(wrapper.findAll('button')).toHaveLength(2);

    await wrapper.find('[data-testid="copy-comment-0"]').trigger('click');

    expect(writeText).toHaveBeenCalledWith(
      'backend/src/main/java/com/example/codereview/controller/ReviewController.java：Please verify that clients consuming /api/reviews can handle the new response fields and nullable patch content.'
    );
    expect(wrapper.text()).toContain('已复制');
  });

  it('keeps the overview area visible for failed tasks', () => {
    const wrapper = mount(ReviewResultView, {
      props: {
        task: {
          taskId: 'task-002',
          prUrl: 'https://github.com/octocat/Hello-World/pull/9999',
          status: 'FAILED',
          pullRequest: null,
          reviewResult: null,
          errorMessage: 'GitHub pull request not found'
        },
        loading: false,
        requestError: null
      }
    });

    expect(wrapper.text()).toContain('风险总览');
    expect(wrapper.text()).toContain('FAILED');
    expect(wrapper.text()).toContain('GitHub pull request not found');
    expect(wrapper.text()).toContain('任务失败');
  });

  it('shows retry feedback when clipboard write fails', async () => {
    const writeText = vi.fn().mockRejectedValue(new Error('clipboard denied'));
    Object.assign(navigator, {
      clipboard: {
        writeText
      }
    });

    const wrapper = mount(ReviewResultView, {
      props: {
        task: buildSuccessTask(),
        loading: false,
        requestError: null
      }
    });

    await wrapper.find('[data-testid="copy-comment-0"]').trigger('click');
    await Promise.resolve();

    expect(writeText).toHaveBeenCalledTimes(1);
    expect(wrapper.text()).toContain('复制失败，请重试');
  });

  it('falls back to document copy when clipboard api is unavailable', async () => {
    Object.assign(navigator, {
      clipboard: undefined
    });

    const execCommand = vi.fn().mockReturnValue(true);
    Object.defineProperty(document, 'execCommand', {
      value: execCommand,
      configurable: true
    });

    const wrapper = mount(ReviewResultView, {
      props: {
        task: buildSuccessTask(),
        loading: false,
        requestError: null
      }
    });

    await wrapper.find('[data-testid="copy-comment-0"]').trigger('click');

    expect(execCommand).toHaveBeenCalledWith('copy');
    expect(wrapper.text()).toContain('已复制');
  });
});

function buildSuccessTask(): ReviewTaskResponse {
  return {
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
        },
        {
          filename: 'backend/src/test/java/com/example/codereview/ReviewControllerTest.java',
          status: 'modified',
          additions: 3,
          deletions: 1,
          changes: 4,
          patch: '@@ -44,6 +44,8 @@ class ReviewControllerTest {'
        }
      ]
    },
    reviewResult: {
      summary: 'PR "Improve pull request coverage" changes 2 files with 13 additions and 1 deletion.',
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
        'backend/src/test/java/com/example/codereview/ReviewControllerTest.java',
        'docs/phase1-notes.md'
      ],
      reviewComments: [
        {
          filename: 'backend/src/main/java/com/example/codereview/controller/ReviewController.java',
          body: 'Please verify that clients consuming /api/reviews can handle the new response fields and nullable patch content.'
        },
        {
          filename: 'backend/src/test/java/com/example/codereview/ReviewControllerTest.java',
          body: 'Add a negative-path assertion for blank PR URLs to match the updated controller guard.'
        }
      ]
    },
    errorMessage: null
  };
}
