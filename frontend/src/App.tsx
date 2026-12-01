import { useCallback, useEffect, useState } from 'react'
import { api, ApiError, type Post } from './api'
import { AuthForm } from './components/AuthForm'
import { CoffeeLoader } from './components/CoffeeLoader'
import { PostForm } from './components/PostForm'
import { PostItem } from './components/PostItem'
import { useSession } from './useSession'

// The server sleeps when idle and takes ~17 s to wake. While it does, show the coffee screen
// (only if loading is slow) and quietly retry instead of showing an error.
export const SLOW_MS = 1000
export const RETRY_MS = 1500
export const GIVE_UP_MS = 60_000
const isWaking = (err: unknown) =>
  err instanceof TypeError || (err instanceof ApiError && [502, 503, 504].includes(err.status))
const pause = (ms: number) => new Promise((r) => setTimeout(r, ms))

export default function App() {
  const { session, signIn, signOut } = useSession()
  const [posts, setPosts] = useState<Post[]>([])
  const [error, setError] = useState<string | null>(null)
  const [page, setPage] = useState(0)
  const [hasMore, setHasMore] = useState(false)
  const [loadingMore, setLoadingMore] = useState(false)
  const [loading, setLoading] = useState(true)
  const [slow, setSlow] = useState(false)
  const token = session?.token

  const refresh = useCallback(async () => {
    setLoading(true)
    const slowTimer = setTimeout(() => setSlow(true), SLOW_MS)
    const started = Date.now()
    try {
      for (;;) {
        try {
          const first = await api.listPosts(token, 0)
          setPosts(first.content)
          setPage(0)
          setHasMore(first.hasNext)
          setError(null)
          return
        } catch (err) {
          if (!isWaking(err) || Date.now() - started > GIVE_UP_MS) {
            setError((err as Error).message)
            return
          }
          await pause(RETRY_MS)
        }
      }
    } finally {
      clearTimeout(slowTimer)
      setLoading(false)
      setSlow(false)
    }
  }, [token])

  async function loadMore() {
    if (loadingMore) return
    setLoadingMore(true)
    try {
      const next = await api.listPosts(token, page + 1)
      // New posts shift page boundaries, so skip any we already show.
      setPosts((ps) => [...ps, ...next.content.filter((n) => !ps.some((p) => p.id === n.id))])
      setPage(next.page)
      setHasMore(next.hasNext)
    } catch (err) {
      setError((err as Error).message)
    } finally {
      setLoadingMore(false)
    }
  }

  useEffect(() => {
    void refresh()
  }, [refresh])

  const replace = (updated: Post) => setPosts((ps) => ps.map((p) => (p.id === updated.id ? updated : p)))

  async function create(content: string) {
    const post = await api.createPost(token!, content)
    setPosts((ps) => [post, ...ps])
  }

  async function toggleLike(post: Post) {
    replace(await (post.likedByMe ? api.unlike(token!, post.id) : api.like(token!, post.id)))
  }

  async function remove(post: Post) {
    await api.deletePost(token!, post.id)
    setPosts((ps) => ps.filter((p) => p.id !== post.id))
  }

  return (
    <main>
      <header className="row">
        <h1>Message Board</h1>
        {session && (
          <span>
            @{session.username}{' '}
            <button className="link" onClick={signOut}>
              Log out
            </button>
          </span>
        )}
      </header>

      {session ? <PostForm onSubmit={create} /> : <AuthForm onSignedIn={signIn} />}
      {error && <p role="alert">{error}</p>}

      <section aria-label="posts">
        {loading && slow && <CoffeeLoader />}
        {!loading && posts.length === 0 && <p className="muted">No posts yet.</p>}
        {posts.map((p) => (
          <PostItem
            key={p.id}
            post={p}
            currentUser={session?.username ?? null}
            onToggleLike={toggleLike}
            onDelete={remove}
          />
        ))}
        {hasMore && (
          <button className="link" onClick={loadMore} disabled={loadingMore}>
            {loadingMore ? 'Loading…' : 'Load more'}
          </button>
        )}
      </section>
    </main>
  )
}
