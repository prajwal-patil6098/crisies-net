/**
 * ================================================================
 *  CrisisNet v3 — app.js
 *  Modules: MapModule · ChatModule · VehicleModule ·
 *           NetworkModule · MissionModule · ResultsModule
 * ================================================================
 */
'use strict';

/* ── CONFIG ─────────────────────────────────────────────────── */
const API = {
  BASE: 'http://localhost:8080/api',
  supplies:  '/supplies',
  locations: '/locations',
  routes:    '/routes',
  condition: '/routes/condition',
  optimize:  '/missions/optimize',
  chat:      '/chat',
  vehicles:  '/vehicles',
};

const COND = {
  CLEAR:      { label:'Clear',       color:'#2ecc71', w:3,   dash:null,   mult:1.0 },
  HEAVY_RAIN: { label:'Heavy Rain',  color:'#f1c40f', w:3,   dash:'8 4',  mult:1.5 },
  FLOODED:    { label:'Flooded',     color:'#e67e22', w:4,   dash:'5 5',  mult:2.5 },
  DAMAGED:    { label:'Damaged',     color:'#e84040', w:3,   dash:'4 8',  mult:null },
};

/* ── HTTP helper ─────────────────────────────────────────────── */
async function http(method, endpoint, body=null) {
  const opts = { method, headers:{'Content-Type':'application/json'} };
  if (body) opts.body = JSON.stringify(body);
  const r = await fetch(API.BASE + endpoint, opts);
  if (!r.ok) { const t = await r.text().catch(()=>''); throw new Error(t||`HTTP ${r.status}`); }
  return r.json();
}

/* ════════════════════════════════════════════════════════════════
   MAP MODULE — Leaflet initialisation + all layer management
   ════════════════════════════════════════════════════════════════ */
