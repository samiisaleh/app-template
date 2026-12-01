import { vi } from 'vitest'

type Result = { status?: number; body?: unknown }
type Handler = (init: RequestInit, url: URL) => Result | Promise<Result>

/**
 * Minimal fetch stub: route "METHOD /api/path" -> handler.
 * Unrouted calls fail the test loudly.
 */
export function mockFetch(routes: Record<string, Handler>) {
  const fn = vi.fn(async (url: string, init: RequestInit = {}) => {
    const key = `${init.method ?? 'GET'} ${url.split('?')[0]}`
    const handler = routes[key]
    if (!handler) throw new Error(`Unmocked request: ${key}`)
    const { status = 200, body } = await handler(init, new URL(url, 'http://localhost'))
    return new Response(status === 204 ? null : JSON.stringify(body), { status })
  })
  vi.stubGlobal('fetch', fn)
  return fn
}

export const page = <T,>(content: T[], number = 0, totalPages = 1) => ({
  content,
  page: { size: 20, number, totalElements: content.length, totalPages },
})
