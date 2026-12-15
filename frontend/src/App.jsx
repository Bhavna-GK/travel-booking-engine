import { useEffect, useRef, useState } from 'react'
import { api } from './api.js'

const inr = new Intl.NumberFormat('en-IN', { style: 'currency', currency: 'INR', maximumFractionDigits: 0 })
const time = (iso) => new Date(iso).toLocaleTimeString('en-IN', { hour: '2-digit', minute: '2-digit' })
const day = (iso) => new Date(iso).toLocaleDateString('en-IN', { weekday: 'short', day: 'numeric', month: 'short' })
const duration = (a, b) => {
  const mins = Math.round((new Date(b) - new Date(a)) / 60000)
  return `${Math.floor(mins / 60)}h ${mins % 60}m`
}
const tomorrow = () => {
  const d = new Date()
  d.setDate(d.getDate() + 1)
  return d.toISOString().slice(0, 10)
}

export default function App() {
  const [airports, setAirports] = useState([])
  const [query, setQuery] = useState({ from: 'BLR', to: 'DEL', date: tomorrow() })
  const [flights, setFlights] = useState(null)
  const [flight, setFlight] = useState(null)
  const [booking, setBooking] = useState(null)
  const [loading, setLoading] = useState(false)
  const [error, setError] = useState('')

  useEffect(() => {
    api.airports().then(setAirports).catch((e) => setError(e.message))
  }, [])

  async function search(e) {
    e.preventDefault()
    setError('')
    setLoading(true)
    setFlight(null)
    setBooking(null)
    try {
      setFlights(await api.search(query.from, query.to, query.date))
    } catch (err) {
      setError(err.message)
      setFlights(null)
    } finally {
      setLoading(false)
    }
  }

  function startOver() {
    setFlight(null)
    setBooking(null)
    setFlights(null)
  }

  return (
    <div className="min-h-screen">
      <header className="bg-gradient-to-r from-indigo-700 to-sky-600 text-white">
        <div className="mx-auto max-w-5xl px-6 py-8">
          <h1 className="text-3xl font-bold">✈️ SkyHop</h1>
          <p className="mt-1 text-indigo-100">Search flights and book a seat — safely, exactly once.</p>

          {!booking && (
            <form onSubmit={search} className="mt-6 grid gap-3 rounded-2xl bg-white p-4 text-slate-800 shadow-lg sm:grid-cols-4">
              <AirportSelect label="From" value={query.from} airports={airports}
                onChange={(from) => setQuery({ ...query, from })} />
              <AirportSelect label="To" value={query.to} airports={airports}
                onChange={(to) => setQuery({ ...query, to })} />
              <label className="text-sm font-medium">
                Date
                <input type="date" value={query.date} min={new Date().toISOString().slice(0, 10)}
                  onChange={(e) => setQuery({ ...query, date: e.target.value })}
                  className="mt-1 w-full rounded-lg border border-slate-300 px-3 py-2" />
              </label>
              <button disabled={loading}
                className="self-end rounded-lg bg-indigo-600 px-4 py-2.5 font-semibold text-white hover:bg-indigo-700 disabled:opacity-60">
                {loading ? 'Searching…' : 'Search flights'}
              </button>
            </form>
          )}
        </div>
      </header>

      <main className="mx-auto max-w-5xl px-6 py-8">
        {error && <div className="mb-6 rounded-lg bg-red-50 p-4 text-red-700">{error}</div>}

        {booking ? (
          <Confirmation booking={booking} onDone={startOver} />
        ) : flight ? (
          <SeatSelection flight={flight} onBack={() => setFlight(null)} onBooked={setBooking} />
        ) : (
          flights && <Results flights={flights} onSelect={setFlight} />
        )}
      </main>

      <footer className="py-8 text-center text-sm text-slate-400">
        Demo project by <a className="underline" href="https://bhavanagk.dev">Bhavana GK</a> · Spring Boot · PostgreSQL · Redis · React
      </footer>
    </div>
  )
}

