import { useState, type FormEvent } from 'react'

const MAX = 500

export function PostForm({ onSubmit }: { onSubmit: (content: string) => Promise<void> }) {
  const [content, setContent] = useState('')

  async function submit(e: FormEvent) {
    e.preventDefault()
    if (!content.trim()) return
    await onSubmit(content)
    setContent('')
  }

  return (
    <form onSubmit={submit} className="card">
      <textarea
        placeholder="What's on your mind?"
        value={content}
        maxLength={MAX}
        onChange={(e) => setContent(e.target.value)}
      />
      <div className="row">
        <small>
          {content.length}/{MAX}
        </small>
        <button type="submit" disabled={!content.trim()}>
          Post
        </button>
      </div>
    </form>
  )
}
