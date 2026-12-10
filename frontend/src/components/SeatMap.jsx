import { useCallback, useEffect, useMemo, useState } from 'react'
import { api } from '../api.js'

const money = (v) => `₹${Number(v).toLocaleString('en-IN', { minimumFractionDigits: 2 })}`

export default function SeatMap({ userId, eventId, notify, onHeld }) {
  const [seats, setSeats] = useState([])
  const [error, setError] = useState(null)
  const [selected, setSelected] = useState(null)
  const [busy, setBusy] = useState(false)

  const refresh = useCallback(async () => {
    if (!eventId) return
    try {
      const { data } = await api.seats(userId, eventId)
      setSeats(data)
      setError(null)
    } catch (err) {
      setError(`${err.status}: ${err.message}`)
    }
  }, [userId, eventId])

  useEffect(() => {
    setSelected(null)
    refresh()
    const t = setInterval(refresh, 3000) // live view: other users' holds appear within 3 s
    return () => clearInterval(t)
  }, [refresh])

  const rows = useMemo(() => {
    const byRow = {}
    for (const s of seats) (byRow[s.rowLabel] ||= []).push(s)
    return Object.entries(byRow)
      .sort(([a], [b]) => a.localeCompare(b))
      .map(([row, list]) => [row, list.sort((a, b) => a.seatNumber - b.seatNumber)])
  }, [seats])

  const counts = useMemo(() => seats.reduce((c, s) => ({ ...c, [s.status]: (c[s.status] || 0) + 1 }), {}), [seats])

  const hold = async () => {
    setBusy(true)
    try {
      const { status, data } = await api.hold(userId, eventId, selected.id)
      notify('ok', `${status} — seat ${selected.rowLabel}${selected.seatNumber} held. Pay before the timer ends.`)
      setSelected(null)
      onHeld(data)
    } catch (err) {
      notify('err', err.status === 409 ? `409 — seat already taken (${err.code || 'SEAT_UNAVAILABLE'})` : `${err.status}: ${err.message}`)
      refresh()
    } finally {
      setBusy(false)
    }
  }

  if (!eventId) return <div className="card empty">Choose an event at the top, or create one in the Admin tab.</div>

  return (
    <div className="grid-seat">
      <div className="card">
        <div className="card-head">
          <h2>Event #{eventId} seat map</h2>
          <button onClick={refresh}>Refresh</button>
        </div>
        {error && <div className="alert">{error}</div>}
        <div className="legend">
          <span><i className="seat AVAILABLE" /> available {counts.AVAILABLE || 0}</span>
          <span><i className="seat HELD" /> held {counts.HELD || 0}</span>
          <span><i className="seat BOOKED" /> booked {counts.BOOKED || 0}</span>
        </div>
        <div className="stage">STAGE</div>
        <div className="seatmap">
          {rows.map(([row, list]) => (
            <div className="seat-row" key={row}>
              <span className="row-label">{row}</span>
              {list.map((s) => (
                <button
                  key={s.id}
                  className={`seat ${s.status} ${selected?.id === s.id ? 'selected' : ''}`}
                  disabled={s.status !== 'AVAILABLE'}
                  title={`${row}${s.seatNumber} · ${s.status} · ${money(s.price)}`}
                  onClick={() => setSelected(s)}
                >
                  {s.seatNumber}
                </button>
              ))}
            </div>
          ))}
        </div>
      </div>

      <div className="card side">
        <h2>Your selection</h2>
        {!selected && <p className="muted">Click a green seat.</p>}
        {selected && (
          <>
            <div className="big">{selected.section} · {selected.rowLabel}{selected.seatNumber}</div>
            <div className="price">{money(selected.price)}</div>
            <p className="muted">Holding reserves the seat for a few minutes. Confirm it in My bookings to pay.</p>
            <button className="primary wide" disabled={busy} onClick={hold}>{busy ? 'Holding…' : 'Hold this seat'}</button>
          </>
        )}
      </div>
    </div>
  )
}