function AirportSelect({ label, value, airports, onChange }) {
  return (
    <label className="text-sm font-medium">
      {label}
      <select value={value} onChange={(e) => onChange(e.target.value)}
        className="mt-1 w-full rounded-lg border border-slate-300 px-3 py-2">
        {airports.map((a) => (
          <option key={a.code} value={a.code}>{a.city} ({a.code})</option>
        ))}
      </select>
    </label>
  )
}

function Results({ flights, onSelect }) {
  if (flights.length === 0) {
    return <p className="text-slate-500">No flights found for this route and date.</p>
  }
  return (
    <div className="space-y-3">
      <h2 className="text-lg font-semibold">{flights.length} flights · {day(flights[0].departureTime)}</h2>
      {flights.map((f) => (
        <div key={f.id} className="flex flex-wrap items-center justify-between gap-4 rounded-2xl bg-white p-5 shadow-sm ring-1 ring-slate-200">
          <div>
            <div className="text-sm text-slate-500">{f.airline} · {f.flightNumber}</div>
            <div className="mt-1 text-xl font-semibold">
              {time(f.departureTime)} {f.origin} <span className="text-slate-400">→</span> {time(f.arrivalTime)} {f.destination}
            </div>
            <div className="text-sm text-slate-500">{duration(f.departureTime, f.arrivalTime)} · non-stop</div>
          </div>
          <div className="text-right">
            <div className="text-2xl font-bold">{inr.format(f.price)}</div>
            <div className={`text-sm ${f.seatsAvailable < 5 ? 'text-amber-600' : 'text-slate-500'}`}>
              {f.seatsAvailable} seats left
            </div>
            <button onClick={() => onSelect(f)} disabled={f.seatsAvailable === 0}
              className="mt-2 rounded-lg bg-indigo-600 px-4 py-2 font-semibold text-white hover:bg-indigo-700 disabled:opacity-50">
              Select
            </button>
          </div>
        </div>
      ))}
    </div>
  )
}