const MapModule = (() => {
  let map, routeLayers={}, pathLayer=null, cityMarkers={}, vehicleMarkers={};
  let locationCoords = {};  // cityName → [lat, lng]
  let selectMode = null;    // 'start' | 'end' | null (for click-to-select)

  function init() {
    map = L.map('map', {
      center: [10.65, 76.20], zoom: 8,
      zoomControl: true, attributionControl: false,
    });

    L.tileLayer('https://{s}.tile.openstreetmap.org/{z}/{x}/{y}.png', {
      maxZoom: 18, opacity: 0.7,
    }).addTo(map);

    L.control.attribution({ prefix: false })
      .addAttribution('© OpenStreetMap').addTo(map);
  }

  /* Draw city markers from /api/locations */
  function loadCities(locations) {
    locations.forEach(loc => {
      locationCoords[loc.cityName] = [loc.latitude, loc.longitude];

      const icon = L.divIcon({
        className: '',
        html: `<div class="city-marker" id="cm-${loc.cityName.replace(/\s/g,'-')}">${abbr(loc.cityName)}</div>`,
        iconSize: [36,36], iconAnchor: [18,18],
      });

      const marker = L.marker([loc.latitude, loc.longitude], { icon })
        .addTo(map)
        .bindPopup(cityPopup(loc));

      marker.on('click', () => handleCityClick(loc.cityName));
      cityMarkers[loc.cityName] = marker;
    });
  }

  function abbr(name) {
    if (name === 'Command HQ') return 'HQ';
    return name.split(' ').map(w=>w[0]).join('').slice(0,3).toUpperCase();
  }

  function cityPopup(loc) {
    return `<strong>${loc.cityName}</strong><br/>
            <span style="color:#8a9ab0">${loc.latitude.toFixed(4)}°N, ${loc.longitude.toFixed(4)}°E</span><br/><br/>
            <span style="color:#f1c40f;cursor:pointer" onclick="MapModule.setStart('${loc.cityName}')">▶ Set as Start</span>
            &nbsp;&nbsp;
            <span style="color:#e84040;cursor:pointer" onclick="MapModule.setEnd('${loc.cityName}')">▶ Set as End</span>`;
  }

  function handleCityClick(cityName) {
    const start = document.getElementById('startCity').value;
    if (!start || start === cityName) {
      setStart(cityName);
    } else {
      setEnd(cityName);
    }
  }

  function setStart(cityName) {
    document.getElementById('startCity').value = cityName;
    refreshCityHighlights();
    if (cityMarkers[cityName]) cityMarkers[cityName].closePopup();
  }

  function setEnd(cityName) {
    document.getElementById('endCity').value = cityName;
    refreshCityHighlights();
    if (cityMarkers[cityName]) cityMarkers[cityName].closePopup();
  }

  function refreshCityHighlights() {
    const start = document.getElementById('startCity').value;
    const end   = document.getElementById('endCity').value;
    Object.keys(cityMarkers).forEach(name => {
      const el = document.querySelector(`#cm-${name.replace(/\s/g,'-')}`);
      if (!el) return;
      el.classList.remove('is-start','is-end');
      if (name === start) el.classList.add('is-start');
      if (name === end)   el.classList.add('is-end');
    });
  }

  /* Draw all route polylines from /api/routes */
  function loadRoutes(routes) {
    // Clear existing
    Object.values(routeLayers).forEach(l => map.removeLayer(l));
    routeLayers = {};

    routes.forEach(route => {
      const cond = (route.roadCondition || 'CLEAR').toUpperCase();
      const cfg  = COND[cond] || COND.CLEAR;
      const src  = route.sourceLocation?.cityName;
      const dst  = route.destinationLocation?.cityName;
      if (!src || !dst || !locationCoords[src] || !locationCoords[dst]) return;

      const polyline = L.polyline(
        [locationCoords[src], locationCoords[dst]],
        {
          color:     cfg.color,
          weight:    cfg.w,
          opacity:   0.75,
          dashArray: cfg.dash,
        }
      ).addTo(map);

      polyline.bindTooltip(
        `${src} → ${dst}<br/>${route.distanceKm} km · <strong>${cfg.label}</strong>`,
        { sticky: true, className: 'leaflet-tooltip' }
      );

      routeLayers[route.id] = polyline;
    });
  }

  /* Update a single route polyline's style when condition changes */
  function updateRoutePolyline(routeId, newCondition) {
    const layer = routeLayers[routeId];
    if (!layer) return;
    const cfg = COND[newCondition] || COND.CLEAR;
    layer.setStyle({ color: cfg.color, dashArray: cfg.dash, weight: cfg.w });
  }

  /* Draw the optimised path as a highlighted overlay polyline */
  function drawOptimisedPath(cityNames) {
    // Remove old path
    if (pathLayer) { map.removeLayer(pathLayer); pathLayer = null; }
    if (!cityNames || cityNames.length < 2) return;

    const coords = cityNames.map(n => locationCoords[n]).filter(Boolean);
    if (coords.length < 2) return;

    // Draw glowing background line
    L.polyline(coords, { color:'#f5a623', weight:10, opacity:0.15 }).addTo(map);

    // Draw animated dashed path on top
    pathLayer = L.polyline(coords, {
      color:'#f5a623', weight:4, opacity:0.95,
      dashArray:'14 7', className:'animated-path',
    }).addTo(map);

    // Fit map to show full path
    map.fitBounds(pathLayer.getBounds(), { padding:[60,60], maxZoom:11 });
  }

  /* Vehicle markers */
  function updateVehicleMarkers(vehicles) {
    vehicles.forEach(v => {
      const emoji = v.status === 'ARRIVED' ? '✅' : v.status === 'EN_ROUTE' ? '🚛' : '🚐';
      const html = `<div class="veh-marker veh-marker--${v.status}">${emoji}</div>`;
      const icon = L.divIcon({ className:'', html, iconSize:[38,38], iconAnchor:[19,19] });
      const popup = `<strong>${v.vehicleName}</strong><br/>
                     Status: <strong style="color:${statusColor(v.status)}">${v.status}</strong><br/>
                     Location: ${v.currentCity || 'Unknown'}`;

      if (vehicleMarkers[v.id]) {
        vehicleMarkers[v.id].setLatLng([v.latitude, v.longitude]).setIcon(icon);
        vehicleMarkers[v.id].getPopup().setContent(popup);
      } else {
        vehicleMarkers[v.id] = L.marker([v.latitude, v.longitude], { icon })
          .addTo(map)
          .bindPopup(popup);
      }
    });
  }

  /* Animate a vehicle marker along path coordinates */
  async function animateVehicle(vehicleId, cityNames, missionId) {
    const coords = cityNames.map(n => locationCoords[n]).filter(Boolean);
    if (!coords.length || !vehicleMarkers[vehicleId]) return;

    // Mark vehicle EN_ROUTE in DB
    await http('POST', `${API.vehicles}/${vehicleId}/dispatch`, { missionId }).catch(()=>{});

    for (let i = 0; i < coords.length; i++) {
      vehicleMarkers[vehicleId].setLatLng(coords[i]);

      // Intermediate step: smooth interpolation between waypoints
      if (i < coords.length - 1) {
        const steps = 20;
        for (let s = 1; s <= steps; s++) {
          await sleep(80);
          const t   = s / steps;
          const lat = coords[i][0] + (coords[i+1][0] - coords[i][0]) * t;
          const lng = coords[i][1] + (coords[i+1][1] - coords[i][1]) * t;
          vehicleMarkers[vehicleId].setLatLng([lat, lng]);
        }
      } else {
        await sleep(200);
      }
    }

    // Mark arrived
    const destCity = cityNames[cityNames.length - 1];
    const lastCoord = coords[coords.length - 1];
    await http('POST', `${API.vehicles}/${vehicleId}/arrive`, {
      city: destCity, latitude: lastCoord[0], longitude: lastCoord[1],
    }).catch(()=>{});
  }

  function statusColor(s) {
    return s === 'IDLE' ? '#4a9eff' : s === 'EN_ROUTE' ? '#f5a623' : '#2ecc71';
  }

  function sleep(ms) { return new Promise(r => setTimeout(r, ms)); }

  function getCoords(cityName) { return locationCoords[cityName]; }

  // Expose setStart/setEnd globally for popup onclick
  window.MapModule = { setStart, setEnd };

  return { init, loadCities, loadRoutes, updateRoutePolyline, drawOptimisedPath,
           updateVehicleMarkers, animateVehicle, refreshCityHighlights, getCoords };
})();

