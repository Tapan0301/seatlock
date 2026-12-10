import { useState } from 'react'
import { api } from '../api.js'

// Fires N concurrent holds for the same seat from N different users. Exactly one should win.
export default function RaceTest({ eventId, notify }) {
  const [users, setUsers] = useState(30)
  const [result, setResult] = useState(null)
  const [busy, setBusy] = useState(false)

  const run = async () => {
    setBusy(true)
    setResult(null)
    try {
      const { data: seats } = await api.seats('race-admin', eventId)
      const seat = seats.find((s) => s.status === 'AVAILABLE')
      if (!seat) { notify('err', 'No available seat left in this event'); return }

      const n = Number(users)
      const t0 = performance.now()
      const outcomes = await Promise.all(
        Array.from({ length: n }, (_, i) =>
          api.hold(`racer-${Date.now()}-${i}`, eventId, seat.id)
            .then((r) => ({ status: r.status }))
            .catch((e) => ({ status: e.status, code: e.code })),
        ),
      )
      const ms = Math.round(performance.now() - t0)
      const tally = outcomes.reduce((t, o) => ({ ...t, [o.status]: (t[o.status] || 0) + 1 }), {})
      setResult({ seat, n, ms, tally })
      notify(tally[201] === 1 ? 'ok' : 'warn', `${tally[201] || 0} winner(s) out of ${n}`)
    } catch (e) {
      notify('err', `${e.status}: ${e.message}`)
    } finally {
      setBusy(false)
    }
  }

  if (!eventId) return <div className="card empty">Choose an event first.</div>

  return (
    <div className="card">
      <h2>Race test — many users, one seat</h2>
      <p className="muted">
        Sends N holds for the first available seat at the same moment, each from a different user, so the gateway's
        per-user rate limit doesn't interfere. The locking strategy must let exactly one through; the rest get 409.
      </p>
      <div className="row">
        <label>Users <input type="number" min="2" max="200" value={users} onChange={(e) => setUsers(e.target.value)} /></label>
        <button className="primary" disabled={busy} onClick={run}>{busy ? 'Racing…' : 'Start race'}</button>
      </div>
      {result && (
        <div className="race-result">
          <div className="big">Seat {result.seat.rowLabel}{result.seat.seatNumber} · {result.n} users · {result.ms} ms</div>
          <div className="bars">
            {Object.entries(result.tally).map(([code, count]) => (
              <div key={code} className={`bar s${code}`}>
                <b>{code}</b>
                <span style={{ width: `${(count / result.n) * 100}%` }} />
                <em>{count}</em>
              </div>
            ))}
          </div>
          <p className={result.tally[201] === 1 ? 'pass' : 'fail'}>
            {result.tally[201] === 1 ? 'PASS — exactly one winner, no oversell.' : 'Check — expected exactly one 201.'}
          </p>
        </div>
      )}
    </div>
  )
}
