import { useEffect, useState } from 'react'

const MESSAGES = [
  'Brewing a fresh pot…',
  'The board was napping. Waking it gently…',
  'Grinding the beans…',
  'Finding its slippers…',
  'Pouring your coffee…',
  'Almost there!',
]

/** Shown while the server wakes from sleep (~17 s). Pure CSS animation, no images. */
export function CoffeeLoader() {
  const [i, setI] = useState(0)
  useEffect(() => {
    const t = setInterval(() => setI((n) => Math.min(n + 1, MESSAGES.length - 1)), 3000)
    return () => clearInterval(t)
  }, [])

  return (
    <div className="coffee card" role="status" aria-live="polite">
      <div className="cup" aria-hidden="true">
        <span className="steam s1" />
        <span className="steam s2" />
        <span className="steam s3" />
        <span className="mug" />
        <span className="handle" />
      </div>
      <strong>The board is waking up ☕</strong>
      <p className="muted">{MESSAGES[i]}</p>
      <div className="progress" aria-hidden="true">
        <span />
      </div>
      <small className="muted">It naps when nobody's around. Takes about 15 seconds.</small>
    </div>
  )
}