/* ════════════════════════════════════════════════════════════════
   CHAT MODULE
   ════════════════════════════════════════════════════════════════ */
const ChatModule = (() => {
  const history = [];   // Anthropic-format: [{role, content}]
  let isLoading = false;

  function init() {
    document.getElementById('chatSend').addEventListener('click', handleSend);
    document.getElementById('chatInput').addEventListener('keydown', e => {
      if (e.key === 'Enter' && !e.shiftKey) { e.preventDefault(); handleSend(); }
    });
    // Quick action buttons
    document.querySelectorAll('.qbtn').forEach(btn => {
      btn.addEventListener('click', () => sendMessage(btn.dataset.msg));
    });
  }

  function handleSend() {
    const input = document.getElementById('chatInput');
    const msg   = input.value.trim();
    if (!msg || isLoading) return;
    input.value = '';
    sendMessage(msg);
  }

  async function sendMessage(text) {
    if (isLoading) return;
    appendMessage('user', text);
    isLoading = true;
    const sendBtn = document.getElementById('chatSend');
    sendBtn.disabled = true;

    const typingId = appendTyping();

    try {
      const resp = await http('POST', API.chat, { message: text, history: [...history] });
      removeTyping(typingId);

      // Update history for next turn
      history.push({ role:'user',      content: text });
      history.push({ role:'assistant', content: resp.response });

      appendMessage('bot', resp.response, resp.mode);
      updateChatMode(resp.mode);
    } catch (err) {
      removeTyping(typingId);
      appendMessage('bot', `⚠ Could not reach CrisisNet AI: ${err.message}`, null);
    } finally {
      isLoading = false;
      sendBtn.disabled = false;
    }
  }

  function appendMessage(role, text, mode=null) {
    const box = document.getElementById('chatMessages');
    const div = document.createElement('div');
    div.className = `chat-msg chat-msg--${role}`;

    const avatar = role === 'user' ? '👤' : '🤖';
    const modeTag = mode
      ? `<span class="chat-mode-badge chat-mode-badge--${modeCss(mode)}">${modeIcon(mode)}</span>`
      : '';

    div.innerHTML = `
      <div class="chat-msg__avatar">${avatar}</div>
      <div class="chat-msg__bubble">${escapeHtml(text).replace(/\n/g,'<br/>')}${modeTag}</div>
    `;
    box.appendChild(div);
    box.scrollTop = box.scrollHeight;
    return div;
  }

  function appendTyping() {
    const box = document.getElementById('chatMessages');
    const id  = 'typing-' + Date.now();
    const div = document.createElement('div');
    div.id = id; div.className = 'chat-msg chat-msg--bot chat-msg--typing';
    div.innerHTML = `<div class="chat-msg__avatar">🤖</div>
                     <div class="chat-msg__bubble">Analysing situation<span class="dots">…</span></div>`;
    box.appendChild(div);
    box.scrollTop = box.scrollHeight;
    return id;
  }

  function removeTyping(id) {
    document.getElementById(id)?.remove();
  }

  function modeCss(mode) {
    if (mode === 'GROQ')      return 'groq';
    if (mode === 'ANTHROPIC') return 'api';
    if (mode === 'RULE_BASED') return 'rule';
    return 'rule';
  }

  function modeIcon(mode) {
    if (mode === 'GROQ')       return '⚡ Groq LLaMA';
    if (mode === 'ANTHROPIC')  return '✦ Claude AI';
    if (mode === 'RULE_BASED') return '⚙ Rule-Based';
    return '⚙ Rule-Based';
  }

  function updateChatMode(mode) {
    const el = document.getElementById('chatMode');
    if (!el) return;
    const msgs = {
      GROQ:       '⚡ Powered by Groq — LLaMA 3.3 70B (Free)',
      ANTHROPIC:  '✦ Powered by Anthropic Claude',
      RULE_BASED: '⚙ Rule-Based mode — add groq.api.key for free AI',
    };
    el.textContent = msgs[mode] || msgs.RULE_BASED;
  }

  function escapeHtml(t) {
    return t.replace(/&/g,'&amp;').replace(/</g,'&lt;').replace(/>/g,'&gt;');
  }

  return { init, sendMessage };
})();

