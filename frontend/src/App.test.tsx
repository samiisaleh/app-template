import { render, screen, waitFor } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { afterEach, describe, expect, it, vi } from 'vitest'
import App from './App'
import type { Post } from './api'
import { mockFetch, page } from './test/fakeApi'

const post = (over: Partial<Post> = {}): Post => ({
  id: 1,
  author: 'alice',
  content: 'Hello world',
  createdAt: '2026-01-01T00:00:00Z',
  likeCount: 0,
  likedByMe: false,
  ...over,
})

const loginAs = (username: string) => localStorage.setItem('session', JSON.stringify({ token: 't', username }))

afterEach(() => vi.unstubAllGlobals())

describe('App', () => {
  it('shows posts to anonymous visitors with a login form and no delete buttons', async () => {
    mockFetch({ 'GET /api/posts': () => ({ body: page([post()]) }) })
    render(<App />)

    expect(await screen.findByText('Hello world')).toBeInTheDocument()
    expect(screen.getByRole('button', { name: 'Log in' })).toBeInTheDocument()
    expect(screen.queryByRole('button', { name: 'Delete' })).not.toBeInTheDocument()
    expect(screen.getByRole('button', { name: /♡ 0/ })).toBeDisabled()
  })

  it('logs in and then shows the post form', async () => {
    mockFetch({
      'GET /api/posts': () => ({ body: page([]) }),
      'POST /api/auth/login': () => ({ body: { token: 't', username: 'bob' } }),
    })
    render(<App />)
    const user = userEvent.setup()

    await user.type(screen.getByPlaceholderText('Username'), 'bob')
    await user.type(screen.getByPlaceholderText('Password'), 'password123')
    await user.click(screen.getByRole('button', { name: 'Log in' }))

    expect(await screen.findByPlaceholderText("What's on your mind?")).toBeInTheDocument()
    expect(screen.getByText('@bob')).toBeInTheDocument()
  })

  it('shows the server error on bad login', async () => {
    mockFetch({
      'GET /api/posts': () => ({ body: page([]) }),
      'POST /api/auth/login': () => ({ status: 401, body: { detail: 'Invalid username or password' } }),
    })
    render(<App />)
    const user = userEvent.setup()

    await user.type(screen.getByPlaceholderText('Username'), 'bob')
    await user.type(screen.getByPlaceholderText('Password'), 'nope')
    await user.click(screen.getByRole('button', { name: 'Log in' }))

    expect(await screen.findByRole('alert')).toHaveTextContent('Invalid username or password')
  })

  it('creates a post with the bearer token', async () => {
    loginAs('alice')
    const fetch = mockFetch({
      'GET /api/posts': () => ({ body: page([]) }),
      'POST /api/posts': () => ({ status: 201, body: post({ content: 'New one' }) }),
    })
    render(<App />)
    const user = userEvent.setup()

    await user.type(screen.getByPlaceholderText("What's on your mind?"), 'New one')
    await user.click(screen.getByRole('button', { name: 'Post' }))

    expect(await screen.findByText('New one')).toBeInTheDocument()
    const [, init] = fetch.mock.calls.find(([, i]) => i?.method === 'POST')!
    expect(new Headers(init!.headers).get('Authorization')).toBe('Bearer t')
  })

  it('toggles a like', async () => {
    loginAs('bob')
    mockFetch({
      'GET /api/posts': () => ({ body: page([post()]) }),
      'PUT /api/posts/1/like': () => ({ body: post({ likeCount: 1, likedByMe: true }) }),
    })
    render(<App />)

    await userEvent.click(await screen.findByRole('button', { name: /♡ 0/ }))

    expect(await screen.findByRole('button', { name: /♥ 1/ })).toHaveAttribute('aria-pressed', 'true')
  })

  it('lets authors delete only their own posts', async () => {
    loginAs('alice')
    mockFetch({
      'GET /api/posts': () => ({ body: page([post(), post({ id: 2, author: 'bob', content: 'Bob post' })]) }),
      'DELETE /api/posts/1': () => ({ status: 204 }),
    })
    render(<App />)

    await screen.findByText('Bob post')
    const deletes = screen.getAllByRole('button', { name: 'Delete' })
    expect(deletes).toHaveLength(1)

    await userEvent.click(deletes[0])
    await waitFor(() => expect(screen.queryByText('Hello world')).not.toBeInTheDocument())
    expect(screen.getByText('Bob post')).toBeInTheDocument()
  })

  it('loads older posts with "Load more" and hides it on the last page', async () => {
    mockFetch({
      'GET /api/posts': (_, url) =>
        url.searchParams.get('page') === '1'
          ? { body: page([post({ id: 1, content: 'Older' })], 1, 2) }
          : { body: page([post({ id: 2, content: 'Newer' })], 0, 2) },
    })
    render(<App />)

    await screen.findByText('Newer')
    await userEvent.click(screen.getByRole('button', { name: 'Load more' }))

    expect(await screen.findByText('Older')).toBeInTheDocument()
    expect(screen.getByText('Newer')).toBeInTheDocument()
    expect(screen.queryByRole('button', { name: 'Load more' })).not.toBeInTheDocument()
  })

  it('disables "Load more" while the next page is loading', async () => {
    let release!: () => void
    const gate = new Promise<void>((r) => (release = r))
    const fetch = mockFetch({
      'GET /api/posts': async (_, url) => {
        if (url.searchParams.get('page') !== '1') return { body: page([post({ id: 2, content: 'Newer' })], 0, 3) }
        await gate
        return { body: page([post({ id: 1, content: 'Older' })], 1, 3) }
      },
    })
    render(<App />)

    await screen.findByText('Newer')
    await userEvent.click(screen.getByRole('button', { name: 'Load more' }))

    const busy = screen.getByRole('button', { name: 'Loading…' })
    expect(busy).toBeDisabled()
    await userEvent.click(busy)
    release()

    expect(await screen.findByText('Older')).toBeInTheDocument()
    expect(screen.getByRole('button', { name: 'Load more' })).toBeEnabled()
    expect(fetch.mock.calls.filter(([u]) => String(u).includes('page=1'))).toHaveLength(1)
  })

  it('hides "Load more" when everything fits on one page', async () => {
    mockFetch({ 'GET /api/posts': () => ({ body: page([post()]) }) })
    render(<App />)

    await screen.findByText('Hello world')
    expect(screen.queryByRole('button', { name: 'Load more' })).not.toBeInTheDocument()
  })
})
