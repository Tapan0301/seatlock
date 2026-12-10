import { useCallback, useEffect, useState } from 'react'
import { load, save } from './storage.js'
import Header from './components/Header.jsx'
import AdminPanel from './components/AdminPanel.jsx'
import SeatMap from './components/SeatMap.jsx'
import MyBookings from './components/MyBookings.jsx'
import Notifications from './components/Notifications.jsx'
import RaceTest from './components/RaceTest.jsx'
import Toasts from './components/Toasts.jsx'

const TABS = [
  ['seats', 'Seat map'],
  ['bookings', 'My bookings'],
  ['notifications', 'Notifications'],
  ['race', 'Race test'],
  ['admin', 'Admin'],
]

export default function App() {
  const [userId, setUserId] = useState(() => load('seatlock.user', 'alice'))
  const [adminKey, setAdminKey] = useState(() => load('seatlock.adminKey', 'local-dev-admin-key'))
  const [events, setEvents] = useState(() => load('seatlock.events', []))
  const [eventId, setEventId] = useState(() => load('seatlock.eventId', null))
  const [bookings, setBookings] = useState(() => load('seatlock.bookings', {}))
  const [tab, setTab] = useState(eventId ? 'seats' : 'admin')
  const [toasts, setToasts] = useState([])

  useEffect(() => save('seatlock.user', userId), [userId])
  useEffect(() => save('seatlock.adminKey', adminKey), [adminKey])
  useEffect(() => save('seatlock.events', events), [events])
  useEffect(() => save('seatlock.eventId', eventId), [eventId])
  useEffect(() => save('seatlock.bookings', bookings), [bookings])

  const notify = useCallback((kind, text) => {
    const id = crypto.randomUUID()
    setToasts((t) => [...t, { id, kind, text }])
    setTimeout(() => setToasts((t) => t.filter((x) => x.id !== id)), 4500)
  }, [])

  const myBookings = bookings[userId] || []

  const rememberBooking = useCallback((b) => {
    setBookings((all) => {
      const list = all[userId] || []
      const rest = list.filter((x) => x.id !== b.id)
      return { ...all, [userId]: [b, ...rest] }
    })
  }, [userId])

  const addEvent = (e) => {
    setEvents((list) => [e, ...list.filter((x) => x.id !== e.id)])
    setEventId(e.id)
    setTab('seats')
  }

  return (
    <div className="app">
      <Header userId={userId} setUserId={setUserId} events={events} eventId={eventId} setEventId={setEventId} />
      <nav className="tabs">
        {TABS.map(([key, label]) => (
          <button key={key} className={tab === key ? 'tab active' : 'tab'} onClick={() => setTab(key)}>
            {label}
            {key === 'bookings' && myBookings.length > 0 && <span className="count">{myBookings.length}</span>}
          </button>
        ))}
      </nav>
      <main>
        {tab === 'seats' && (
          <SeatMap userId={userId} eventId={eventId} notify={notify} onHeld={(b) => { rememberBooking(b); setTab('bookings') }} />
        )}
        {tab === 'bookings' && (
          <MyBookings userId={userId} bookings={myBookings} remember={rememberBooking} notify={notify} />
        )}
        {tab === 'notifications' && <Notifications userId={userId} />}
        {tab === 'race' && <RaceTest eventId={eventId} notify={notify} />}
        {tab === 'admin' && (
          <AdminPanel adminKey={adminKey} setAdminKey={setAdminKey} onCreated={addEvent} notify={notify}
                      setEventId={setEventId} events={events} />
        )}
      </main>
      <Toasts toasts={toasts} />
    </div>
  )
}