function SeatSelection({ flight, onBack, onBooked }) {
  const [seats, setSeats] = useState([])
  const [selected, setSelected] = useState(null)
  const [passenger, setPassenger] = useState({ passengerName: '', email: '' })
  const [submitting, setSubmitting] = useState(false)
  const [error, setError] = useState('')
  // One idempotency key per booking attempt. Retries (double clicks, network errors) reuse it.
  const idempotencyKey = useRef(null)

  const loadSeats = () => api.seats(flight.id).then(setSeats).catch((e) => setError(e.message))
  useEffect(() => { loadSeats() }, [flight.id])

  function pickSeat(seatNumber) {
    setSelected(seatNumber)
    setError('')
    idempotencyKey.current = crypto.randomUUID()
  }

  async function book(e) {
    e.preventDefault()
    setSubmitting(true)
    setError('')
    try {
      const { booking, replayed } = await api.book(idempotencyKey.current, {
        flightId: flight.id,
        seatNumber: selected,
        ...passenger,
      })
      onBooked({ ...booking, replayed })
    } catch (err) {
      setError(err.message)
      if (err.status === 409) {
        setSelected(null)
        loadSeats()
      }
    } finally {
      setSubmitting(false)
    }
  }

  const rows = [...new Set(seats.map((s) => parseInt(s.seatNumber)))]

  return (
    <div>
      <button onClick={onBack} className="mb-4 text-sm text-indigo-600 hover:underline">← Back to results</button>
      <div className="grid gap-6 md:grid-cols-2">
        <div className="rounded-2xl bg-white p-6 shadow-sm ring-1 ring-slate-200">
          <h2 className="font-semibold">{flight.flightNumber} · {flight.origin} → {flight.destination}</h2>
          <p className="text-sm text-slate-500">{day(flight.departureTime)}, {time(flight.departureTime)}</p>
          <div className="mt-6 space-y-2">
            {rows.map((row) => (
              <div key={row} className="flex items-center justify-center gap-2">
                <span className="w-5 text-right text-xs text-slate-400">{row}</span>
                {seats.filter((s) => parseInt(s.seatNumber) === row).map((s, i) => {
                  const taken = s.status !== 'AVAILABLE'
                  const isSelected = selected === s.seatNumber
                  return (
                    <button key={s.seatNumber} type="button" disabled={taken}
                      onClick={() => pickSeat(s.seatNumber)}
                      className={`h-10 w-10 rounded-lg text-xs font-semibold ${i === 3 ? 'ml-6' : ''} ${
                        taken ? 'cursor-not-allowed bg-slate-200 text-slate-400'
                          : isSelected ? 'bg-indigo-600 text-white'
                          : 'bg-emerald-50 text-emerald-700 ring-1 ring-emerald-300 hover:bg-emerald-100'
                      }`}>
                      {s.seatNumber.replace(/\d+/, '')}
                    </button>
                  )
                })}
              </div>
            ))}
          </div>
          <p className="mt-4 text-center text-xs text-slate-400">Grey = taken · Green = available</p>
        </div>

        <form onSubmit={book} className="rounded-2xl bg-white p-6 shadow-sm ring-1 ring-slate-200">
          <h2 className="font-semibold">Passenger details</h2>
          <p className="text-sm text-slate-500">
            {selected ? `Seat ${selected} · ${inr.format(flight.price)}` : 'Pick a seat to continue'}
          </p>
          <label className="mt-4 block text-sm font-medium">
            Full name
            <input required value={passenger.passengerName}
              onChange={(e) => setPassenger({ ...passenger, passengerName: e.target.value })}
              className="mt-1 w-full rounded-lg border border-slate-300 px-3 py-2" />
          </label>
          <label className="mt-3 block text-sm font-medium">
            Email
            <input required type="email" value={passenger.email}
              onChange={(e) => setPassenger({ ...passenger, email: e.target.value })}
              className="mt-1 w-full rounded-lg border border-slate-300 px-3 py-2" />
          </label>
          {error && <div className="mt-4 rounded-lg bg-red-50 p-3 text-sm text-red-700">{error}</div>}
          <button disabled={!selected || submitting}
            className="mt-6 w-full rounded-lg bg-indigo-600 px-4 py-3 font-semibold text-white hover:bg-indigo-700 disabled:opacity-50">
            {submitting ? 'Booking…' : 'Confirm booking'}
          </button>
        </form>
      </div>
    </div>
  )
}

function Confirmation({ booking, onDone }) {
  return (
    <div className="mx-auto max-w-lg rounded-2xl bg-white p-8 text-center shadow-sm ring-1 ring-slate-200">
      <div className="text-5xl">🎉</div>
      <h2 className="mt-4 text-2xl font-bold">Booking confirmed</h2>
      <p className="mt-1 text-slate-500">Reference</p>
      <p className="font-mono text-3xl font-bold tracking-widest text-indigo-600">{booking.bookingRef}</p>
      <div className="mt-6 space-y-1 text-left text-sm">
        <Row k="Passenger" v={booking.passengerName} />
        <Row k="Flight" v={`${booking.airline} ${booking.flightNumber}`} />
        <Row k="Route" v={`${booking.origin} → ${booking.destination}`} />
        <Row k="Departure" v={`${day(booking.departureTime)}, ${time(booking.departureTime)}`} />
        <Row k="Seat" v={booking.seatNumber} />
        <Row k="Paid" v={inr.format(booking.amount)} />
      </div>
      {booking.replayed && (
        <p className="mt-4 rounded-lg bg-amber-50 p-3 text-sm text-amber-700">
          This request was retried — the original booking was returned and you were not charged twice.
        </p>
      )}
      <button onClick={onDone} className="mt-6 rounded-lg bg-indigo-600 px-5 py-2.5 font-semibold text-white hover:bg-indigo-700">
        Search again
      </button>
    </div>
  )
}

function Row({ k, v }) {
  return (
    <div className="flex justify-between border-b border-slate-100 py-1.5">
      <span className="text-slate-500">{k}</span>
      <span className="font-medium">{v}</span>
    </div>
  )
}
