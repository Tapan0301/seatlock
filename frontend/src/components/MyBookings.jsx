import { useEffect, useState } from 'react'
import { api } from '../api.js'

function Countdown({ until }) {
  const [now, setNow] = useState(Date.now())
  useEffect(() => {
    const t = setInterval(() => setNow(Date.now()), 1000)
    return () => clearInterval(t)
  }, [])
  const left = Math.max(0, Math.floor((new Date(until) - now) / 1000))
  const m = String(Math.floor(left / 60)).padStart(2, '0')
  const s = String(left % 60).padStart(2, '0')
  return <span className={left < 60 ? 'timer low' : 'timer'}>{left ? `${m}:${s}` : 'expired'}</span>
}

export default function MyBookings({ userId, bookings, remember, notify }) {
  const [busyId, setBusyId] = useState(null)

  // Refresh statuses from the server (holds can expire, payments can settle in the background).
  useEffect(() => {
    let stop = false
    const sync = async () => {
      for (const b of bookings) {
        if (b.status === 'CONFIRMED' || b.status === 'RELEASED' || b.status === 'FAILED') continue
        try {
          const { data } = await api.booking(userId, b.id)
          if (!stop && data.status !== b.status) remember(data)
        } catch { /* ignore */ }
      }
    }
    sync()
    const t = setInterval(sync, 5000)
    return () => { stop = true; clearInterval(t) }
  }, [bookings, userId, remember])

  const act = async (b, kind) => {
    setBusyId(b.id)
    try {
      const { status, data } = kind === 'confirm' ? await api.confirm(userId, b.id) : await api.cancel(userId, b.id)
      remember(data)
      if (status === 202) notify('warn', '202 — payment is still processing; status will update shortly.')
      else notify('ok', `${status} — booking #${b.id} is now ${data.status}`)
    } catch (err) {
      notify('err', `${err.status}: ${err.message}`)
      try { remember((await api.booking(userId, b.id)).data) } catch { /* ignore */ }
    } finally {
      setBusyId(null)
    }
  }

  if (bookings.length === 0) return <div className="card empty">No bookings for <b>{userId}</b> yet. Hold a seat on the Seat map.</div>

  return (
    <div className="card">
      <h2>Bookings for {userId}</h2>
      <table className="table">
        <thead>
          <tr><th>#</th><th>Event</th><th>Seat id</th><th>Amount</th><th>Status</th><th>Hold timer</th><th>Payment ref</th><th></th></tr>
        </thead>
        <tbody>
          {bookings.map((b) => (
            <tr key={b.id}>
              <td>{b.id}</td>
              <td>{b.eventId}</td>
              <td>{b.seatId}</td>
              <td>₹{Number(b.amount).toFixed(2)}</td>
              <td><span className={`badge ${b.status}`}>{b.status}</span>{b.failureReason && <div className="muted small">{b.failureReason}</div>}</td>
              <td>{b.status === 'PENDING' ? <Countdown until={b.holdExpiresAt} /> : '—'}</td>
              <td className="mono">{b.paymentRef || '—'}</td>
              <td className="actions">
                {b.status === 'PENDING' && (
                  <>
                    <button className="primary" disabled={busyId === b.id} onClick={() => act(b, 'confirm')}>Pay &amp; confirm</button>
                    <button disabled={busyId === b.id} onClick={() => act(b, 'cancel')}>Cancel</button>
                  </>
                )}
              </td>
            </tr>
          ))}
        </tbody>
      </table>
    </div>
  )
}
