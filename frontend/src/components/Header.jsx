export default function Header({ userId, setUserId, events, eventId, setEventId }) {
  return (
    <header className="header">
      <div className="brand">
        <img src="/favicon.svg" alt="" width="30" height="30" />
        <div>
          <h1>SeatLock</h1>
          <span className="muted">ticket reservation engine · via api-gateway :8080</span>
        </div>
      </div>
      <div className="header-controls">
        <label>
          Event
          <select value={eventId ?? ''} onChange={(e) => setEventId(e.target.value ? Number(e.target.value) : null)}>
            <option value="">— choose —</option>
            {events.map((e) => (
              <option key={e.id} value={e.id}>#{e.id} {e.name}</option>
            ))}
          </select>
        </label>
        <label>
          Signed in as
          <input value={userId} maxLength={64} onChange={(e) => setUserId(e.target.value.trim())} />
        </label>
      </div>
    </header>
  )
}
