import type { ReviewTaskResponse } from '../types/review';

export async function createReviewTask(prUrl: string): Promise<ReviewTaskResponse> {
  return request('/api/reviews', {
    method: 'POST',
    headers: {
      'Content-Type': 'application/json'
    },
    body: JSON.stringify({ prUrl })
  });
}

export async function getReviewTask(taskId: string): Promise<ReviewTaskResponse> {
  return request(`/api/reviews/${taskId}`);
}

async function request(input: string, init?: RequestInit): Promise<ReviewTaskResponse> {
  const response = init ? await fetch(input, init) : await fetch(input);
  const payload = await response.json() as ReviewTaskResponse | { message?: string };

  if (!response.ok) {
    const message = 'message' in payload && typeof payload.message === 'string'
      ? payload.message
      : '请求失败，请稍后重试';
    throw new Error(message);
  }

  return payload as ReviewTaskResponse;
}
