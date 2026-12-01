import { useCallback, useEffect, useState } from 'react'
import { api, type Post } from './api'
import { AuthForm } from './components/AuthForm'
import { PostForm } from './components/PostForm'
import { PostItem } from './components/PostItem'
import { useSession } from './useSession'

export default function App() {
  const { session, signIn, signOut } = useSession()
  const [posts, setPosts] = useState<Post[]>([])
  const [error, setError] = useState<string | null>(null)
  const [page, setPage] = useState(0)
  const [hasMore, setHasMore] = useState(false)
  const [loadingMore, setLoadingMore] = useState(false)
  const token = session?.token

  const refresh = useCallback(async () => {
    try {
      const first = await api.listPosts(token, 0)
      setPosts(first.content)
      setPage(0)
      setHasMore(first.page.totalPages > 1)
      setError(null)
    } catch (err) {
      setError((err as Error).message)
    }
  }, [token])

  async function loadMore() {
    if (loadingMore) return
    setLoadingMore(true)
    try {
      const next = await api.listPosts(token, page + 1)
      // New posts shift page boundaries, so skip any we already show.
      setPosts((ps) => [...ps, ...next.content.filter((n) => !ps.some((p) => p.id === n.id))])
      setPage(next.page.number)
      setHasMore(next.page.number + 1 < next.page.totalPages)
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
        {posts.length === 0 && <p className="muted">No posts yet.</p>}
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
