/*
 * Browser client for the Catan game. Draws the board as SVG from /api/state and posts every
 * click to the Java server, which owns all the rules. Nothing here decides what is legal;
 * the candidate highlighting only hides clicks the server would reject anyway.
 *
 * UI code in this file: written by Claude Fable 5.1, for UI purposes only.
 */
(function () {
  'use strict';

  // ---------- geometry ----------
  const S = 50;                       // hex size: centre to corner
  const UX = Math.sqrt(3) / 2 * S;    // one board x unit in pixels
  const UY = S / 2;                   // one board y unit in pixels
  const CORNERS = [[0, -2], [1, -1], [1, 1], [0, 2], [-1, 1], [-1, -1]];
  const RESOURCES = ['WOOD', 'BRICK', 'SHEEP', 'WHEAT', 'ORE'];
  const RESOURCE_NAMES = { WOOD: 'Wood', BRICK: 'Brick', SHEEP: 'Sheep', WHEAT: 'Wheat', ORE: 'Ore' };
  const COLOUR_NAMES = ['Red', 'Blue', 'Orange', 'White'];
  const COLOURS = ['#e03b3b', '#3b7be0', '#f0932b', '#f1f1f1'];

  const $ = (id) => document.getElementById(id);
  const svgNS = 'http://www.w3.org/2000/svg';

  // ---------- client state ----------
  let state = null;
  let lastVersion = -1;
  let ui = resetUi();
  let modalKey = null;

  function resetUi() {
    return { mode: null, knight: false, picked: [], busy: false };
  }

  // ---------- networking ----------
  async function api(path, params, method) {
    const query = new URLSearchParams();
    Object.entries(params || {}).forEach(([key, value]) => {
      if (Array.isArray(value)) {
        value.forEach((v) => query.append(key, v));
      } else if (value !== null && value !== undefined && value !== '') {
        query.append(key, value);
      }
    });
    const url = '/api' + path + (query.toString() ? '?' + query.toString() : '');
    const response = await fetch(url, { method: method || 'POST' });
    const body = await response.json();
    if (!response.ok) {
      throw new Error(body.error || 'Something went wrong');
    }
    return body;
  }

  async function act(path, params) {
    if (ui.busy) return false;
    ui.busy = true;
    try {
      const next = await api(path, params);
      ui = resetUi();
      applyState(next);
      return true;
    } catch (problem) {
      toast(problem.message);
      return false;
    } finally {
      ui.busy = false;
    }
  }

  async function refresh() {
    try {
      const next = await api('/state', {}, 'GET');
      if (next.version !== lastVersion) {
        applyState(next);
      }
    } catch (ignored) {
      // The server is probably restarting; try again on the next tick.
    }
  }

  function applyState(next) {
    const phaseChanged = !state || state.phase !== next.phase;
    state = next;
    lastVersion = next.version;
    if (phaseChanged) {
      ui = resetUi();
      closeModal();
    }
    render();
  }

  // ---------- rendering ----------
  function render() {
    if (!state || state.phase === 'LOBBY') {
      $('app').classList.add('hidden');
      $('lobby').classList.remove('hidden');
      return;
    }
    $('lobby').classList.add('hidden');
    $('app').classList.remove('hidden');

    deriveMode();
    renderTopbar();
    renderPlayers();
    renderBoard();
    renderSide();
    renderBottom();
    renderAutoModals();
  }

  function deriveMode() {
    switch (state.phase) {
      case 'SETUP_SETTLEMENT': ui.mode = 'settlement'; break;
      case 'SETUP_ROAD': ui.mode = 'road'; break;
      case 'ROBBER': ui.mode = 'robber'; break;
      case 'ACTIONS': break; // whatever the player armed
      default: ui.mode = null;
    }
  }

  function player(name) {
    return state.players.find((p) => p.name === name);
  }

  function current() {
    return player(state.currentPlayer);
  }

  function active() {
    return player(state.activePlayer);
  }

  function renderTopbar() {
    $('turn-label').textContent = 'Turn ' + state.turn;
    $('phase-label').textContent = phaseLabel();
    $('hint').innerHTML = hintText();
    renderTarget();
    renderDice();
  }

  function phaseLabel() {
    return {
      SETUP_SETTLEMENT: 'Setup', SETUP_ROAD: 'Setup', ROLL: 'Roll', DISCARD: 'Discard',
      ROBBER: 'Robber', ACTIONS: 'Build & trade', FINISHED: 'Game over',
    }[state.phase] || state.phase;
  }

  function hintText() {
    const who = chip(active());
    switch (state.phase) {
      case 'SETUP_SETTLEMENT': return who + ', place a settlement';
      case 'SETUP_ROAD': return who + ', place a road next to your settlement';
      case 'ROLL': return who + ', roll the dice';
      case 'DISCARD': return who + ' must discard ' + active().mustDiscard + ' cards';
      case 'ROBBER': return who + ', move the robber';
      case 'ACTIONS':
        if (ui.mode === 'settlement') return 'Choose where to build the settlement';
        if (ui.mode === 'city') return 'Choose a settlement to upgrade';
        if (ui.mode === 'road') return 'Choose an edge for the road';
        if (ui.mode === 'roadbuilding') return 'Road Building: choose ' + (2 - ui.picked.length) + ' more edge' + (ui.picked.length === 1 ? '' : 's');
        if (ui.mode === 'robber') return 'Knight: choose a hex for the robber';
        return who + "'s turn";
      case 'FINISHED': return chip(player(state.winner)) + ' wins!';
      default: return '';
    }
  }

  function renderTarget() {
    const slider = $('target-slider');
    if (document.activeElement !== slider) slider.value = state.pointsToWin;
    $('target-label').textContent = state.pointsToWin;
    slider.disabled = state.phase === 'FINISHED';
  }

  function chip(p) {
    if (!p) return '';
    return '<span style="color:' + COLOURS[p.colour] + '">' + escapeHtml(p.name) + '</span>';
  }

  function renderDice() {
    const dice = $('dice').children;
    const roll = state.lastRoll;
    if (!roll) {
      [...dice].forEach((die) => { die.classList.remove('rolled'); die.innerHTML = ''; });
      return;
    }
    // The rules only know the total; split it into two faces for display, stable per version.
    const options = [];
    for (let a = 1; a <= 6; a++) {
      const b = roll - a;
      if (b >= 1 && b <= 6) options.push([a, b]);
    }
    const [a, b] = options[state.version % options.length];
    drawDie(dice[0], a);
    drawDie(dice[1], b);
  }

  function drawDie(el, value) {
    const spots = {
      1: [[50, 50]], 2: [[25, 25], [75, 75]], 3: [[25, 25], [50, 50], [75, 75]],
      4: [[25, 25], [75, 25], [25, 75], [75, 75]], 5: [[25, 25], [75, 25], [50, 50], [25, 75], [75, 75]],
      6: [[25, 25], [75, 25], [25, 50], [75, 50], [25, 75], [75, 75]],
    };
    el.classList.add('rolled');
    el.innerHTML = spots[value].map(([x, y]) => '<span class="pip" style="left:' + x + '%;top:' + y + '%"></span>').join('');
  }

  function renderPlayers() {
    const box = $('players');
    box.innerHTML = '';
    state.players.forEach((p) => {
      const div = document.createElement('div');
      div.className = 'player' + (p.name === state.activePlayer && state.phase !== 'FINISHED' ? ' active' : '');
      div.style.setProperty('--pc', COLOURS[p.colour]);
      const badges = [];
      if (p.hasLongestRoad) badges.push('<span class="badge">Longest road</span>');
      if (p.hasLargestArmy) badges.push('<span class="badge">Largest army</span>');
      if (p.mustDiscard) badges.push('<span class="badge warn">Discard ' + p.mustDiscard + '</span>');
      if (state.winner === p.name) badges.push('<span class="badge">Winner</span>');
      div.innerHTML =
        '<div class="head">' +
          '<div class="name"><span class="swatch"></span>' + escapeHtml(p.name) + '</div>' +
          '<div class="vp"><svg class="icon"><use href="#icon-VP"/></svg>' + p.victoryPoints + '<small>/' + state.pointsToWin + '</small></div>' +
        '</div>' +
        '<div class="stats">' +
          stat('icon-WHEAT', p.handSize, 'Resource cards') +
          stat('icon-DEV', p.developmentCards.length, 'Development cards') +
          stat('icon-KNIGHT', p.knightsPlayed, 'Knights played') +
          stat('icon-ROAD', p.longestRoadLength, 'Longest road') +
        '</div>' +
        '<div class="pieces">' +
          '<span>' + p.settlements + ' settlements</span><span>' + p.cities + ' cities</span><span>' + p.roads + ' roads</span>' +
        '</div>' +
        (badges.length ? '<div class="badges">' + badges.join('') + '</div>' : '');
      box.appendChild(div);
    });
  }

  function stat(icon, value, title) {
    return '<span class="stat" title="' + title + '"><svg class="icon"><use href="#' + icon + '"/></svg>' + value + '</span>';
  }

  // ---------- board ----------
  function px(x) { return x * UX; }
  function py(y) { return y * UY; }

  function hexPoints(cx, cy) {
    return CORNERS.map(([dx, dy]) => px(cx + dx) + ',' + py(cy + dy)).join(' ');
  }

  function el(tag, attrs, parent) {
    const node = document.createElementNS(svgNS, tag);
    Object.entries(attrs || {}).forEach(([k, v]) => node.setAttribute(k, v));
    if (parent) parent.appendChild(node);
    return node;
  }

  function renderBoard() {
    const svg = $('board');
    svg.innerHTML = '';
    const board = state.board;
    const spots = new Map(board.intersections.map((i) => [i.id, i]));
    const me = current();

    // Sea ring: decorative hexes around the island.
    const sea = el('g', {}, svg);
    for (let q = -3; q <= 3; q++) {
      for (let r = -3; r <= 3; r++) {
        if (Math.max(Math.abs(q), Math.abs(r), Math.abs(q + r)) !== 3) continue;
        el('polygon', { class: 'hex sea', points: hexPoints(2 * q + r, 3 * r) }, sea);
      }
    }

    // Land tiles.
    const land = el('g', {}, svg);
    const robberMode = ui.mode === 'robber';
    board.tiles.forEach((tile) => {
      const pickable = robberMode && !tile.robber;
      const poly = el('polygon', {
        class: 'hex ' + tile.type + (pickable ? ' pickable' : ''),
        points: hexPoints(tile.x, tile.y),
      }, land);
      if (pickable) {
        poly.addEventListener('click', () => pickRobberHex(tile.index));
      }
      if (tile.token) {
        const hot = tile.token === 6 || tile.token === 8;
        const g = el('g', { class: 'token' + (hot ? ' hot' : ''), transform: 'translate(' + px(tile.x) + ',' + py(tile.y) + ')' }, land);
        el('circle', { r: 16 }, g);
        el('text', { y: -2 }, g).textContent = tile.token;
        const pips = 6 - Math.abs(7 - tile.token);
        for (let i = 0; i < pips; i++) {
          el('circle', { class: 'pip', cx: (i - (pips - 1) / 2) * 4, cy: 9, r: 1.4 }, g);
        }
        if (pickable) g.style.pointerEvents = 'none';
      }
      if (tile.robber) {
        const g = el('g', { transform: 'translate(' + (px(tile.x) + 20) + ',' + (py(tile.y) + 12) + ')' }, land);
        el('path', { class: 'robber', d: 'M -8 14 Q -9 2 -3.5 0 A 5.5 5.5 0 1 1 3.5 0 Q 9 2 8 14 Z' }, g);
        g.style.pointerEvents = 'none';
      }
    });

    // Roads.
    const roads = el('g', {}, svg);
    board.edges.filter((e) => e.owner !== null).forEach((e) => {
      const a = spots.get(e.a), b = spots.get(e.b);
      const coords = { x1: px(a.x), y1: py(a.y), x2: px(b.x), y2: py(b.y) };
      el('line', Object.assign({ class: 'road-outline' }, coords), roads);
      el('line', Object.assign({ class: 'road pc' + e.owner }, coords), roads);
    });

    // Candidate edges for road placement.
    const candidates = el('g', {}, svg);
    if (ui.mode === 'road' || ui.mode === 'roadbuilding') {
      roadCandidates().forEach((e) => {
        const a = spots.get(e.a), b = spots.get(e.b);
        const selected = ui.picked.some((p) => sameEdge(p, e));
        const line = el('line', {
          class: 'candidate-edge' + (selected ? ' selected' : ''),
          x1: px(a.x), y1: py(a.y), x2: px(b.x), y2: py(b.y),
        }, candidates);
        line.addEventListener('click', () => pickEdge(e));
      });
    }

    // Buildings and candidate spots.
    const pieces = el('g', {}, svg);
    board.intersections.forEach((spot) => {
      const x = px(spot.x), y = py(spot.y);
      if (spot.building) {
        const upgradable = ui.mode === 'city' && spot.building === 'settlement' && spot.owner === me.colour;
        const shape = spot.building === 'city'
          ? 'M -12 8 L -12 -3 L -6 -10 L 0 -3 L 0 -1 L 12 -1 L 12 8 Z'
          : 'M -8 7 L -8 -2 L 0 -9 L 8 -2 L 8 7 Z';
        const path = el('path', {
          class: 'building pc' + spot.owner + (upgradable ? ' upgradable' : ''),
          d: shape, transform: 'translate(' + x + ',' + y + ')',
        }, pieces);
        if (upgradable) path.addEventListener('click', () => act('/build/city', { id: spot.id }));
      } else if (ui.mode === 'settlement' && settlementAllowed(spot)) {
        const circle = el('circle', { class: 'candidate', cx: x, cy: y, r: 9 }, pieces);
        circle.addEventListener('click', () => placeSettlement(spot.id));
      }
    });
  }

  // ---------- legality hints (server still has the final say) ----------
  function neighbours() {
    const map = new Map();
    state.board.edges.forEach((e) => {
      if (!map.has(e.a)) map.set(e.a, []);
      if (!map.has(e.b)) map.set(e.b, []);
      map.get(e.a).push(e.b);
      map.get(e.b).push(e.a);
    });
    return map;
  }

  function settlementAllowed(spot) {
    const spots = new Map(state.board.intersections.map((i) => [i.id, i]));
    const near = neighbours().get(spot.id) || [];
    if (near.some((id) => spots.get(id).owner !== null)) return false;
    if (state.phase === 'SETUP_SETTLEMENT') return true;
    const me = current().colour;
    return state.board.edges.some((e) => e.owner === me && (e.a === spot.id || e.b === spot.id));
  }

  function roadCandidates() {
    const board = state.board;
    const spots = new Map(board.intersections.map((i) => [i.id, i]));
    const empty = board.edges.filter((e) => e.owner === null);
    if (state.phase === 'SETUP_ROAD') {
      return empty.filter((e) => e.a === state.setupSettlement || e.b === state.setupSettlement);
    }
    const me = current().colour;
    const reaches = (id) => {
      const spot = spots.get(id);
      if (spot.owner === me) return true;
      if (spot.owner !== null) return false; // cannot pass through another player's building
      if (board.edges.some((e) => e.owner === me && (e.a === id || e.b === id))) return true;
      return ui.picked.some((p) => p.a === id || p.b === id);
    };
    return empty.filter((e) => !ui.picked.some((p) => sameEdge(p, e)) && (reaches(e.a) || reaches(e.b)));
  }

  function sameEdge(p, e) {
    return (p.a === e.a && p.b === e.b) || (p.a === e.b && p.b === e.a);
  }

  // ---------- board actions ----------
  function placeSettlement(id) {
    if (state.phase === 'SETUP_SETTLEMENT') return act('/setup/settlement', { id });
    return act('/build/settlement', { id });
  }

  function pickEdge(edge) {
    if (state.phase === 'SETUP_ROAD') return act('/setup/road', { from: edge.a, to: edge.b });
    if (ui.mode === 'roadbuilding') {
      ui.picked.push(edge);
      if (ui.picked.length === 2) {
        return act('/play-card', { type: 'ROAD_BUILDING', road: ui.picked.map((p) => p.a + '-' + p.b) });
      }
      render();
      return;
    }
    return act('/build/road', { from: edge.a, to: edge.b });
  }

  async function pickRobberHex(hex) {
    let victims;
    try {
      victims = (await api('/victims', { hex }, 'GET')).victims;
    } catch (problem) {
      toast(problem.message);
      return;
    }
    const submit = (victim) => {
      closeModal();
      if (ui.knight) return act('/play-card', { type: 'KNIGHT', hex, victim });
      return act('/robber', { hex, victim });
    };
    if (victims.length === 0) return submit(null);
    if (victims.length === 1) return submit(victims[0]);
    openModal('victim',
      '<h2>Steal from whom?</h2>' +
      victims.map((name) => {
        const p = player(name);
        return '<button class="action victim" data-victim="' + escapeHtml(name) + '">' +
          '<span class="swatch" style="background:' + COLOURS[p.colour] + '"></span>' +
          escapeHtml(name) + ' <small class="muted">(' + p.handSize + ' cards)</small></button>';
      }).join('') +
      '<div class="row"><button class="action ghost" data-close>Cancel</button></div>');
    $('modal-body').querySelectorAll('[data-victim]').forEach((btn) => {
      btn.addEventListener('click', () => submit(btn.dataset.victim));
    });
  }

  // ---------- side panels ----------
  function renderSide() {
    $('bank').innerHTML = RESOURCES.map((r) =>
      '<div class="bank-item" title="' + RESOURCE_NAMES[r] + '"><svg class="icon"><use href="#icon-' + r + '"/></svg>' + state.bank[r] + '</div>').join('');
    $('deck-size').textContent = state.deckSize;

    const costNames = { ROAD: 'Road', SETTLEMENT: 'Settlement', CITY: 'City', DEVELOPMENT_CARD: 'Dev card' };
    $('costs').innerHTML = Object.entries(state.costs).map(([name, cost]) =>
      '<div class="cost-row"><span>' + costNames[name] + '</span><span class="icons">' +
      Object.entries(cost).map(([r, n]) => Array(n).fill('<svg class="icon"><use href="#icon-' + r + '"/></svg>').join('')).join('') +
      '</span></div>').join('');

    // One regex pass over the escaped text, longest names first and whole words only,
    // so a short name like "o" never matches inside another name, a word, or inserted markup.
    const byName = new Map(state.players.map((p) => [escapeHtml(p.name), p]));
    const names = [...byName.keys()].sort((a, b) => b.length - a.length).map(escapeRegex);
    const namePattern = names.length ? new RegExp('(?<![\\w])(' + names.join('|') + ')(?![\\w])', 'g') : null;
    $('log').innerHTML = state.log.slice().reverse().map((entry) => {
      let text = escapeHtml(entry.text);
      if (namePattern) {
        text = text.replace(namePattern, (name) =>
          '<span class="who" style="color:' + COLOURS[byName.get(name).colour] + '">' + name + '</span>');
      }
      return '<div class="entry">' + text + '</div>';
    }).join('');
  }

  // ---------- bottom bar ----------
  function renderBottom() {
    const owner = active();
    $('hand-owner').innerHTML =
      '<div><span class="swatch" style="background:' + COLOURS[owner.colour] + '"></span>' + escapeHtml(owner.name) + '</div>' +
      '<small>' + owner.handSize + (owner.handSize === 1 ? ' card' : ' cards') + ' in hand</small>';

    $('hand').innerHTML = RESOURCES.map((r) => {
      const n = owner.hand[r];
      return '<div class="card ' + r + (n ? '' : ' empty') + '"><svg class="icon"><use href="#icon-' + r + '"/></svg>' +
        RESOURCE_NAMES[r] + (n ? '<span class="count">' + n + '</span>' : '') + '</div>';
    }).join('');

    const dev = $('devhand');
    dev.innerHTML = '';
    owner.developmentCards.forEach((card) => {
      const div = document.createElement('div');
      div.className = 'card DEV' + (card.playable ? ' playable' : '');
      div.title = card.playable ? 'Play ' + card.name : card.name + (card.type === 'VICTORY_POINT' ? ' (counts automatically)' : ' (playable next turn)');
      div.innerHTML = '<svg class="icon"><use href="#icon-' + (card.type === 'KNIGHT' ? 'KNIGHT' : 'DEV') + '"/></svg>' + card.name;
      if (card.playable) div.addEventListener('click', () => playCard(card.type));
      dev.appendChild(div);
    });

    const acting = state.phase === 'ACTIONS';
    const armed = (mode) => acting && ui.mode === mode;
    const canAfford = (cost) => RESOURCES.every((r) => (owner.hand[r] || 0) >= (cost[r] || 0));
    setButton('btn-roll', state.phase === 'ROLL', false);
    setButton('btn-road', acting && canAfford(state.costs.ROAD), armed('road'));
    setButton('btn-settlement', acting && canAfford(state.costs.SETTLEMENT), armed('settlement'));
    setButton('btn-city', acting && canAfford(state.costs.CITY), armed('city'));
    setButton('btn-buy', acting && canAfford(state.costs.DEVELOPMENT_CARD) && state.deckSize > 0, false);
    setButton('btn-end', acting, false);
    $('btn-cancel').classList.toggle('hidden', !(acting && ui.mode));
    $('btn-roll').classList.toggle('hidden', state.phase !== 'ROLL' && state.phase !== 'FINISHED');
  }

  function setButton(id, enabled, armed) {
    const btn = $(id);
    btn.disabled = !enabled;
    btn.classList.toggle('armed', !!armed);
  }

  function arm(mode) {
    if (state.phase !== 'ACTIONS') return;
    ui.mode = ui.mode === mode ? null : mode;
    ui.picked = [];
    ui.knight = false;
    render();
  }

  function playCard(type) {
    if (type === 'KNIGHT') {
      ui.mode = 'robber';
      ui.knight = true;
      ui.picked = [];
      render();
    } else if (type === 'ROAD_BUILDING') {
      ui.mode = 'roadbuilding';
      ui.knight = false;
      ui.picked = [];
      render();
    } else if (type === 'MONOPOLY') {
      resourcePicker('Monopoly', 'Every other player hands you all of one resource.', 1,
        (picked) => act('/play-card', { type: 'MONOPOLY', resource: picked }));
    } else if (type === 'YEAR_OF_PLENTY') {
      resourcePicker('Year of Plenty', 'Take any two resources from the bank.', 2,
        (picked) => act('/play-card', { type: 'YEAR_OF_PLENTY', resource: picked }));
    }
  }

  function resourcePicker(title, text, count, onDone) {
    const picked = [];
    const draw = () => {
      openModal('resource',
        '<h2>' + title + '</h2><p class="muted">' + text + '</p>' +
        '<div class="choice-grid">' + RESOURCES.map((r) =>
          '<button class="choice" data-r="' + r + '"><svg class="icon"><use href="#icon-' + r + '"/></svg>' + RESOURCE_NAMES[r] +
          (picked.filter((p) => p === r).length ? '<span class="badge">' + picked.filter((p) => p === r).length + '</span>' : '') + '</button>').join('') +
        '</div>' +
        '<div class="row"><button class="action ghost" data-close>Cancel</button>' +
        '<button class="action primary" id="pick-done" ' + (picked.length === count ? '' : 'disabled') + '>Play</button></div>');
      $('modal-body').querySelectorAll('[data-r]').forEach((btn) => btn.addEventListener('click', () => {
        if (picked.length >= count) picked.shift();
        picked.push(btn.dataset.r);
        draw();
      }));
      $('pick-done').addEventListener('click', () => { closeModal(); onDone(picked); });
    };
    draw();
  }

  // ---------- modals that the phase forces ----------
  function renderAutoModals() {
    if (state.phase === 'DISCARD') {
      const p = active();
      const key = 'discard:' + p.name + ':' + state.version;
      if (modalKey !== key) discardModal(p, key);
    } else if (state.phase === 'FINISHED') {
      const key = 'winner:' + state.version;
      if (modalKey !== key) {
        const w = player(state.winner);
        openModal(key,
          '<div class="winner"><h2>' + chip(w) + ' wins with ' + w.victoryPoints + ' points!</h2>' +
          '<div class="row" style="justify-content:center"><button class="action ghost" data-close>Look at the board</button>' +
          '<button class="action primary" id="btn-again">New game</button></div></div>');
        $('btn-again').addEventListener('click', () => act('/reset'));
      }
    }
  }

  function discardModal(p, key) {
    const chosen = Object.fromEntries(RESOURCES.map((r) => [r, 0]));
    const total = () => RESOURCES.reduce((sum, r) => sum + chosen[r], 0);
    const draw = () => {
      openModal(key,
        '<h2>' + chip(p) + ' must discard ' + p.mustDiscard + ' cards</h2>' +
        '<p class="muted">Chosen: ' + total() + ' / ' + p.mustDiscard + '</p>' +
        '<div class="choice-grid">' + RESOURCES.filter((r) => p.hand[r] > 0).map((r) =>
          '<div class="choice"><svg class="icon"><use href="#icon-' + r + '"/></svg>' + RESOURCE_NAMES[r] +
          '<small class="muted">have ' + p.hand[r] + '</small>' +
          '<div class="counter"><button data-dec="' + r + '">−</button><span>' + chosen[r] + '</span><button data-inc="' + r + '">+</button></div></div>').join('') +
        '</div>' +
        '<div class="row"><button class="action primary" id="discard-done" ' + (total() === p.mustDiscard ? '' : 'disabled') + '>Discard</button></div>');
      $('modal-body').querySelectorAll('[data-inc]').forEach((btn) => btn.addEventListener('click', () => {
        const r = btn.dataset.inc;
        if (chosen[r] < p.hand[r] && total() < p.mustDiscard) chosen[r]++;
        draw();
      }));
      $('modal-body').querySelectorAll('[data-dec]').forEach((btn) => btn.addEventListener('click', () => {
        const r = btn.dataset.dec;
        if (chosen[r] > 0) chosen[r]--;
        draw();
      }));
      $('discard-done').addEventListener('click', async () => {
        const params = { player: p.name };
        RESOURCES.forEach((r) => { if (chosen[r]) params[r] = chosen[r]; });
        if (await act('/discard', params)) modalKey = null;
      });
    };
    draw();
  }

  function openModal(key, html) {
    modalKey = key;
    $('modal-body').innerHTML = html;
    $('modal').classList.remove('hidden');
    $('modal-body').querySelectorAll('[data-close]').forEach((btn) => btn.addEventListener('click', () => {
      closeModal();
      if (state && state.phase === 'DISCARD') modalKey = 'dismissed'; // click a discard badge to reopen
    }));
  }

  function closeModal() {
    $('modal').classList.add('hidden');
    $('modal-body').innerHTML = '';
    modalKey = null;
  }

  // ---------- lobby ----------
  function renderLobby(count) {
    const fields = $('name-fields');
    const existing = [...fields.querySelectorAll('input')].map((i) => i.value);
    fields.innerHTML = '';
    for (let i = 0; i < count; i++) {
      const label = document.createElement('label');
      label.innerHTML = '<span class="swatch" style="background:' + COLOURS[i] + '"></span>' +
        '<input placeholder="' + COLOURS_NAME(i) + ' player" maxlength="16" value="' + escapeHtml(existing[i] || '') + '">';
      fields.appendChild(label);
    }
    $('btn-add-player').textContent = count === 3 ? '+ Add 4th player' : '− Remove 4th player';
  }

  function COLOURS_NAME(i) { return COLOUR_NAMES[i]; }

  async function startGame() {
    const names = [...$('name-fields').querySelectorAll('input')].map((i) => i.value.trim());
    if (names.some((n) => !n)) {
      $('lobby-error').textContent = 'Every player needs a name.';
      return;
    }
    $('lobby-error').textContent = '';
    try {
      applyState(await api('/game', { name: names, points: $('lobby-target-slider').value }));
    } catch (problem) {
      $('lobby-error').textContent = problem.message;
    }
  }

  // ---------- utilities ----------
  let toastTimer = null;
  function toast(message, info) {
    const box = $('toast');
    box.textContent = message;
    box.className = 'toast' + (info ? ' info' : '');
    clearTimeout(toastTimer);
    toastTimer = setTimeout(() => box.classList.add('hidden'), 2800);
  }

  function escapeRegex(text) {
    return text.replace(/[.*+?^${}()|[\]\\]/g, '\\$&');
  }

  function escapeHtml(text) {
    return String(text).replace(/[&<>"']/g, (c) => ({ '&': '&amp;', '<': '&lt;', '>': '&gt;', '"': '&quot;', "'": '&#39;' }[c]));
  }

  // ---------- collapsible panels ----------
  function setupCollapsible(panelId, tabId, storageKey) {
    const panel = $(panelId);
    const tab = $(tabId);
    const apply = (collapsed) => {
      panel.classList.toggle('collapsed', collapsed);
      tab.setAttribute('aria-expanded', String(!collapsed));
    };
    let collapsed = false;
    try { collapsed = localStorage.getItem(storageKey) === '1'; } catch (ignored) { /* storage blocked */ }
    apply(collapsed);
    tab.addEventListener('click', () => {
      collapsed = !panel.classList.contains('collapsed');
      apply(collapsed);
      try { localStorage.setItem(storageKey, collapsed ? '1' : '0'); } catch (ignored) { /* storage blocked */ }
    });
  }

  // ---------- wiring ----------
  setupCollapsible('costs-panel', 'costs-tab', 'catan.costsCollapsed');
  $('btn-roll').addEventListener('click', () => act('/roll'));
  $('btn-end').addEventListener('click', () => act('/end-turn'));
  $('btn-buy').addEventListener('click', () => act('/buy-card'));
  $('btn-road').addEventListener('click', () => arm('road'));
  $('btn-settlement').addEventListener('click', () => arm('settlement'));
  $('btn-city').addEventListener('click', () => arm('city'));
  $('btn-cancel').addEventListener('click', () => { ui = resetUi(); render(); });
  $('btn-start').addEventListener('click', startGame);
  $('btn-add-player').addEventListener('click', () => {
    renderLobby($('name-fields').querySelectorAll('input').length === 3 ? 4 : 3);
  });
  $('name-fields').addEventListener('keydown', (e) => { if (e.key === 'Enter') startGame(); });
  $('lobby-target-slider').addEventListener('input', (e) => { $('lobby-target-label').textContent = e.target.value; });
  $('target-slider').addEventListener('input', (e) => { $('target-label').textContent = e.target.value; });
  $('target-slider').addEventListener('change', async (e) => {
    const points = e.target.value;
    try {
      applyState(await api('/target', { points }));
      toast('First to ' + points + ' points wins', true);
    } catch (problem) {
      toast(problem.message);
      renderTarget();
    }
  });
  $('players').addEventListener('click', () => {
    if (state && state.phase === 'DISCARD') { modalKey = null; render(); }
  });
  document.addEventListener('keydown', (e) => {
    if (e.key === 'Escape' && state && state.phase === 'ACTIONS') { ui = resetUi(); render(); }
  });

  renderLobby(3);
  refresh();
  setInterval(refresh, 2500);
})();