/* ════════════════════════════════════════════════════════════════
   VEHICLE MODULE
   ════════════════════════════════════════════════════════════════ */
const VehicleModule = (() => {
  let vehicles = [];
  let lastMission = null;   // Stored after optimisation for dispatch

  async function load() {
    try {
      vehicles = await http('GET', API.vehicles);
      renderStrip(vehicles);
      MapModule.updateVehicleMarkers(vehicles);
      updateKPI();
    } catch (err) {
      document.getElementById('vehicleStrip').innerHTML =
        '<div class="vcard-skeleton">⚠ Cannot load vehicles</div>';
    }
  }

  function renderStrip(vlist) {
    const strip = document.getElementById('vehicleStrip');
    strip.innerHTML = '';
    vlist.forEach(v => {
      const card = document.createElement('div');
      card.className = `vcard vcard--${v.status}`;
      card.innerHTML = `
        <div class="vcard__name">${vehicleIcon(v.status)} ${v.vehicleName}</div>
        <div class="vcard__row">
          <span class="vcard__status vcard__status--${v.status}">${v.status}</span>
          <span class="vcard__city">📍 ${v.currentCity || '—'}</span>
        </div>
        <div class="vcard__mission">${v.assignedMissionId ? `Mission #${v.assignedMissionId}` : 'Unassigned'}</div>
      `;
      strip.appendChild(card);
    });
  }

  function vehicleIcon(s) {
    return s === 'EN_ROUTE' ? '🚛' : s === 'ARRIVED' ? '✅' : '🚐';
  }

  function updateKPI() {
    const active = vehicles.filter(v => v.status === 'EN_ROUTE').length;
    document.getElementById('kpiVehicleVal').textContent = active;
  }

  /* Render dispatch buttons in results panel */
  function renderDispatchButtons(missionId, routePath) {
    lastMission = { missionId, routePath };
    const container = document.getElementById('dispatchBtns');
    container.innerHTML = '';
    vehicles.forEach(v => {
      const btn = document.createElement('button');
      btn.className = 'btn-dispatch';
      btn.textContent = `${vehicleIcon(v.status)} ${v.vehicleName}`;
      btn.disabled = (v.status === 'EN_ROUTE');
      btn.addEventListener('click', () => dispatch(v.id, missionId, routePath, btn));
      container.appendChild(btn);
    });
    document.getElementById('dispatchBar').style.display = 'block';
  }

  async function dispatch(vehicleId, missionId, routePath, btn) {
    btn.disabled = true;
    btn.textContent = '⏳ Dispatching…';
    // Animate on the map
    await MapModule.animateVehicle(vehicleId, routePath, missionId);
    // Reload vehicles
    await load();
  }

  return { load, renderDispatchButtons };
})();

/* ════════════════════════════════════════════════════════════════
   NETWORK MODULE — routes, condition dropdowns
   ════════════════════════════════════════════════════════════════ */
const NetworkModule = (() => {
  let routesData = [];

  async function load() {
    try {
      routesData = await http('GET', API.routes);
      render(routesData);
      MapModule.loadRoutes(routesData);
      updateKPI();
    } catch(e) {
      document.getElementById('routeList').innerHTML =
        '<li class="route-skeleton">⚠ Cannot load routes</li>';
    }
  }

  function render(routes) {
    const list = document.getElementById('routeList');
    list.innerHTML = '';
    routes.forEach(route => {
      const cond = (route.roadCondition || 'CLEAR').toUpperCase();
      const src  = route.sourceLocation?.cityName ?? '?';
      const dst  = route.destinationLocation?.cityName ?? '?';
      const cfg  = COND[cond] || COND.CLEAR;

      const li = document.createElement('li');
      li.className = `route-item ${cond}`;
      li.dataset.id = route.id;

      const opts = Object.entries(COND).map(([k,v]) =>
        `<option value="${k}" ${k===cond?'selected':''}>${v.label}</option>`
      ).join('');

      li.innerHTML = `
        <div>
          <div class="route-item__name">${src} → ${dst}</div>
          <div class="route-item__dist">${route.distanceKm} km · eff: ${
            cond === 'DAMAGED' ? '∞'
            : (route.distanceKm * cfg.mult).toFixed(1) + ' km'
          }</div>
        </div>
        <select class="cond-select ${cond}" data-id="${route.id}">
          ${opts}
        </select>`;
      list.appendChild(li);
    });
  }

  async function handleConditionChange(routeId, newCond) {
    const li  = document.querySelector(`.route-item[data-id="${routeId}"]`);
    const sel = li?.querySelector('.cond-select');
    if (li) { li.className = `route-item ${newCond}`; }
    if (sel) { sel.className = `cond-select ${newCond}`; }

    // Update map polyline
    MapModule.updateRoutePolyline(routeId, newCond);
    updateKPI();

    try {
      await http('PUT', API.condition, { routeId, roadCondition: newCond });
    } catch(e) {
      alert(`Failed to update road condition: ${e.message}`);
      await load(); // reload to get true state
    }
  }

  function wireEvents() {
    document.getElementById('routeList').addEventListener('change', e => {
      const sel = e.target.closest('select.cond-select[data-id]');
      if (!sel) return;
      handleConditionChange(parseInt(sel.dataset.id), sel.value);
    });
  }

  function updateKPI() {
    const clear = routesData.filter(r=>r.roadCondition==='CLEAR').length;
    document.getElementById('kpiRouteVal').textContent = clear;
  }

  return { load, wireEvents };
})();

/* ════════════════════════════════════════════════════════════════
   MISSION MODULE — supply catalogue + city dropdowns + launch
   ════════════════════════════════════════════════════════════════ */
const MissionModule = (() => {
  let missionCount = 0;

  async function load() {
    try {
      const [supplies, locations] = await Promise.all([
        http('GET', API.supplies),
        http('GET', API.locations),
      ]);
      renderSupplies(supplies);
      renderDropdowns(locations);
      MapModule.loadCities(locations);
    } catch(e) {
      document.getElementById('supplyList').innerHTML =
        '<div class="supply-skeleton">⚠ Cannot load data</div>';
    }
  }

  function renderSupplies(supplies) {
    const list = document.getElementById('supplyList');
    list.innerHTML = '';
    supplies.forEach(s => {
      const stock = s.inStock ?? 0;
      const out   = stock <= 0;
      let sc='stock-pip--ok', sl=`${stock} in stock`;
      if (stock===0) { sc='stock-pip--out'; sl='OUT OF STOCK'; }
      else if (stock<=3) sc='stock-pip--low';

      const row = document.createElement('div');
      row.className = `supply-row${out?' supply-row--out':''}`;
      row.title = `Priority: ${s.survivalPriorityValue}${s.perishable?' | Perishable':''}`;
      row.innerHTML = `
        <div style="flex:1;min-width:0">
          <div class="supply-row__name">${s.itemName}</div>
          <div class="supply-row__wt">${s.weightKg} kg · pri ${s.survivalPriorityValue}</div>
        </div>
        ${s.perishable ? '<span class="perish-pip">🔥 PERISH</span>' : ''}
        <span class="stock-pip ${sc}">${sl}</span>`;
      list.appendChild(row);
    });
  }

  function renderDropdowns(locations) {
    ['startCity','endCity'].forEach(id => {
      const sel = document.getElementById(id);
      sel.innerHTML = '<option value="">— Select —</option>';
      locations.forEach(l => {
        const o = document.createElement('option');
        o.value = l.cityName; o.textContent = l.cityName;
        sel.appendChild(o);
      });
    });
    if (locations.length >= 2) {
      document.getElementById('startCity').value = locations[0].cityName;
      document.getElementById('endCity').value   = locations[1].cityName;
    }
    // Sync highlights after setting defaults
    MapModule.refreshCityHighlights();

    // Sync map on dropdown change
    ['startCity','endCity'].forEach(id => {
      document.getElementById(id).addEventListener('change', () =>
        MapModule.refreshCityHighlights());
    });
  }

  async function launch() {
    const btn   = document.getElementById('optimizeBtn');
    const errEl = document.getElementById('formError');
    errEl.textContent = '';

    const cap   = parseInt(document.getElementById('truckCapacity').value, 10);
    const start = document.getElementById('startCity').value.trim();
    const end   = document.getElementById('endCity').value.trim();

    if (!cap||cap<=0)    { errEl.textContent='Enter valid truck capacity.'; return; }
    if (!start)          { errEl.textContent='Select a start city.'; return; }
    if (!end)            { errEl.textContent='Select a disaster zone.'; return; }
    if (start===end)     { errEl.textContent='Start and destination must differ.'; return; }

    btn.disabled=true; btn.innerHTML='<span>⏳</span> COMPUTING…';
    document.getElementById('mapComputing').classList.add('active');

    // Auto-switch to Results tab
    TabModule.switchTo('results');

    try {
      const data = await http('POST', API.optimize, {
        truckCapacity: cap, startLocation: start, endLocation: end,
      });
      missionCount++;
      document.getElementById('kpiMissions').textContent = missionCount;

      // Draw path on map
      MapModule.drawOptimisedPath(data.routePath);

      // Render results
      ResultsModule.render(data);

      // Dispatch buttons
      VehicleModule.renderDispatchButtons(data.missionId, data.routePath);

      // Refresh supply catalogue
      const supplies = await http('GET', API.supplies).catch(()=>null);
      if (supplies) renderSupplies(supplies);

      // Tell chat about the mission
      setTimeout(() => {
        ChatModule.sendMessage(
          `Mission #${data.missionId} completed. Route: ${(data.routePath||[]).join(' → ')}. ` +
          `${data.selectedSupplies?.length ?? 0} items loaded (${data.totalWeightUsed} kg). ` +
          `Any concerns about this mission?`
        );
      }, 800);

    } catch(e) {
      errEl.textContent = `Optimisation failed: ${e.message}`;
      TabModule.switchTo('results');
    } finally {
      btn.disabled=false; btn.innerHTML='<span>⚡</span> LAUNCH OPTIMISATION';
      document.getElementById('mapComputing').classList.remove('active');
    }
  }

  function wireEvents() {
    document.getElementById('optimizeBtn').addEventListener('click', launch);
    document.getElementById('truckCapacity').addEventListener('keydown', e => {
      if (e.key==='Enter') launch();
    });
  }

  return { load, wireEvents };
})();

