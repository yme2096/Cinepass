import { useEffect, useMemo, useState } from "react";
import api from "./api";
import "./AdminDashboard.css";

const emptyMovie = { title: "", description: "", language: "", duration: "", genre: "" };
const emptyShow = { movieId: "", screenId: "", showDate: "", startTime: "", price: "" };
const emptyTheatre = { name: "", city: "", address: "" };
const emptyScreen = { name: "", totalSeats: 30, theatreId: "" };

export default function AdminDashboard({ token, movies, onMoviesChanged, onBack }) {
  const [tab, setTab] = useState("overview");
  const [shows, setShows] = useState([]);
  const [theatres, setTheatres] = useState([]);
  const [screens, setScreens] = useState([]);
  const [bookings, setBookings] = useState([]);
  const [movieForm, setMovieForm] = useState(emptyMovie);
  const [showForm, setShowForm] = useState(emptyShow);
  const [theatreForm, setTheatreForm] = useState(emptyTheatre);
  const [screenForm, setScreenForm] = useState(emptyScreen);
  const [editingMovie, setEditingMovie] = useState(null);
  const [posterFile, setPosterFile] = useState(null);
  const [posterPreview, setPosterPreview] = useState("");
  const [editingShow, setEditingShow] = useState(null);
  const [editingTheatre, setEditingTheatre] = useState(null);
  const [editingScreen, setEditingScreen] = useState(null);
  const [message, setMessage] = useState("");
  const [busy, setBusy] = useState(false);

  const config = useMemo(() => ({ headers: { Authorization: `Bearer ${token}` } }), [token]);

  const loadAll = async () => {
    try {
      const [s, t, sc, b] = await Promise.all([
        api.get("/api/admin/shows", config),
        api.get("/api/admin/theatres", config),
        api.get("/api/admin/screens", config),
        api.get("/api/admin/bookings", config),
      ]);
      setShows(s.data || []);
      setTheatres(t.data || []);
      setScreens(sc.data || []);
      setBookings(b.data || []);
    } catch (error) {
      setMessage(error.response?.data?.detail || error.response?.data?.message || "Unable to load admin data. Check your ADMIN account and backend services.");
    }
  };

  useEffect(() => {
    Promise.all([
      api.get("/api/admin/shows", config),
      api.get("/api/admin/theatres", config),
      api.get("/api/admin/screens", config),
      api.get("/api/admin/bookings", config),
    ]).then(([s, t, sc, b]) => {
      setShows(s.data || []);
      setTheatres(t.data || []);
      setScreens(sc.data || []);
      setBookings(b.data || []);
    }).catch((error) => {
      setMessage(error.response?.data?.detail || error.response?.data?.message || "Unable to load admin data. Check your ADMIN account and backend services.");
    });
  }, [config]);

  const run = async (action, successText) => {
    setBusy(true);
    setMessage("");
    try {
      await action();
      setMessage(successText);
      await loadAll();
      await onMoviesChanged();
    } catch (error) {
      setMessage(error.response?.data?.detail || error.response?.data?.message || error.response?.data || "Operation failed. Check the form and try again.");
    } finally {
      setBusy(false);
    }
  };

  const saveMovie = (e) => {
    e.preventDefault();
    const payload = { ...movieForm, duration: movieForm.duration === "" ? null : Number(movieForm.duration) };
    const action = () => {
      if (!posterFile) {
        return editingMovie
          ? api.put(`/api/movies/${editingMovie}`, payload, config)
          : api.post("/api/movies", payload, config);
      }
      const data = new FormData();
      Object.entries(payload).forEach(([key, value]) => {
        if (value !== null && value !== undefined) data.append(key, String(value));
      });
      data.append("poster", posterFile);
      return editingMovie
        ? api.put(`/api/movies/${editingMovie}`, data, config)
        : api.post("/api/movies", data, config);
    };
    run(action, editingMovie ? "Movie updated." : "Movie added.");
    setMovieForm(emptyMovie);
    setEditingMovie(null);
    setPosterFile(null);
    setPosterPreview("");
  };

  const saveShow = (e) => {
    e.preventDefault();
    const payload = { ...showForm, movieId: Number(showForm.movieId), screenId: Number(showForm.screenId), price: Number(showForm.price) };
    run(() => editingShow
      ? api.put(`/api/admin/shows/${editingShow}`, payload, config)
      : api.post("/api/admin/shows", payload, config), editingShow ? "Show updated." : "Show added and seats generated.");
    setShowForm(emptyShow); setEditingShow(null);
  };

  const saveTheatre = (e) => {
    e.preventDefault();
    run(() => editingTheatre
      ? api.put(`/api/admin/theatres/${editingTheatre}`, theatreForm, config)
      : api.post("/api/admin/theatres", theatreForm, config), editingTheatre ? "Theatre updated." : "Theatre added.");
    setTheatreForm(emptyTheatre); setEditingTheatre(null);
  };

  const saveScreen = (e) => {
    e.preventDefault();
    const payload = { ...screenForm, totalSeats: Number(screenForm.totalSeats), theatreId: Number(screenForm.theatreId) };
    run(() => editingScreen
      ? api.put(`/api/admin/screens/${editingScreen}`, payload, config)
      : api.post("/api/admin/screens", payload, config), editingScreen ? "Screen updated." : "Screen added.");
    setScreenForm(emptyScreen); setEditingScreen(null);
  };

  const remove = (label, action) => {
    if (!window.confirm(`Are you sure you want to delete this ${label}?`)) return;
    run(action, `${label[0].toUpperCase()}${label.slice(1)} deleted.`);
  };

  const startEditMovie = (movie) => {
    setMovieForm({ title: movie.title || "", description: movie.description || "", language: movie.language || "", duration: movie.duration || "", genre: movie.genre || "" });
    setPosterFile(null);
    setPosterPreview(movie.posterUrl ? `${api.defaults.baseURL}${movie.posterUrl}` : "");
    setEditingMovie(movie.id);
    setTab("movies");
  };
  const startEditShow = (show) => {
    setShowForm({ movieId: String(show.movieId), screenId: String(show.screen?.id || ""), showDate: show.showDate, startTime: show.startTime, price: String(show.price) });
    setEditingShow(show.id); setTab("shows");
  };

  const nav = [
    ["overview", "Overview"], ["movies", "Movies"], ["shows", "Shows"],
    ["theatres", "Theatres"], ["screens", "Screens"], ["bookings", "Bookings"],
  ];

  return (
    <main className="admin-shell">
      <aside className="admin-sidebar">
        <div className="admin-brand">🎬 CinePass <small>ADMIN CONSOLE</small></div>
        <div className="admin-nav">
          {nav.map(([key, label]) => <button key={key} className={tab === key ? "active" : ""} onClick={() => setTab(key)}>{label}</button>)}
        </div>
        <button className="admin-back" onClick={onBack}>← Back to customer site</button>
      </aside>

      <section className="admin-main">
        <header className="admin-topbar">
          <div><span className="admin-eyebrow">MANAGEMENT</span><h1>{nav.find(([key]) => key === tab)?.[1]}</h1></div>
          <button className="admin-refresh" onClick={loadAll}>↻ Refresh data</button>
        </header>

        {message && <div className="admin-message">{typeof message === "string" ? message : "Request failed. Please check the entered details."}</div>}

        {tab === "overview" && <div className="admin-stats">
          {[["Movies", movies.length], ["Scheduled shows", shows.length], ["Theatres", theatres.length], ["Bookings", bookings.length]].map(([label, value]) =>
            <article className="admin-stat" key={label}><span>{label}</span><strong>{value}</strong></article>)}
          <article className="admin-panel admin-wide"><h2>Quick actions</h2><p>Manage the catalogue and create show schedules. Each new show automatically receives available seats based on its screen capacity.</p>
            <div className="admin-actions"><button onClick={() => setTab("movies")}>Manage movies</button><button onClick={() => setTab("shows")}>Schedule a show</button><button onClick={() => setTab("theatres")}>Manage theatres</button></div>
          </article>
        </div>}

        {tab === "movies" && <div className="admin-columns">
          <form className="admin-panel admin-form" onSubmit={saveMovie}>
            <h2>{editingMovie ? "Edit movie" : "Add movie"}</h2>
            <label>Movie title<input required value={movieForm.title} onChange={e => setMovieForm({ ...movieForm, title: e.target.value })} /></label>
            <label>Description<textarea value={movieForm.description} onChange={e => setMovieForm({ ...movieForm, description: e.target.value })} /></label>
            <div className="admin-form-row"><label>Language<input value={movieForm.language} onChange={e => setMovieForm({ ...movieForm, language: e.target.value })} /></label><label>Genre<input value={movieForm.genre} onChange={e => setMovieForm({ ...movieForm, genre: e.target.value })} /></label></div>
            <label>Duration (minutes)<input type="number" min="1" value={movieForm.duration} onChange={e => setMovieForm({ ...movieForm, duration: e.target.value })} /></label>
            <label>Movie poster (JPG, PNG, WEBP · max 5 MB)
              <input type="file" accept=".jpg,.jpeg,.png,.webp,image/jpeg,image/png,image/webp" onChange={e => {
                const file = e.target.files?.[0];
                if (!file) return;
                if (!["image/jpeg", "image/png", "image/webp"].includes(file.type)) { setMessage("Choose a JPG, PNG, or WEBP image."); e.target.value = ""; return; }
                if (file.size > 5 * 1024 * 1024) { setMessage("Poster must be 5 MB or smaller."); e.target.value = ""; return; }
                setPosterFile(file);
                setPosterPreview(URL.createObjectURL(file));
                setMessage("");
              }} />
            </label>
            {posterPreview && <div className="admin-poster-preview"><img src={posterPreview} alt="Movie poster preview" /><button type="button" className="light" onClick={() => { setPosterFile(null); setPosterPreview(editingMovie ? (movies.find(m => m.id === editingMovie)?.posterUrl ? `${api.defaults.baseURL}${movies.find(m => m.id === editingMovie).posterUrl}` : "") : ""); }}>Clear selection</button></div>}
            <div className="admin-actions"><button disabled={busy} type="submit">{editingMovie ? "Save changes" : "Add movie"}</button>{editingMovie && <button type="button" className="light" onClick={() => { setEditingMovie(null); setMovieForm(emptyMovie); setPosterFile(null); setPosterPreview(""); }}>Cancel</button>}</div>
          </form>
          <div className="admin-panel"><h2>Movie catalogue <span>{movies.length}</span></h2><div className="admin-table-wrap"><table><thead><tr><th>Movie</th><th>Language</th><th>Actions</th></tr></thead><tbody>{movies.map(m => <tr key={m.id}><td><b>{m.title}</b><small>{m.genre} · {m.duration} min</small></td><td>{m.language}</td><td className="admin-row-actions"><button onClick={() => startEditMovie(m)}>Edit</button><button className="danger" onClick={() => remove("movie", () => api.delete(`/api/movies/${m.id}`, config))}>Delete</button></td></tr>)}</tbody></table></div></div>
        </div>}

        {tab === "shows" && <div className="admin-columns">
          <form className="admin-panel admin-form" onSubmit={saveShow}>
            <h2>{editingShow ? "Edit show" : "Schedule a show"}</h2>
            <label>Movie<select required value={showForm.movieId} onChange={e => setShowForm({ ...showForm, movieId: e.target.value })}><option value="">Select movie</option>{movies.map(m => <option key={m.id} value={m.id}>{m.title}</option>)}</select></label>
            <label>Theatre screen<select required value={showForm.screenId} onChange={e => setShowForm({ ...showForm, screenId: e.target.value })}><option value="">Select screen</option>{screens.map(s => <option key={s.id} value={s.id}>{s.theatre?.name} · {s.name} ({s.totalSeats} seats)</option>)}</select></label>
            <div className="admin-form-row"><label>Date<input type="date" required value={showForm.showDate} onChange={e => setShowForm({ ...showForm, showDate: e.target.value })} /></label><label>Start time<input type="time" required value={showForm.startTime} onChange={e => setShowForm({ ...showForm, startTime: e.target.value })} /></label></div>
            <label>Ticket price (₹)<input type="number" min="1" step="0.01" required value={showForm.price} onChange={e => setShowForm({ ...showForm, price: e.target.value })} /></label>
            <p className="admin-hint">New show seats are generated automatically using the selected screen's capacity.</p>
            <div className="admin-actions"><button disabled={busy || !screens.length} type="submit">{editingShow ? "Save changes" : "Create show"}</button>{editingShow && <button type="button" className="light" onClick={() => { setEditingShow(null); setShowForm(emptyShow); }}>Cancel</button>}</div>
          </form>
          <div className="admin-panel"><h2>Scheduled shows <span>{shows.length}</span></h2><div className="admin-table-wrap"><table><thead><tr><th>Movie / Date</th><th>Theatre / Time</th><th>Price</th><th>Actions</th></tr></thead><tbody>{shows.map(s => <tr key={s.id}><td><b>{movies.find(m => m.id === s.movieId)?.title || `Movie #${s.movieId}`}</b><small>{s.showDate}</small></td><td>{s.screen?.theatre?.name}<small>{s.screen?.name} · {s.startTime}</small></td><td>₹{s.price}</td><td className="admin-row-actions"><button onClick={() => startEditShow(s)}>Edit</button><button className="danger" onClick={() => remove("show", () => api.delete(`/api/admin/shows/${s.id}`, config))}>Delete</button></td></tr>)}</tbody></table></div></div>
        </div>}

        {tab === "theatres" && <div className="admin-columns">
          <form className="admin-panel admin-form" onSubmit={saveTheatre}><h2>{editingTheatre ? "Edit theatre" : "Add theatre"}</h2>
            <label>Theatre name<input required value={theatreForm.name} onChange={e => setTheatreForm({ ...theatreForm, name: e.target.value })} /></label>
            <label>City<input value={theatreForm.city} onChange={e => setTheatreForm({ ...theatreForm, city: e.target.value })} /></label>
            <label>Address<input value={theatreForm.address} onChange={e => setTheatreForm({ ...theatreForm, address: e.target.value })} /></label>
            <div className="admin-actions"><button type="submit" disabled={busy}>{editingTheatre ? "Save changes" : "Add theatre"}</button>{editingTheatre && <button type="button" className="light" onClick={() => { setEditingTheatre(null); setTheatreForm(emptyTheatre); }}>Cancel</button>}</div>
          </form>
          <div className="admin-panel"><h2>Theatres <span>{theatres.length}</span></h2>{theatres.map(t => <div className="admin-list-item" key={t.id}><div><b>{t.name}</b><small>{t.city} · {t.address}</small></div><div className="admin-row-actions"><button onClick={() => { setEditingTheatre(t.id); setTheatreForm({ name: t.name, city: t.city || "", address: t.address || "" }); }}>Edit</button><button className="danger" onClick={() => remove("theatre", () => api.delete(`/api/admin/theatres/${t.id}`, config))}>Delete</button></div></div>)}</div>
        </div>}

        {tab === "screens" && <div className="admin-columns">
          <form className="admin-panel admin-form" onSubmit={saveScreen}><h2>{editingScreen ? "Edit screen" : "Add screen"}</h2>
            <label>Screen name<input required value={screenForm.name} onChange={e => setScreenForm({ ...screenForm, name: e.target.value })} /></label>
            <label>Theatre<select required value={screenForm.theatreId} onChange={e => setScreenForm({ ...screenForm, theatreId: e.target.value })}><option value="">Select theatre</option>{theatres.map(t => <option key={t.id} value={t.id}>{t.name}</option>)}</select></label>
            <label>Total seats<input type="number" min="1" required value={screenForm.totalSeats} onChange={e => setScreenForm({ ...screenForm, totalSeats: e.target.value })} /></label>
            <div className="admin-actions"><button type="submit" disabled={busy || !theatres.length}>{editingScreen ? "Save changes" : "Add screen"}</button>{editingScreen && <button type="button" className="light" onClick={() => { setEditingScreen(null); setScreenForm(emptyScreen); }}>Cancel</button>}</div>
          </form>
          <div className="admin-panel"><h2>Screens <span>{screens.length}</span></h2>{screens.map(s => <div className="admin-list-item" key={s.id}><div><b>{s.name}</b><small>{s.theatre?.name} · {s.totalSeats} seats</small></div><div className="admin-row-actions"><button onClick={() => { setEditingScreen(s.id); setScreenForm({ name: s.name, totalSeats: s.totalSeats, theatreId: String(s.theatre?.id || "") }); }}>Edit</button><button className="danger" onClick={() => remove("screen", () => api.delete(`/api/admin/screens/${s.id}`, config))}>Delete</button></div></div>)}</div>
        </div>}

        {tab === "bookings" && <div className="admin-panel"><h2>All customer bookings <span>{bookings.length}</span></h2><div className="admin-table-wrap"><table><thead><tr><th>Booking</th><th>User</th><th>Show</th><th>Seats</th><th>Amount</th><th>Status</th></tr></thead><tbody>{bookings.map(b => <tr key={b.id}><td>#{b.id}</td><td>{b.userId}</td><td>#{b.showId}</td><td>{b.seatNumbers}</td><td>₹{b.totalAmount}</td><td><span className="admin-status">{b.status}</span></td></tr>)}</tbody></table></div></div>}
      </section>
    </main>
  );
}
