import { render, screen } from '@testing-library/react'
import { afterEach, describe, expect, it, vi } from 'vitest'
import App from './App'
import { mockFetch, page } from './test/fakeApi'

const post = { id: 1, author: 'alice', content: 'Good morning', createdAt: '2026-01-01T00:00:00Z', likeCount: 0, likedByMe: false }
const delay = (ms: number) => new Promise((r) => setTimeout(r, ms))

afterEach(() => vi.unstubAllGlobals())

describe('coffee wake-up screen', () => {
  it('shows the coffee screen while a sleeping server wakes, then the posts', async () => {
    mockFetch({ 'GET /api/posts': async () => (await delay(1300), { body: page([post]) }) })
    render(<App />)

    expect(await screen.findByText('The board is waking up ☕', {}, { timeout: 1500 })).toBeInTheDocument()
    expect(await screen.findByText('Good morning', {}, { timeout: 1500 })).toBeInTheDocument()
    expect(screen.queryByText('The board is waking up ☕')).not.toBeInTheDocument()
  })

  it('never flashes when the server is already awake', async () => {
    mockFetch({ 'GET /api/posts': () => ({ body: page([post]) }) })
    render(<App />)

    await screen.findByText('Good morning')
    await delay(1100) // past the "slow" threshold
    expect(screen.queryByText('The board is waking up ☕')).not.toBeInTheDocument()
  })

  it('quietly retries while the server is waking (502/503) instead of showing an error', async () => {
    let calls = 0
    mockFetch({
      'GET /api/posts': () => (++calls === 1 ? { status: 503, body: { detail: 'waking' } } : { body: page([post]) }),
    })
    render(<App />)

    expect(await screen.findByText('Good morning', {}, { timeout: 3000 })).toBeInTheDocument()
    expect(calls).toBe(2)
    expect(screen.queryByRole('alert')).not.toBeInTheDocument()
  })

  it('still shows real errors right away', async () => {
    mockFetch({ 'GET /api/posts': () => ({ status: 500, body: { detail: 'Something broke' } }) })
    render(<App />)

    expect(await screen.findByRole('alert')).toHaveTextContent('Something broke')
  })
})