/* ════════════════════════════════════════════════════════════════
   RESULTS MODULE
   ════════════════════════════════════════════════════════════════ */
const ResultsModule = (() => {
  function render(data) {
    document.getElementById('resultsPh').classList.add('hidden');
    const body = document.getElementById('resultsBody');
    body.classList.remove('hidden');

    document.getElementById('missionId').textContent = `#${data.missionId}`;

    // Route path
    const pathDiv = document.getElementById('routePathDisplay');
    pathDiv.innerHTML = '';
    const noRoute = document.getElementById('noRouteWarn');

    if (!data.routeFound || !data.routePath?.length) {
      pathDiv.innerHTML = '<span style="color:var(--red);font-family:var(--font-m);font-size:.72rem;padding:.5rem">⚠ No passable route found.</span>';
      noRoute.classList.remove('hidden');
      document.getElementById('totalDistance').textContent = '—';
      document.getElementById('routeStops').textContent    = '—';
    } else {
      noRoute.classList.add('hidden');
      data.routePath.forEach((city, i) => {
        const span = document.createElement('span');
        span.className = 'rp-city';
        span.textContent = city;
        span.style.animationDelay = `${i*70}ms`;
        pathDiv.appendChild(span);
        if (i < data.routePath.length-1) {
          const arr = document.createElement('span');
          arr.className = 'rp-arrow'; arr.textContent = '→';
          pathDiv.appendChild(arr);
        }
      });
      document.getElementById('totalDistance').textContent =
        `${data.totalDistanceKm?.toFixed(1)} km (weighted)`;
      document.getElementById('routeStops').textContent =
        `${data.routePath.length} cities`;
    }

    // Capacity bar
    const used = data.totalWeightUsed ?? 0;
    const cap  = data.truckCapacity   ?? 1;
    const pct  = Math.min(100, Math.round(used/cap*100));
    document.getElementById('capLabel').textContent     = `${used} / ${cap} kg`;
    document.getElementById('capBarFill').style.width   = `${pct}%`;

    // Supplies table
    const tbody = document.getElementById('supTableBody');
    tbody.innerHTML = '';
    (data.selectedSupplies ?? []).forEach((item, i) => {
      const perishable = item.perishable === true;
      const sl = item.inStock ?? 0;
      let sc = sl===0?'stok-out':sl<=3?'stok-low':'stok-ok';
      const tr = document.createElement('tr');
      tr.style.animationDelay = `${i*40}ms`;
      if (perishable) tr.classList.add('row-perish');
      tr.innerHTML = `
        <td>${i+1}</td>
        <td>${item.itemName}${perishable?' 🔥':''}</td>
        <td>${item.weightKg} kg</td>
        <td>${item.survivalPriorityValue}</td>
        <td class="${sc}">${sl}</td>`;
      tbody.appendChild(tr);
    });
    document.getElementById('totWt').textContent  = `${used} kg`;
    document.getElementById('totPri').textContent = data.totalPriorityValue ?? 0;

    // Score cards
    document.getElementById('scWt').textContent    = `${used} kg`;
    document.getElementById('scCap').textContent   = cap;
    document.getElementById('scPri').textContent   = data.totalPriorityValue ?? 0;
    document.getElementById('scItems').textContent = data.selectedSupplies?.length ?? 0;
  }

  return { render };
})();

