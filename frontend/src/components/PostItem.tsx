import type { Post } from '../api'

interface Props {
  post: Post
  currentUser: string | null
  onToggleLike: (post: Post) => void
  onDelete: (post: Post) => void
}

export function PostItem({ post, currentUser, onToggleLike, onDelete }: Props) {
  return (
    <article className="card">
      <header className="row">
        <strong>@{post.author}</strong>
        <time dateTime={post.createdAt}>{new Date(post.createdAt).toLocaleString()}</time>
      </header>
      <p>{post.content}</p>
      <footer className="row">
        <button
          className="link"
          disabled={!currentUser}
          aria-pressed={post.likedByMe}
          onClick={() => onToggleLike(post)}
          title={currentUser ? '' : 'Log in to like'}
        >
          {post.likedByMe ? '♥' : '♡'} {post.likeCount}
        </button>
        {currentUser === post.author && (
          <button className="link danger" onClick={() => onDelete(post)}>
            Delete
          </button>
        )}
      </footer>
    </article>
  )
}
