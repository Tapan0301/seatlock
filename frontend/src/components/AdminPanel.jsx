import { useState } from 'react'
import { api } from '../api.js'

const inAMonth = () => {
  const d = new Date(Date.now() + 30 * 864e5)
  d.setMinutes(0, 0, 0)
  return d.toISOString().slice(0, 16)
}

export default function AdminPanel({ adminKey, setAdminKey, onCreated, notify, setEventId, events }) {
  const [form, setForm] = useState({
    name: 'Coldplay Live', venue: 'DY Patil Stadium', startsAt: inAMonth(),
    section: 'A', rows: 5, seatsPerRow: 10, price: '2500.00',
  })
  const [busy, setBusy] = useState(false)
  const [manualId, setManualId] = useState('')

  const set = (k) => (e) => setForm({ ...form, [k]: e.target.value })

  const submit = async (e) => {
    e.preventDefault()
    setBusy(true)
    try {
      const { data } = await api.createEvent(adminKey, {
        ...form,
        rows: Number(form.rows),
        seatsPerRow: Number(form.seatsPerRow),
        price: Number(form.price),
        startsAt: new Date(form.startsAt).toISOString(),
      })
      notify('ok', `Event #${data.id} created with ${data.totalSeats} seats`)
      onCreated(data)
    } catch (err) {
      notify('err', `${err.status}: ${err.message}`)
    } finally {
      setBusy(false)
    }
  }

  const useExisting = () => {
    const id = Number(manualId)
    if (!id) return
    onCreated({ id, name: `Event ${id}`, totalSeats: '?' })
  }

  return (
    <div className="grid2">
      <form className="card" onSubmit={submit}>
        <h2>Create an event</h2>
        <p className="muted">POST /api/v1/admin/events — needs the X-Admin-Key header.</p>
        <div className="form">
          <label>Name<input value={form.name} onChange={set('name')} required maxLength={200} /></label>
          <label>Venue<input value={form.venue} onChange={set('venue')} required maxLength={200} /></label>
          <label>Starts at<input type="datetime-local" value={form.startsAt} onChange={set('startsAt')} required /></label>
          <label>Section<input value={form.section} onChange={set('section')} required maxLength={20} /></label>
          <label>Rows (1-26)<input type="number" min="1" max="26" value={form.rows} onChange={set('rows')} /></label>
          <label>Seats per row (1-100)<input type="number" min="1" max="100" value={form.seatsPerRow} onChange={set('seatsPerRow')} /></label>
          <label>Price (₹)<input type="number" min="0" step="0.01" value={form.price} onChange={set('price')} /></label>
          <label>Admin key<input value={adminKey} onChange={(e) => setAdminKey(e.target.value)} /></label>
        </div>
        <button className="primary" disabled={busy}>{busy ? 'Creating…' : 'Create event'}</button>
      </form>

      <div className="card">
        <h2>Open an existing event</h2>
        <p className="muted">The backend has no "list events" endpoint, so this app remembers the ones you create here. Type an id to open any other.</p>
        <div className="row">
          <input type="number" placeholder="event id" value={manualId} onChange={(e) => setManualId(e.target.value)} />
          <button onClick={useExisting}>Open</button>
        </div>
        <h3>Known events</h3>
        {events.length === 0 && <p className="muted">None yet.</p>}
        <ul className="list">
          {events.map((e) => (
            <li key={e.id}>
              <span>#{e.id} <b>{e.name}</b> <span className="muted">{e.venue}</span></span>
              <button onClick={() => setEventId(e.id)}>Select</button>
            </li>
          ))}
        </ul>
      </div>
    </div>
  )
}