/* ════════════════════════════════════════════════════════════════
   TAB MODULE
   ════════════════════════════════════════════════════════════════ */
const TabModule = (() => {
  function init() {
    document.querySelectorAll('.tab-btn').forEach(btn => {
      btn.addEventListener('click', () => switchTo(btn.dataset.tab));
    });
  }

  function switchTo(tab) {
    document.querySelectorAll('.tab-btn').forEach(b => {
      b.classList.toggle('tab-btn--active', b.dataset.tab === tab);
    });
    document.querySelectorAll('.tab-pane').forEach(p => {
      p.classList.toggle('tab-pane--active', p.id === `tab${cap(tab)}`);
    });
  }

  function cap(s) { return s.charAt(0).toUpperCase() + s.slice(1); }

  return { init, switchTo };
})();

/* ════════════════════════════════════════════════════════════════
   STATUS & CLOCK
   ════════════════════════════════════════════════════════════════ */
function startClock() {
  const tick = () => {
    document.getElementById('clock').textContent =
      new Date().toLocaleTimeString('en-IN',{hour:'2-digit',minute:'2-digit',second:'2-digit',hour12:false});
  };
  tick(); setInterval(tick, 1000);
}

async function checkStatus() {
  try {
    await http('GET', API.locations);
    document.getElementById('statusDot').className   = 'status-dot online';
    document.getElementById('statusLabel').textContent = 'Systems Online';
  } catch {
    document.getElementById('statusDot').className   = 'status-dot offline';
    document.getElementById('statusLabel').textContent = 'Backend Offline';
  }
}

/* ════════════════════════════════════════════════════════════════
   BOOT
   ════════════════════════════════════════════════════════════════ */
document.addEventListener('DOMContentLoaded', async () => {
  startClock();
  MapModule.init();
  TabModule.init();
  ChatModule.init();
  NetworkModule.wireEvents();
  MissionModule.wireEvents();

  // Refresh vehicles button
  document.getElementById('refreshVehicles').addEventListener('click', () => VehicleModule.load());

  // Check backend status
  await checkStatus();

  // Load all data in parallel
  await Promise.allSettled([
    MissionModule.load(),
    NetworkModule.load(),
    VehicleModule.load(),
  ]);

  // Poll vehicle positions every 10 seconds
  setInterval(() => VehicleModule.load(), 10_000);
});