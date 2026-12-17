(() => {
  'use strict';

  const TMDB_KEY = 'fdd170c9d7c8db200710d267d83d1100';
  const TMDB_BASE = 'https://api.themoviedb.org/3';
  const TMDB_IMG = 'https://image.tmdb.org/t/p';
  const FALLBACK = "data:image/svg+xml,%3Csvg xmlns='http://www.w3.org/2000/svg' viewBox='0 0 200 300'%3E%3Crect width='200' height='300' fill='%2311141b'/%3E%3C/svg%3E";

  const cache = new Map();
  let storeCache = null;
  let heroItems = [];
  let heroIdx = 0;
  let currentView = 'home';
  let playerState = { type: 'movie', id: null, season: 1, episode: 1, serverId: 'vidlink' };

  function toast(msg) {
    const el = document.getElementById('pc-toasts');
    if (!el) return;
    const t = document.createElement('div');
    t.className = 'toast';
    t.textContent = msg;
    el.appendChild(t);
    setTimeout(() => t.remove(), 2400);
  }

  function tmdb(path, params = {}) {
    const qs = new URLSearchParams({ api_key: TMDB_KEY, language: 'en-US', ...params });
    const url = `${TMDB_BASE}${path}?${qs.toString()}`;
    if (cache.has(url)) return cache.get(url);
    const p = fetch(url).then(r => { if (!r.ok) throw new Error(r.status); return r.json(); });
    cache.set(url, p);
    return p;
  }

  async function loadStore() {
    if (storeCache) return storeCache;
    try {
      const r = await fetch('/api/store');
      storeCache = await r.json();
    } catch {
      storeCache = {};
    }
    return storeCache;
  }

  async function getList(key) {
    const s = await loadStore();
    return Array.isArray(s[key]) ? s[key] : [];
  }

  async function setList(key, val) {
    const s = await loadStore();
    s[key] = val;
    try {
      await fetch('/api/store', {
        method: 'POST',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify(s)
      });
    } catch {}
  }

  function createCard(item, forcedType) {
    const type = item.media_type || forcedType || (item.first_air_date ? 'tv' : 'movie');
    const title = item.title || item.name || 'Untitled';
    const year = (item.release_date || item.first_air_date || '').slice(0, 4);
    const score = item.vote_average ? Number(item.vote_average).toFixed(1) : '';
    const poster = item.poster_path ? `${TMDB_IMG}/w342${item.poster_path}` : FALLBACK;

    const btn = document.createElement('button');
    btn.type = 'button';
    btn.className = 'pc-card';
    btn.innerHTML = `
      <div class="pc-card__poster">
        <img src="${poster}" alt="${title}" loading="lazy" />
        ${score ? `<span class="pc-card__badge">${score}</span>` : ''}
      </div>
      <span class="pc-card__title">${title}</span>
      <span class="pc-card__meta">${[year, type === 'tv' ? 'Series' : 'Film'].filter(Boolean).join(' · ')}</span>`;
    btn.addEventListener('click', () => openPlayer({ type, id: Number(item.id) }));
    return btn;
  }

  async function saveContinue(item) {
    const list = (await getList('continueWatching')).filter(x => !(x.type === item.type && Number(x.id) === Number(item.id)));
    list.unshift({ ...item, updatedAt: Date.now() });
    await setList('continueWatching', list.slice(0, 16));
  }

  async function toggleWatchlist(item) {
    const list = await getList('watchlist');
    const idx = list.findIndex(x => x.type === item.type && Number(x.id) === Number(item.id));
    if (idx >= 0) {
      list.splice(idx, 1);
      toast('Removed from Watchlist');
    } else {
      list.unshift(item);
      toast(`Saved “${item.title}”`);
    }
    await setList('watchlist', list.slice(0, 40));
  }

  function renderServers() {
    const wrap = document.getElementById('pc-servers');
    if (!wrap || !window.MovieboxServers) return;
    wrap.innerHTML = window.MovieboxServers.ALL.map(srv => `
      <button type="button" class="pc-srv-btn ${srv.id === playerState.serverId ? 'is-active' : ''}" data-srv="${srv.id}">
        ${srv.name}
      </button>`).join('');
    wrap.querySelectorAll('[data-srv]').forEach(btn => {
      btn.addEventListener('click', () => {
        playerState.serverId = btn.dataset.srv;
        renderServers();
        loadPlayerStream();
        toast(`Switched to ${window.MovieboxServers.byId(playerState.serverId).name}`);
      });
    });
  }

  function loadPlayerStream() {
    const iframe = document.getElementById('pc-iframe');
    if (!iframe || !window.MovieboxServers) return;
    iframe.src = window.MovieboxServers.buildUrl(
      playerState.serverId,
      playerState.type,
      playerState.id,
      playerState.season,
      playerState.episode
    );
  }

  async function loadSeason(seasonNum) {
    const listEl = document.getElementById('pc-episode-list');
    if (!listEl) return;
    listEl.innerHTML = '<span style="color:var(--dim);padding:8px">Loading…</span>';
    try {
      const data = await tmdb(`/tv/${playerState.id}/season/${seasonNum}`);
      const eps = data.episodes || [];
      listEl.innerHTML = eps.map(ep => `
        <button type="button" class="pc-ep-btn ${Number(ep.episode_number) === playerState.episode && Number(seasonNum) === playerState.season ? 'is-active' : ''}" data-ep="${ep.episode_number}">
          <strong>E${ep.episode_number} · ${ep.name || 'Episode ' + ep.episode_number}</strong>
          <span>${ep.runtime ? ep.runtime + ' min' : ''}</span>
        </button>`).join('');
      listEl.querySelectorAll('[data-ep]').forEach(btn => {
        btn.addEventListener('click', () => {
          playerState.season = Number(seasonNum);
          playerState.episode = Number(btn.dataset.ep);
          updateEpUi();
          loadSeason(playerState.season);
          loadPlayerStream();
        });
      });
    } catch {
      listEl.innerHTML = '<span style="color:var(--dim);padding:8px">Failed to load episodes.</span>';
    }
  }

  function updateEpUi() {
    const isTv = playerState.type === 'tv';
    const badge = document.getElementById('pc-ep-badge');
    document.getElementById('pc-prev-ep').hidden = !isTv;
    document.getElementById('pc-next-ep').hidden = !isTv;
    document.getElementById('pc-ep-toggle').hidden = !isTv;
    if (badge) {
      badge.hidden = !isTv;
      if (isTv) badge.textContent = `S${playerState.season} · E${playerState.episode}`;
    }
  }

  async function openPlayer({ type = 'movie', id, season = 1, episode = 1 }) {
    playerState = { ...playerState, type, id: Number(id), season, episode };
    document.getElementById('pc-browse').hidden = true;
    document.getElementById('pc-subview').hidden = true;
    document.getElementById('pc-player').hidden = false;
    document.getElementById('pc-episodes').hidden = type !== 'tv';

    renderServers();
    updateEpUi();
    loadPlayerStream();

    try {
      const d = await tmdb(`/${type}/${id}`);
      const title = d.title || d.name || 'Untitled';
      const year = (d.release_date || d.first_air_date || '').slice(0, 4);
      const score = d.vote_average ? `TMDB ${Number(d.vote_average).toFixed(1)}` : '';
      document.getElementById('pc-player-title').textContent = title;
      document.getElementById('pc-player-meta').textContent = [year, score, type.toUpperCase()].filter(Boolean).join(' · ');
      document.getElementById('pc-player-overview').textContent = d.overview || '';

      if (type === 'tv') {
        const seasons = (d.seasons || []).filter(s => s.season_number > 0);
        const sel = document.getElementById('pc-season-select');
        sel.innerHTML = seasons.map(s => `<option value="${s.season_number}" ${s.season_number === season ? 'selected' : ''}>Season ${s.season_number}</option>`).join('');
        loadSeason(season);
      }

      saveContinue({ id: Number(id), type, title, year, poster_path: d.poster_path, season, episode });
    } catch {}
  }

  function closePlayer() {
    document.getElementById('pc-iframe').src = 'about:blank';
    document.getElementById('pc-player').hidden = true;
    switchView(currentView);
  }

  async function renderHome() {
    const railsEl = document.getElementById('pc-rails');
    railsEl.innerHTML = '';

    const cw = await getList('continueWatching');
    const [trending, movies, tv, top] = await Promise.all([
      tmdb('/trending/all/day'),
      tmdb('/movie/popular'),
      tmdb('/tv/popular'),
      tmdb('/movie/top_rated')
    ]);

    heroItems = (trending.results || []).filter(x => x.backdrop_path).slice(0, 5);
    const slidesEl = document.getElementById('pc-hero-slides');
    slidesEl.innerHTML = heroItems.map((x, i) => `<img src="${TMDB_IMG}/w1280${x.backdrop_path}" alt="" class="${i === 0 ? 'is-active' : ''}" />`).join('');
    updateHero(0);

    const sections = [
      ...(cw.length ? [{ title: 'Continue <em>Watching</em>', items: cw }] : []),
      { title: 'Trending <em>Now</em>', items: trending.results || [] },
      { title: 'Popular <em>Movies</em>', items: movies.results || [], type: 'movie' },
      { title: 'Popular <em>Series</em>', items: tv.results || [], type: 'tv' },
      { title: 'Top <em>Rated</em>', items: top.results || [], type: 'movie' }
    ];

    sections.forEach(sec => {
      const wrap = document.createElement('section');
      wrap.className = 'pc-rail-sec';
      wrap.innerHTML = `<h2 class="pc-rail-sec__title serif">${sec.title}</h2><div class="pc-rail"></div>`;
      const rail = wrap.querySelector('.pc-rail');
      sec.items.slice(0, 16).forEach(item => rail.appendChild(createCard(item, sec.type)));
      railsEl.appendChild(wrap);
    });
  }

  function updateHero(idx) {
    if (!heroItems.length) return;
    heroIdx = idx % heroItems.length;
    const item = heroItems[heroIdx];
    const type = item.media_type || (item.first_air_date ? 'tv' : 'movie');
    document.querySelectorAll('#pc-hero-slides img').forEach((img, i) => img.classList.toggle('is-active', i === heroIdx));
    document.getElementById('pc-hero-meta').textContent = `${type === 'tv' ? 'SERIES' : 'FILM'} · TMDB ${Number(item.vote_average || 0).toFixed(1)}`;
    document.getElementById('pc-hero-title').textContent = item.title || item.name || '';
    document.getElementById('pc-hero-overview').textContent = item.overview || '';
  }

  async function switchView(view) {
    currentView = view;
    document.querySelectorAll('.nav-item').forEach(b => b.classList.toggle('is-active', b.dataset.view === view));
    document.getElementById('pc-player').hidden = true;
    const browse = document.getElementById('pc-browse');
    const sub = document.getElementById('pc-subview');

    if (view === 'home') {
      browse.hidden = false;
      sub.hidden = true;
      return;
    }

    browse.hidden = true;
    sub.hidden = false;

    if (view === 'movies' || view === 'tv') {
      sub.innerHTML = `<h2 class="pc-rail-sec__title serif">${view === 'movies' ? 'All <em>Movies</em>' : 'All <em>Series</em>'}</h2><div class="pc-grid" id="sub-grid"></div>`;
      const data = await tmdb(view === 'movies' ? '/movie/popular' : '/tv/popular');
      const grid = document.getElementById('sub-grid');
      (data.results || []).forEach(item => grid.appendChild(createCard(item, view === 'movies' ? 'movie' : 'tv')));
    } else if (view === 'watchlist') {
      const list = await getList('watchlist');
      sub.innerHTML = `<h2 class="pc-rail-sec__title serif">Saved <em>Watchlist</em></h2><div class="pc-grid" id="sub-grid"></div>`;
      const grid = document.getElementById('sub-grid');
      if (!list.length) grid.innerHTML = '<p style="color:var(--dim)">Your watchlist is empty.</p>';
      else list.forEach(item => grid.appendChild(createCard(item, item.type)));
    } else if (view === 'settings') {
      sub.innerHTML = `
        <h2 class="pc-rail-sec__title serif">Desktop <em>Settings</em></h2>
        <div class="settings-card">
          <p><strong>Java 21 Local Backend:</strong> Watchlist &amp; Continue Watching are stored locally in <code>%APPDATA%\\MovieboxJava\\store.json</code>.</p>
          <button type="button" class="btn btn--ghost" id="pc-clear-store">Clear Local Watchlist &amp; History</button>
        </div>`;
      document.getElementById('pc-clear-store')?.addEventListener('click', async () => {
        storeCache = {};
        try { await fetch('/api/store', { method: 'DELETE' }); } catch {}
        toast('Local desktop data cleared');
      });
    }
  }

  function init() {
    document.getElementById('pc-fullscreen')?.addEventListener('click', () => {
      const wrap = document.getElementById('pc-frame-wrap');
      if (document.fullscreenElement) document.exitFullscreen?.();
      else wrap?.requestFullscreen?.();
    });
    document.getElementById('pc-player-back')?.addEventListener('click', closePlayer);
    document.getElementById('pc-reload')?.addEventListener('click', loadPlayerStream);

    document.getElementById('pc-ep-toggle')?.addEventListener('click', () => {
      const el = document.getElementById('pc-episodes');
      el.hidden = !el.hidden;
    });
    document.getElementById('pc-season-select')?.addEventListener('change', e => {
      playerState.season = Number(e.target.value) || 1;
      playerState.episode = 1;
      updateEpUi();
      loadSeason(playerState.season);
      loadPlayerStream();
    });
    document.getElementById('pc-prev-ep')?.addEventListener('click', () => {
      if (playerState.episode > 1) {
        playerState.episode -= 1;
        updateEpUi();
        loadSeason(playerState.season);
        loadPlayerStream();
      }
    });
    document.getElementById('pc-next-ep')?.addEventListener('click', () => {
      playerState.episode += 1;
      updateEpUi();
      loadSeason(playerState.season);
      loadPlayerStream();
    });

    document.getElementById('pc-hero-play')?.addEventListener('click', () => {
      const item = heroItems[heroIdx];
      if (!item) return;
      openPlayer({ type: item.media_type || (item.first_air_date ? 'tv' : 'movie'), id: Number(item.id) });
    });
    document.getElementById('pc-hero-save')?.addEventListener('click', () => {
      const item = heroItems[heroIdx];
      if (!item) return;
      toggleWatchlist({
        id: Number(item.id),
        type: item.media_type || (item.first_air_date ? 'tv' : 'movie'),
        title: item.title || item.name || 'Untitled',
        year: (item.release_date || item.first_air_date || '').slice(0, 4),
        poster_path: item.poster_path
      });
    });

    document.querySelectorAll('.nav-item').forEach(btn => {
      btn.addEventListener('click', () => switchView(btn.dataset.view));
    });

    let searchTimer = null;
    document.getElementById('pc-search')?.addEventListener('input', e => {
      clearTimeout(searchTimer);
      const q = e.target.value.trim();
      searchTimer = setTimeout(async () => {
        if (!q) { switchView('home'); return; }
        document.getElementById('pc-player').hidden = true;
        document.getElementById('pc-browse').hidden = true;
        const sub = document.getElementById('pc-subview');
        sub.hidden = false;
        sub.innerHTML = `<h2 class="pc-rail-sec__title serif">Results for <em>“${q}”</em></h2><div class="pc-grid" id="sub-grid"></div>`;
        const data = await tmdb('/search/multi', { query: q });
        const grid = document.getElementById('sub-grid');
        (data.results || []).filter(x => x.media_type !== 'person').forEach(item => grid.appendChild(createCard(item)));
      }, 300);
    });

    document.addEventListener('contextmenu', e => {
      if (!e.target.matches('input, textarea')) e.preventDefault();
    });

    document.addEventListener('keydown', e => {
      if ((e.ctrlKey || e.metaKey) && e.key.toLowerCase() === 'k') {
        e.preventDefault();
        document.getElementById('pc-search')?.focus();
      } else if (e.key === 'F11') {
        e.preventDefault();
        if (document.fullscreenElement) document.exitFullscreen?.();
        else document.documentElement.requestFullscreen?.();
      }
    });

    renderHome();
    fetch('/api/ping').catch(() => {});
    setInterval(() => {
      fetch('/api/ping').catch(() => {});
    }, 3000);
    setInterval(() => {
      if (heroItems.length && document.getElementById('pc-player').hidden) {
        updateHero(heroIdx + 1);
      }
    }, 7000);
  }

  init();
})();
