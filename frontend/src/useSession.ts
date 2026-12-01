import { useCallback, useState } from 'react'
import type { Session } from './api'

const KEY = 'session'

function load(): Session | null {
  try {
    const raw = localStorage.getItem(KEY)
    return raw ? (JSON.parse(raw) as Session) : null
  } catch {
    return null
  }
}

/** Logged-in user, persisted across reloads. */
export function useSession() {
  const [session, setSession] = useState<Session | null>(load)

  const signIn = useCallback((s: Session) => {
    localStorage.setItem(KEY, JSON.stringify(s))
    setSession(s)
  }, [])

  const signOut = useCallback(() => {
    localStorage.removeItem(KEY)
    setSession(null)
  }, [])

  return { session, signIn, signOut }
}
