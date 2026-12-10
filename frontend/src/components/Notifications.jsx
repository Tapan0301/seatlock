import { useEffect, useState } from 'react'
import { api } from '../api.js'

export default function Notifications({ userId }) {
  const [items, setItems] = useState([])
  const [error, setError] = useState(null)

  useEffect(() => {
    let stop = false
    const load = async () => {
      try {
        const { data } = await api.notifications(userId)
        if (!stop) { setItems(data); setError(null) }
      } catch (err) {
        if (!stop) setError(`${err.status}: ${err.message}`)
      }
    }
    load()
    const t = setInterval(load, 3000)
    return () => { stop = true; clearInterval(t) }
  }, [userId])

  return (
    <div className="card">
      <h2>Notifications for {userId}</h2>
      <p className="muted">Delivered by notification-service from Kafka events (outbox → booking-events topic). Refreshes every 3 s.</p>
      {error && <div className="alert">{error}</div>}
      {items.length === 0 && !error && <p className="muted">Nothing yet. Hold or confirm a seat and watch this list.</p>}
      <ul className="feed">
        {items.map((n) => (
          <li key={n.id}>
            <span className={`badge ${n.type?.replace('BOOKING_', '')}`}>{n.type}</span>
            <span>{n.message}</span>
            <span className="muted small">booking #{n.bookingId} · {new Date(n.createdAt).toLocaleTimeString()}</span>
          </li>
        ))}
      </ul>
    </div>
  )
}
