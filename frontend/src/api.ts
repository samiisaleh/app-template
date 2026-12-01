// Thin typed client for the Spring Boot API. All endpoints live under /api.

export interface Post {
  id: number
  author: string
  content: string
  createdAt: string
  likeCount: number
  likedByMe: boolean
}

/** One page of results. No total count (it is expensive): `hasNext` says whether to offer "Load more". */
export interface Page<T> {
  content: T[]
  page: number
  size: number
  hasNext: boolean
}

export interface Session {
  token: string
  username: string
}

export class ApiError extends Error {
  readonly status: number
  constructor(status: number, message: string) {
    super(message)
    this.status = status
  }
}

async function request<T>(path: string, init: RequestInit = {}, token?: string): Promise<T> {
  const headers = new Headers(init.headers)
  if (init.body) headers.set('Content-Type', 'application/json')
  if (token) headers.set('Authorization', `Bearer ${token}`)

  const res = await fetch(`/api${path}`, { ...init, headers })
  if (!res.ok) {
    const problem = await res.json().catch(() => null)
    throw new ApiError(res.status, problem?.detail ?? `Request failed (${res.status})`)
  }
  return res.status === 204 ? (undefined as T) : res.json()
}

export const api = {
  register: (username: string, password: string) =>
    request<Session>('/auth/register', { method: 'POST', body: JSON.stringify({ username, password }) }),
  login: (username: string, password: string) =>
    request<Session>('/auth/login', { method: 'POST', body: JSON.stringify({ username, password }) }),
  listPosts: (token?: string, page = 0) => request<Page<Post>>(`/posts?page=${page}`, {}, token),
  createPost: (token: string, content: string) =>
    request<Post>('/posts', { method: 'POST', body: JSON.stringify({ content }) }, token),
  deletePost: (token: string, id: number) => request<void>(`/posts/${id}`, { method: 'DELETE' }, token),
  like: (token: string, id: number) => request<Post>(`/posts/${id}/like`, { method: 'PUT' }, token),
  unlike: (token: string, id: number) => request<Post>(`/posts/${id}/like`, { method: 'DELETE' }, token),
}
