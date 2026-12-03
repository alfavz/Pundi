(function () {
  "use strict";

  const TOKEN = document.querySelector('meta[name="pundi-token"]')?.getAttribute("content") || "";
  const MONTHS_SHORT = ["Jan","Feb","Mar","Apr","Mei","Jun","Jul","Agu","Sep","Okt","Nov","Des"];
  const MONTHS_LONG = ["Januari","Februari","Maret","April","Mei","Juni","Juli","Agustus","September","Oktober","November","Desember"];
  const DAYS_SHORT = ["Sen","Sel","Rab","Kam","Jum","Sab","Min"];

  const TINTS = {
    SAGE:       { label: "Sage",       bg: "#DCEEE3", fg: "#1F563E" },
    TERRACOTTA: { label: "Terakota",   bg: "#F8E1D7", fg: "#9C4323" },
    WARM_SAND:  { label: "Pasir",      bg: "#F6ECCE", fg: "#7A5912" },
    SLATE_TEAL: { label: "Teal",       bg: "#D9ECEF", fg: "#1D5661" },
    CLAY_ROSE:  { label: "Mawar",      bg: "#F5DFE4", fg: "#8C334B" },
    FOREST:     { label: "Hutan",      bg: "#D5E6DC", fg: "#16402B" },
  };

  const PRESET_ICONS = [
    { key: "PIGGY",     label: "Celengan",   svg: '<path d="M19 5c-1.5 0-2.8 1.4-3 2-3.5-1.5-11-.3-11 5 0 1.8 0 3 2 4.5V20h4v-2h3v2h4v-4c1-.5 1.7-1 2-2h2v-4h-2c0-1-.5-1.5-1-2V5z"/><circle cx="16" cy="11" r="1"/>' },
    { key: "LAPTOP",    label: "Laptop",     svg: '<rect x="3" y="4" width="18" height="12" rx="2"/><line x1="2" y1="20" x2="22" y2="20"/>' },
    { key: "CAMERA",    label: "Kamera",     svg: '<path d="M23 19a2 2 0 0 1-2 2H3a2 2 0 0 1-2-2V8a2 2 0 0 1 2-2h4l2-3h6l2 3h4a2 2 0 0 1 2 2z"/><circle cx="12" cy="13" r="4"/>' },
    { key: "PLANE",     label: "Liburan",    svg: '<path d="M17.8 19.2 16 11l3.5-3.5C21 6 21.5 4 21 3c-1-.5-3 0-4.5 1.5L13 8 4.8 6.2c-.5-.1-.9.2-1.1.7l-.5 1.1 5.2 3.3-3.2 3.2-2.2-.4-.9.9 2.6 1.8 1.8 2.6.9-.9-.4-2.2 3.2-3.2 3.3 5.2 1.1-.5c.5-.2.8-.6.7-1.1z"/>' },
    { key: "BIKE",      label: "Kendaraan",  svg: '<circle cx="5.5" cy="17.5" r="3.5"/><circle cx="18.5" cy="17.5" r="3.5"/><path d="M15 6a1 1 0 1 0 0-2 1 1 0 0 0 0 2zm-3 11.5V14l-3-3 4-3 2 3h2"/>' },
    { key: "EDUCATION", label: "Pendidikan", svg: '<path d="M22 10v6M2 10l10-5 10 5-10 5z"/><path d="M6 12v5c3 3 9 3 12 0v-5"/>' },
    { key: "MEDICAL",   label: "Darurat",    svg: '<path d="M19 14c1.49-1.46 3-3.21 3-5.5A5.5 5.5 0 0 0 16.5 3c-1.76 0-3 .5-4.5 2-1.5-1.5-2.74-2-4.5-2A5.5 5.5 0 0 0 2 8.5c0 2.3 1.5 4.05 3 5.5l7 7Z"/>' },
    { key: "HOME",      label: "Rumah",      svg: '<path d="M3 9l9-7 9 7v11a2 2 0 0 1-2 2H5a2 2 0 0 1-2-2z"/><polyline points="9 22 9 12 15 12 15 22"/>' },
    { key: "GIFT",      label: "Hadiah",     svg: '<polyline points="20 12 20 22 4 22 4 12"/><rect x="2" y="7" width="20" height="5"/><line x1="12" y1="22" x2="12" y2="7"/><path d="M12 7H7.5a2.5 2.5 0 0 1 0-5C11 2 12 7 12 7z"/><path d="M12 7h4.5a2.5 2.5 0 0 0 0-5C13 2 12 7 12 7z"/>' },
    { key: "SHOPPING",  label: "Belanja",    svg: '<circle cx="9" cy="21" r="1"/><circle cx="20" cy="21" r="1"/><path d="M1 1h4l2.68 13.39a2 2 0 0 0 2 1.61h9.72a2 2 0 0 0 2-1.61L23 6H6"/>' },
  ];

  const UI_ICONS = {
    HOME: '<svg viewBox="0 0 24 24" width="18" height="18" fill="none" stroke="currentColor" stroke-width="2"><path d="M3 9l9-7 9 7v11a2 2 0 0 1-2 2H5a2 2 0 0 1-2-2z"/><polyline points="9 22 9 12 15 12 15 22"/></svg>',
    CALENDAR: '<svg viewBox="0 0 24 24" width="18" height="18" fill="none" stroke="currentColor" stroke-width="2"><rect x="3" y="4" width="18" height="18" rx="2"/><line x1="16" y1="2" x2="16" y2="6"/><line x1="8" y1="2" x2="8" y2="6"/><line x1="3" y1="10" x2="21" y2="10"/></svg>',
    BELL: '<svg viewBox="0 0 24 24" width="18" height="18" fill="none" stroke="currentColor" stroke-width="2"><path d="M18 8A6 6 0 0 0 6 8c0 7-3 9-3 9h18s-3-2-3-9"/><path d="M13.73 21a2 2 0 0 1-3.46 0"/></svg>',
    SETTINGS: '<svg viewBox="0 0 24 24" width="18" height="18" fill="none" stroke="currentColor" stroke-width="2"><circle cx="12" cy="12" r="3"/><path d="M19.4 15a1.65 1.65 0 0 0 .33 1.82l.06.06a2 2 0 0 1 0 2.83 2 2 0 0 1-2.83 0l-.06-.06a1.65 1.65 0 0 0-1.82-.33 1.65 1.65 0 0 0-1 1.51V21a2 2 0 0 1-4 0v-.09A1.65 1.65 0 0 0 9 19.4a1.65 1.65 0 0 0-1.82.33l-.06.06a2 2 0 0 1-2.83 0 2 2 0 0 1 0-2.83l.06-.06a1.65 1.65 0 0 0 .33-1.82 1.65 1.65 0 0 0-1.51-1H3a2 2 0 0 1 0-4h.09A1.65 1.65 0 0 0 4.6 9a1.65 1.65 0 0 0-.33-1.82l-.06-.06a2 2 0 0 1 2.83-2.83l.06.06a1.65 1.65 0 0 0 1.82.33H9a1.65 1.65 0 0 0 1-1.51V3a2 2 0 0 1 4 0v.09a1.65 1.65 0 0 0 1 1.51 1.65 1.65 0 0 0 1.82-.33l.06-.06a2 2 0 0 1 2.83 2.83l-.06.06a1.65 1.65 0 0 0-.33 1.82V9a1.65 1.65 0 0 0 1.51 1H21a2 2 0 0 1 0 4h-.09a1.65 1.65 0 0 0-1.51 1z"/></svg>',
  };

  let appState = null;
  let route = "home";
  let homeTab = "ACTIVE"; // ACTIVE | COMPLETED
  let selectedGoalId = null;
  let calYear = new Date().getFullYear();
  let calMonth = new Date().getMonth(); // 0-11
  let selectedEpochDay = null;
  let pollTimer = null;

  function esc(str) {
    return String(str ?? "").replace(/[&<>"']/g, (m) => ({ "&": "&amp;", "<": "&lt;", ">": "&gt;", '"': "&quot;", "'": "&#39;" }[m]));
  }

  function formatRupiah(amount) {
    const n = Math.trunc(Number(amount) || 0);
    const neg = n < 0;
    const digits = String(Math.abs(n)).replace(/\B(?=(\d{3})+(?!\d))/g, ".");
    return (neg ? "-Rp" : "Rp") + digits;
  }

  function digitsOnly(str) {
    return String(str || "").replace(/\D/g, "").slice(0, 12);
  }

  function formatMaskedDigits(digits) {
    if (!digits) return "";
    const clean = digits.replace(/^0+/, "") || "0";
    return clean === "0" ? "" : clean.replace(/\B(?=(\d{3})+(?!\d))/g, ".");
  }

  function attachRupiahMask(input, initialAmount) {
    if (initialAmount > 0) {
      input.value = formatMaskedDigits(String(initialAmount));
    }
    input.addEventListener("input", () => {
      const oldVal = input.value;
      const selStart = input.selectionStart ?? oldVal.length;
      let digitsBeforeCursor = 0;
      for (let i = 0; i < selStart; i++) {
        if (/\d/.test(oldVal[i])) digitsBeforeCursor++;
      }
      const rawDigits = digitsOnly(oldVal);
      const formatted = formatMaskedDigits(rawDigits);
      input.value = formatted;

      let seen = 0;
      let nextPos = formatted.length;
      if (digitsBeforeCursor === 0) {
        nextPos = 0;
      } else {
        for (let i = 0; i < formatted.length; i++) {
          if (/\d/.test(formatted[i])) {
            seen++;
            if (seen === digitsBeforeCursor) {
              nextPos = i + 1;
              break;
            }
          }
        }
      }
      input.setSelectionRange(nextPos, nextPos);
    });
  }

  function parseMaskedAmount(input) {
    const d = digitsOnly(input.value);
    return d ? parseInt(d, 10) : 0;
  }

  function epochDayToISO(epochDay) {
    const d = new Date(epochDay * 86400000);
    return d.toISOString().slice(0, 10);
  }

  function isoToEpochDay(iso) {
    const [y, m, d] = iso.split("-").map(Number);
    return Math.floor(Date.UTC(y, m - 1, d) / 86400000);
  }

  function formatEpochShort(epochDay) {
    const d = new Date(epochDay * 86400000);
    return `${d.getUTCDate()} ${MONTHS_SHORT[d.getUTCMonth()]} ${d.getUTCFullYear()}`;
  }

  function iconSvg(key, size = 24) {
    const found = PRESET_ICONS.find((p) => p.key === key) || PRESET_ICONS[0];
    return `<svg viewBox="0 0 24 24" width="${size}" height="${size}" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round">${found.svg}</svg>`;
  }

  function renderAvatar(goal, size = 52) {
    const tint = TINTS[goal.presetTint] || TINTS.SAGE;
    if (goal.imageHash) {
      return `<div class="goal-avatar" style="width:${size}px;height:${size}px;background:${tint.bg};color:${tint.fg}">
        <img src="/api/images/${esc(goal.imageHash)}.jpg" alt="${esc(goal.name)}" onerror="this.remove()" />
      </div>`;
    }
    return `<div class="goal-avatar" style="width:${size}px;height:${size}px;background:${tint.bg};color:${tint.fg}">${iconSvg(goal.presetIcon, Math.round(size * 0.46))}</div>`;
  }

  function toast(msg, isError = false) {
    const root = document.getElementById("toast-root");
    const el = document.createElement("div");
    el.className = "toast" + (isError ? " error" : "");
    el.textContent = msg;
    root.appendChild(el);
    setTimeout(() => el.remove(), 3500);
  }

  async function api(path, options = {}) {
    const headers = { "X-Pundi-Token": TOKEN, ...(options.headers || {}) };
    if (options.body && typeof options.body === "object" && !(options.body instanceof ArrayBuffer)) {
      headers["Content-Type"] = "application/json";
      options.body = JSON.stringify(options.body);
    }
    const res = await fetch(path, { ...options, headers });
    const data = await res.json().catch(() => ({}));
    if (!res.ok) {
      throw new Error(data.error || `Request failed (${res.status})`);
    }
    return data;
  }

  function applyState(nextState) {
    appState = nextState;
    document.documentElement.setAttribute("data-theme", appState.settings.themeMode || "SYSTEM");
    if (selectedEpochDay === null) {
      selectedEpochDay = appState.todayEpochDay;
    }
    updateSidebarSync();
    syncPolling();
    render();
  }

  function updateSidebarSync() {
    const pill = document.getElementById("sidebar-sync-pill");
    const txt = document.getElementById("sidebar-sync-text");
    if (!pill || !txt || !appState) return;
    const s = appState.settings;
    const st = appState.syncStatus || {};
    pill.className = "sync-pill";
    if (st.isSyncing) {
      pill.classList.add("syncing");
      txt.textContent = "Menyinkronkan...";
    } else if (st.isError) {
      pill.classList.add("error");
      txt.textContent = "Sinkronisasi gagal";
    } else if (s.driveConnected) {
      pill.classList.add("connected");
      txt.textContent = s.isDirty ? "Ada perubahan lokal" : "Drive terhubung";
    } else {
      txt.textContent = "Hubungkan Google Drive";
    }
  }

  function syncPolling() {
    const syncing = Boolean(appState?.syncStatus?.isSyncing);
    if (syncing && !pollTimer) {
      pollTimer = setInterval(async () => {
        try {
          const next = await api("/api/state");
          const wasSyncing = appState?.syncStatus?.isSyncing;
          applyState(next);
          if (wasSyncing && !next.syncStatus?.isSyncing && next.syncStatus?.message) {
            toast(next.syncStatus.message, next.syncStatus.isError);
          }
        } catch (_) {}
      }, 1200);
    } else if (!syncing && pollTimer) {
      clearInterval(pollTimer);
      pollTimer = null;
    }
  }

  async function refreshState() {
    applyState(await api("/api/state"));
  }

  function computeGamification(goals, transactions, todayEpochDay) {
    const activeDeposits = (transactions || []).filter((t) => t.type === "DEPOSIT" && !t.deletedAt);
    const depositDaySet = new Set(activeDeposits.map((t) => t.dateEpochDay));
    let streakDays = 0;
    let cursor = depositDaySet.has(todayEpochDay)
      ? todayEpochDay
      : (depositDaySet.has(todayEpochDay - 1) ? todayEpochDay - 1 : null);
    while (cursor !== null && depositDaySet.has(cursor)) {
      streakDays++;
      cursor--;
    }

    const activeGoals = goals || [];
    const completedCount = activeGoals.filter((g) => g.goal.isArchivedCompleted).length;
    const depositCount = activeDeposits.length;
    const xp = depositCount * 25 + completedCount * 100 + streakDays * 15;

    let level = 1, levelTitle = "Penabung Pemula", levelMin = 0, nextLevelXp = 100;
    if (xp >= 1000) { level = 5; levelTitle = "Master Pundi"; levelMin = 1000; nextLevelXp = 1500; }
    else if (xp >= 600) { level = 4; levelTitle = "Ahli Celengan"; levelMin = 600; nextLevelXp = 1000; }
    else if (xp >= 300) { level = 3; levelTitle = "Penabung Disiplin"; levelMin = 300; nextLevelXp = 600; }
    else if (xp >= 100) { level = 2; levelTitle = "Penabung Rutin"; levelMin = 100; nextLevelXp = 300; }

    const levelProgress = Math.max(0, Math.min(100, Math.round(((xp - levelMin) * 100) / (nextLevelXp - levelMin))));
    const badges = [
      { id: "first", title: "Setoran Pertama", unlocked: depositCount >= 1 },
      { id: "streak3", title: "3 Hari Beruntun", unlocked: streakDays >= 3 },
      { id: "half", title: "Separuh Jalan", unlocked: activeGoals.some((g) => g.progressPercent >= 50) },
      { id: "done", title: "Target Tercapai", unlocked: completedCount >= 1 },
      { id: "collector", title: "Kolektor Aktif", unlocked: activeGoals.length >= 3 || depositCount >= 5 },
    ];
    return { streakDays, xp, level, levelTitle, nextLevelXp, levelProgress, depositCount, badges };
  }

  function renderGoalCover(goal, percent) {
    const tint = TINTS[goal.presetTint] || TINTS.SAGE;
    if (goal.imageHash) {
      return `<div class="goal-cover" style="background:${tint.bg};color:${tint.fg}">
        <img src="/api/images/${esc(goal.imageHash)}.jpg" alt="${esc(goal.name)}" onerror="this.remove()" />
        <span class="goal-cover-badge">${percent}%</span>
      </div>`;
    }
    return `<div class="goal-cover" style="background:${tint.bg};color:${tint.fg}">
      ${iconSvg(goal.presetIcon, 42)}
      <span class="goal-cover-badge">${percent}%</span>
    </div>`;
  }

  function render() {
    if (!appState) return;
    document.querySelectorAll(".nav-item").forEach((b) => {
      b.classList.toggle("active", b.dataset.route === route || (route === "detail" && b.dataset.route === "home"));
    });
    const root = document.getElementById("view-root");
    root.classList.remove("view-animate");
    void root.offsetWidth;
    root.classList.add("view-animate");
    if (route === "home") renderHome(root);
    else if (route === "detail") renderDetail(root);
    else if (route === "calendar") renderCalendar(root);
    else if (route === "reminders") renderReminders(root);
    else if (route === "settings") renderSettings(root);
  }

  function renderHome(root) {
    const goals = appState.goals || [];
    const txs = appState.transactions || [];
    const rems = (appState.reminders || []).filter((r) => r.isEnabled);
    const activeGoals = goals.filter((g) => !g.goal.isArchivedCompleted);
    const completedGoals = goals.filter((g) => g.goal.isArchivedCompleted);
    const totalCollected = goals.reduce((acc, g) => acc + g.collectedAmount, 0);
    const totalTarget = goals.reduce((acc, g) => acc + g.goal.targetAmount, 0);
    const overallPct = totalTarget > 0 ? Math.min(100, Math.round((totalCollected * 100) / totalTarget)) : 0;
    const gami = computeGamification(goals, txs, appState.todayEpochDay);
    const unlockedCount = gami.badges.filter((b) => b.unlocked).length;
    const shown = homeTab === "COMPLETED" ? completedGoals : activeGoals;
    const goalNames = Object.fromEntries(goals.map((g) => [g.goal.id, g.goal.name]));
    const recentTxs = txs.slice(0, 5);

    root.innerHTML = `
      <div class="page-header">
        <div>
          <h1 class="page-title">Celengan Saya</h1>
          <p class="page-subtitle">Pantau tabungan, progres target, dan kebiasaan menabung.</p>
        </div>
        <button class="btn btn-primary" id="btn-add-goal">+ Tambah Celengan</button>
      </div>

      <div class="kpi-row">
        <div class="kpi-card primary">
          <div class="kpi-label">Total Terkumpul</div>
          <div class="kpi-value">${formatRupiah(totalCollected)}</div>
          <div class="progress-track" style="background:rgba(255,255,255,0.22);height:6px">
            <div class="progress-fill" style="width:${overallPct}%;background:#E9C46A"></div>
          </div>
          <div class="kpi-sub">${overallPct}% dari ${formatRupiah(totalTarget)}</div>
        </div>

        <div class="kpi-card">
          <div class="kpi-label">Ringkasan Target</div>
          <div class="kpi-value">${activeGoals.length} Aktif &middot; ${completedGoals.length} Lunas</div>
          <div class="kpi-sub">${txs.length} total transaksi tercatat</div>
        </div>

        <div class="kpi-card gold">
          <div class="kpi-label">Level &amp; Streak Menabung</div>
          <div class="kpi-value">Lv.${gami.level} &middot; ${gami.streakDays} Hari</div>
          <div class="progress-track" style="background:rgba(181,137,45,0.22);height:6px">
            <div class="progress-fill" style="width:${gami.levelProgress}%;background:var(--gold)"></div>
          </div>
          <div class="kpi-sub">${esc(gami.levelTitle)} &middot; ${gami.xp} XP</div>
        </div>
      </div>

      <div class="home-split">
        <div class="home-left">
          <div class="toolbar">
            <div class="segmented">
              <button class="seg-btn ${homeTab === "ACTIVE" ? "active" : ""}" data-tab="ACTIVE">Berlangsung (${activeGoals.length})</button>
              <button class="seg-btn ${homeTab === "COMPLETED" ? "active" : ""}" data-tab="COMPLETED">Tercapai (${completedGoals.length})</button>
            </div>
            <div class="filter-selects">
              <select id="sort-field">
                <option value="CREATED_AT" ${appState.settings.sortField === "CREATED_AT" ? "selected" : ""}>Tanggal Dibuat</option>
                <option value="NAME" ${appState.settings.sortField === "NAME" ? "selected" : ""}>Nama Celengan</option>
                <option value="TARGET" ${appState.settings.sortField === "TARGET" ? "selected" : ""}>Target Dana</option>
                <option value="PLAN_AMOUNT" ${appState.settings.sortField === "PLAN_AMOUNT" ? "selected" : ""}>Nominal Pengisian</option>
                <option value="COLLECTED" ${appState.settings.sortField === "COLLECTED" ? "selected" : ""}>Dana Terkumpul</option>
              </select>
              <select id="sort-dir">
                <option value="DESC" ${appState.settings.sortDirection === "DESC" ? "selected" : ""}>Terbesar / Terbaru</option>
                <option value="ASC" ${appState.settings.sortDirection === "ASC" ? "selected" : ""}>Terkecil / Terlama</option>
              </select>
            </div>
          </div>

          ${shown.length === 0 ? `
            <div class="empty-state">
              <strong>${homeTab === "COMPLETED" ? "Belum ada celengan yang tercapai." : "Belum ada celengan berlangsung."}</strong>
              <p style="margin:6px 0 14px">${homeTab === "COMPLETED" ? "Terus menabung untuk menuntaskan targetmu." : "Mulai buat celengan pertama untuk mencatat tabunganmu."}</p>
              ${homeTab === "ACTIVE" ? '<button class="btn btn-tonal" id="btn-empty-add">+ Buat Celengan Pertama</button>' : ""}
            </div>
          ` : `
            <div class="goals-grid">
              ${shown.map((item) => `
                <div class="card goal-card" data-goal-id="${esc(item.goal.id)}">
                  ${renderGoalCover(item.goal, item.progressPercent)}
                  <div style="min-width:0">
                    <div class="goal-name">${esc(item.goal.name)}</div>
                    <div class="goal-sub">${formatRupiah(item.goal.planAmount)} / ${freqLabel(item.goal.planFrequency)}</div>
                  </div>
                  <div class="progress-track"><div class="progress-fill" style="width:${item.progressPercent}%"></div></div>
                  <div class="goal-amounts">
                    <span class="goal-collected">${formatRupiah(item.collectedAmount)}</span>
                    <span style="color:var(--text-muted)">dari ${formatRupiah(item.goal.targetAmount)}</span>
                  </div>
                  <div class="goal-footer" style="align-items:center">
                    <span>${esc(item.estimatedLabel)}</span>
                    ${!item.goal.isArchivedCompleted
                      ? `<button type="button" class="btn btn-tonal btn-sm" data-quick-deposit="${esc(item.goal.id)}">+ Setor</button>`
                      : `<span>${item.transactionCount} transaksi</span>`}
                  </div>
                </div>
              `).join("")}
            </div>
          `}
        </div>

        <aside class="side-panel">
          <div class="card">
            <h3 class="panel-title"><span>Lencana Pencapaian</span><span style="color:var(--gold);font-size:12px">${unlockedCount}/${gami.badges.length}</span></h3>
            <div class="badge-grid">
              ${gami.badges.map((b) => `<span class="badge-chip ${b.unlocked ? "unlocked" : ""}">${esc(b.title)}</span>`).join("")}
            </div>
          </div>

          <div class="card">
            <h3 class="panel-title"><span>Aktivitas Terbaru</span><span style="font-size:12px;color:var(--text-muted)">${txs.length} total</span></h3>
            ${recentTxs.length === 0 ? `<p style="margin:0;font-size:12.5px;color:var(--text-muted)">Belum ada transaksi tercatat.</p>` : `
              <div style="display:flex;flex-direction:column;gap:7px">
                ${recentTxs.map((t) => `
                  <div class="mini-item clickable" data-open-goal="${esc(t.goalId)}">
                    <div style="min-width:0">
                      <div style="font-weight:600;white-space:nowrap;overflow:hidden;text-overflow:ellipsis">${esc(goalNames[t.goalId] || "Celengan")}</div>
                      <div style="font-size:11px;color:var(--text-muted)">${formatEpochShort(t.dateEpochDay)}</div>
                    </div>
                    <strong class="tx-amount ${t.type}">${t.type === "DEPOSIT" ? "+" : "-"}${formatRupiah(t.amount)}</strong>
                  </div>
                `).join("")}
              </div>
            `}
          </div>

          <div class="card">
            <h3 class="panel-title"><span>Pengingat Aktif</span><button type="button" class="btn btn-outline btn-sm" id="btn-go-rem">Atur</button></h3>
            ${rems.length === 0 ? `<p style="margin:0;font-size:12.5px;color:var(--text-muted)">Belum ada pengingat aktif.</p>` : `
              <div style="display:flex;flex-direction:column;gap:7px">
                ${rems.slice(0, 3).map((r) => `
                  <div class="mini-item">
                    <span>${esc(r.title)}</span>
                    <strong>${String(r.hour).padStart(2, "0")}:${String(r.minute).padStart(2, "0")}</strong>
                  </div>
                `).join("")}
              </div>
            `}
          </div>
        </aside>
      </div>
    `;

    root.querySelector("#btn-add-goal").onclick = () => openGoalModal(null);
    const emptyBtn = root.querySelector("#btn-empty-add");
    if (emptyBtn) emptyBtn.onclick = () => openGoalModal(null);
    const remGo = root.querySelector("#btn-go-rem");
    if (remGo) remGo.onclick = () => { route = "reminders"; render(); };

    root.querySelectorAll(".seg-btn").forEach((btn) => {
      btn.onclick = () => { homeTab = btn.dataset.tab; render(); };
    });

    const updateSort = async () => {
      const sortField = root.querySelector("#sort-field").value;
      const sortDirection = root.querySelector("#sort-dir").value;
      applyState(await api("/api/preferences", { method: "POST", body: { sortField, sortDirection } }));
    };
    root.querySelector("#sort-field").onchange = updateSort;
    root.querySelector("#sort-dir").onchange = updateSort;

    root.querySelectorAll("[data-quick-deposit]").forEach((btn) => {
      btn.onclick = (e) => {
        e.stopPropagation();
        const found = goals.find((g) => g.goal.id === btn.dataset.quickDeposit);
        if (found) openTxModal(found.goal, "DEPOSIT", null);
      };
    });

    root.querySelectorAll("[data-open-goal]").forEach((row) => {
      row.onclick = () => {
        selectedGoalId = row.dataset.openGoal;
        route = "detail";
        render();
      };
    });

    root.querySelectorAll(".goal-card").forEach((card) => {
      card.onclick = () => {
        selectedGoalId = card.dataset.goalId;
        route = "detail";
        render();
      };
    });
  }

  function freqLabel(freq) {
    if (freq === "WEEKLY") return "Minggu";
    if (freq === "MONTHLY") return "Bulan";
    return "Hari";
  }

  function renderDetail(root) {
    const item = (appState.goals || []).find((g) => g.goal.id === selectedGoalId);
    if (!item) {
      route = "home";
      render();
      return;
    }
    const g = item.goal;
    const txs = (appState.transactions || []).filter((t) => t.goalId === g.id);

    root.innerHTML = `
      <div class="page-header">
        <div style="display:flex;align-items:center;gap:10px">
          <button class="btn btn-outline btn-sm" id="btn-back">← Kembali</button>
          <h1 class="page-title">${esc(g.name)}</h1>
        </div>
        <div style="display:flex;gap:8px;flex-wrap:wrap">
          <button class="btn btn-outline btn-sm" id="btn-edit-goal">Edit</button>
          <button class="btn btn-outline btn-sm" id="btn-toggle-done">${g.isArchivedCompleted ? "Aktifkan Lagi" : "Tandai Tercapai"}</button>
          <button class="btn btn-outline btn-sm" id="btn-export-goal-pdf">Ekspor PDF</button>
          <button class="btn btn-danger btn-sm" id="btn-delete-goal">Hapus</button>
        </div>
      </div>

      <div class="card" style="display:flex;flex-direction:column;gap:14px">
        <div style="display:flex;align-items:center;gap:14px;flex-wrap:wrap">
          ${renderAvatar(g, 72)}
          <div style="flex:1;min-width:200px">
            <div style="font-size:24px;font-weight:800;color:var(--sage)">${formatRupiah(item.collectedAmount)}</div>
            <div style="color:var(--text-muted);font-size:13px">Target: ${formatRupiah(g.targetAmount)} • Kurang ${formatRupiah(item.remainingAmount)}</div>
          </div>
          <div style="text-align:right">
            <div style="font-size:22px;font-weight:800">${item.progressPercent}%</div>
            <div style="font-size:12px;color:var(--text-muted)">${esc(item.estimatedLabel)}</div>
          </div>
        </div>
        <div class="progress-track"><div class="progress-fill" style="width:${item.progressPercent}%"></div></div>
        <div style="display:flex;justify-content:space-between;flex-wrap:wrap;gap:10px;align-items:center">
          <div style="font-size:13px;color:var(--text-muted)">
            Rencana: <strong>${formatRupiah(g.planAmount)} / ${freqLabel(g.planFrequency)}</strong>
            ${item.estimatedCompletionEpochDay ? ` • Estimasi selesai: <strong>${formatEpochShort(item.estimatedCompletionEpochDay)}</strong>` : ""}
          </div>
          <div style="display:flex;gap:8px">
            <button class="btn btn-primary" id="btn-deposit">+ Nabung</button>
            <button class="btn btn-tonal" id="btn-withdraw">- Tarik</button>
          </div>
        </div>
      </div>

      <div class="card">
        <h3 style="margin:0 0 12px;font-size:15.5px">Riwayat Transaksi (${txs.length})</h3>
        ${txs.length === 0 ? `<p style="color:var(--text-muted);margin:0">Belum ada setoran atau penarikan pada celengan ini.</p>` : `
          <div class="tx-list">
            ${txs.map((t) => `
              <div class="tx-row">
                <div>
                  <div style="font-weight:600">${t.type === "DEPOSIT" ? "Setoran" : "Penarikan"}${t.note ? " — " + esc(t.note) : ""}</div>
                  <div style="font-size:12px;color:var(--text-muted)">${formatEpochShort(t.dateEpochDay)}</div>
                </div>
                <div style="display:flex;align-items:center;gap:10px">
                  <span class="tx-amount ${t.type}">${t.type === "DEPOSIT" ? "+" : "-"}${formatRupiah(t.amount)}</span>
                  <button class="btn btn-outline btn-sm" data-edit-tx="${esc(t.id)}">Edit</button>
                  <button class="btn btn-danger btn-sm" data-del-tx="${esc(t.id)}">Hapus</button>
                </div>
              </div>
            `).join("")}
          </div>
        `}
      </div>
    `;

    root.querySelector("#btn-back").onclick = () => { route = "home"; render(); };
    root.querySelector("#btn-edit-goal").onclick = () => openGoalModal(g);
    root.querySelector("#btn-deposit").onclick = () => openTxModal(g, "DEPOSIT", null);
    root.querySelector("#btn-withdraw").onclick = () => openTxModal(g, "WITHDRAWAL", null);
    root.querySelector("#btn-export-goal-pdf").onclick = () => {
      window.location.href = `/api/export/pdf?goalId=${encodeURIComponent(g.id)}&token=${encodeURIComponent(TOKEN)}`;
    };
    root.querySelector("#btn-toggle-done").onclick = async () => {
      try {
        applyState(await api(`/api/goals/${encodeURIComponent(g.id)}/complete`, { method: "POST", body: { completed: !g.isArchivedCompleted } }));
      } catch (e) { toast(e.message, true); }
    };
    root.querySelector("#btn-delete-goal").onclick = async () => {
      if (!(await confirmDialog("Hapus Celengan", `Hapus celengan "${g.name}" beserta seluruh riwayat transaksinya?`, "Hapus"))) return;
      try {
        applyState(await api(`/api/goals/${encodeURIComponent(g.id)}`, { method: "DELETE" }));
        route = "home";
        toast("Celengan dihapus");
      } catch (e) { toast(e.message, true); }
    };
    root.querySelectorAll("[data-edit-tx]").forEach((btn) => {
      btn.onclick = () => {
        const tx = txs.find((x) => x.id === btn.dataset.editTx);
        if (tx) openTxModal(g, tx.type, tx);
      };
    });
    root.querySelectorAll("[data-del-tx]").forEach((btn) => {
      btn.onclick = async () => {
        if (!(await confirmDialog("Hapus Transaksi", "Hapus transaksi ini dari riwayat celengan?", "Hapus"))) return;
        try {
          applyState(await api(`/api/transactions/${encodeURIComponent(btn.dataset.delTx)}`, { method: "DELETE" }));
          toast("Transaksi dihapus");
        } catch (e) { toast(e.message, true); }
      };
    });
  }

  function renderCalendar(root) {
    const txs = appState.transactions || [];
    const goalsMap = Object.fromEntries((appState.goals || []).map((g) => [g.goal.id, g.goal.name]));

    const netByDay = {};
    txs.forEach((t) => {
      const sign = t.type === "DEPOSIT" ? 1 : -1;
      netByDay[t.dateEpochDay] = (netByDay[t.dateEpochDay] || 0) + sign * t.amount;
    });

    const firstDay = new Date(Date.UTC(calYear, calMonth, 1));
    const daysInMonth = new Date(Date.UTC(calYear, calMonth + 1, 0)).getUTCDate();
    const startOffset = (firstDay.getUTCDay() + 6) % 7; // Monday=0

    const cells = [];
    for (let i = 0; i < startOffset; i++) cells.push(`<div class="cal-cell empty"></div>`);
    for (let day = 1; day <= daysInMonth; day++) {
      const ed = Math.floor(Date.UTC(calYear, calMonth, day) / 86400000);
      const net = netByDay[ed] || 0;
      const cls = ["cal-cell"];
      if (ed === selectedEpochDay) cls.push("selected");
      if (ed === appState.todayEpochDay) cls.push("today");
      cells.push(`
        <div class="${cls.join(" ")}" data-day="${ed}">
          <span class="cal-day">${day}</span>
          ${net !== 0 ? `<div class="cal-dots"><span class="${net > 0 ? "dot-in" : "dot-out"}">${net > 0 ? "+" : ""}${formatRupiah(net)}</span></div>` : ""}
        </div>
      `);
    }

    const dayTxs = txs.filter((t) => t.dateEpochDay === selectedEpochDay);
    const dayNet = dayTxs.reduce((acc, t) => acc + (t.type === "DEPOSIT" ? t.amount : -t.amount), 0);

    root.innerHTML = `
      <div class="page-header">
        <div>
          <h1 class="page-title">Kalender Tabungan</h1>
          <p class="page-subtitle">Pantau aktivitas setor dan tarik per tanggal.</p>
        </div>
        <div style="display:flex;align-items:center;gap:8px">
          <button class="btn btn-outline btn-sm" id="cal-prev">←</button>
          <strong style="min-width:140px;text-align:center">${MONTHS_LONG[calMonth]} ${calYear}</strong>
          <button class="btn btn-outline btn-sm" id="cal-next">→</button>
        </div>
      </div>

      <div class="card">
        <div class="calendar-grid">
          ${DAYS_SHORT.map((d) => `<div class="cal-head">${d}</div>`).join("")}
          ${cells.join("")}
        </div>
      </div>

      <div class="card">
        <div class="settings-row" style="margin-bottom:10px">
          <strong>${formatEpochShort(selectedEpochDay)}</strong>
          <span style="font-weight:700;color:${dayNet >= 0 ? "var(--sage)" : "var(--terracotta)"}">
            Bersih: ${dayNet >= 0 ? "+" : ""}${formatRupiah(dayNet)}
          </span>
        </div>
        ${dayTxs.length === 0 ? `<p style="color:var(--text-muted);margin:0">Tidak ada transaksi pada tanggal ini.</p>` : `
          <div class="tx-list">
            ${dayTxs.map((t) => `
              <div class="tx-row">
                <div>
                  <div style="font-weight:600">${esc(goalsMap[t.goalId] || "Celengan")}</div>
                  <div style="font-size:12px;color:var(--text-muted)">${t.type === "DEPOSIT" ? "Setoran" : "Penarikan"}${t.note ? " • " + esc(t.note) : ""}</div>
                </div>
                <span class="tx-amount ${t.type}">${t.type === "DEPOSIT" ? "+" : "-"}${formatRupiah(t.amount)}</span>
              </div>
            `).join("")}
          </div>
        `}
      </div>
    `;

    root.querySelector("#cal-prev").onclick = () => {
      if (calMonth === 0) { calMonth = 11; calYear--; } else calMonth--;
      render();
    };
    root.querySelector("#cal-next").onclick = () => {
      if (calMonth === 11) { calMonth = 0; calYear++; } else calMonth++;
      render();
    };
    root.querySelectorAll(".cal-cell[data-day]").forEach((el) => {
      el.onclick = () => { selectedEpochDay = Number(el.dataset.day); render(); };
    });
  }

  function renderReminders(root) {
    const rems = appState.reminders || [];
    const goalsMap = Object.fromEntries((appState.goals || []).map((g) => [g.goal.id, g.goal.name]));

    root.innerHTML = `
      <div class="page-header">
        <div>
          <h1 class="page-title">Pengingat Menabung</h1>
          <p class="page-subtitle">Jadwal pengingat ini ikut disinkronkan ke aplikasi Android Pundi.</p>
        </div>
        <button class="btn btn-primary" id="btn-add-rem">+ Tambah Pengingat</button>
      </div>

      ${rems.length === 0 ? `
        <div class="empty-state">
          <strong>Belum ada pengingat.</strong>
          <p style="margin:6px 0 0">Buat pengingat harian atau mingguan agar tabungan konsisten.</p>
        </div>
      ` : `
        <div class="rem-list">
          ${rems.map((r) => {
            const hh = String(r.hour).padStart(2, "0");
            const mm = String(r.minute).padStart(2, "0");
            const daysText = !r.repeatDays || r.repeatDays.length === 0 ? "Setiap hari" : r.repeatDays.map((d) => DAYS_SHORT[d - 1]).join(", ");
            const goalName = r.goalId ? (goalsMap[r.goalId] || "Celengan") : "Umum";
            return `
              <div class="card settings-row">
                <div>
                  <div style="font-size:20px;font-weight:800">${hh}:${mm}</div>
                  <div style="font-weight:600">${esc(r.title)} <span style="color:var(--text-muted);font-weight:400">• ${esc(goalName)}</span></div>
                  <div style="font-size:12px;color:var(--text-muted)">${esc(daysText)}${r.message ? " — " + esc(r.message) : ""}</div>
                </div>
                <div style="display:flex;align-items:center;gap:10px">
                  <label class="switch">
                    <input type="checkbox" ${r.isEnabled ? "checked" : ""} data-toggle-rem="${esc(r.id)}" />
                    <span class="slider"></span>
                  </label>
                  <button class="btn btn-outline btn-sm" data-edit-rem="${esc(r.id)}">Edit</button>
                  <button class="btn btn-danger btn-sm" data-del-rem="${esc(r.id)}">Hapus</button>
                </div>
              </div>
            `;
          }).join("")}
        </div>
      `}
    `;

    root.querySelector("#btn-add-rem").onclick = () => openReminderModal(null);
    root.querySelectorAll("[data-toggle-rem]").forEach((cb) => {
      cb.onchange = async () => {
        try {
          applyState(await api(`/api/reminders/${encodeURIComponent(cb.dataset.toggleRem)}/toggle`, { method: "POST", body: { isEnabled: cb.checked } }));
        } catch (e) { toast(e.message, true); }
      };
    });
    root.querySelectorAll("[data-edit-rem]").forEach((btn) => {
      btn.onclick = () => {
        const rem = rems.find((r) => r.id === btn.dataset.editRem);
        if (rem) openReminderModal(rem);
      };
    });
    root.querySelectorAll("[data-del-rem]").forEach((btn) => {
      btn.onclick = async () => {
        if (!(await confirmDialog("Hapus Pengingat", "Hapus pengingat ini dari daftar jadwal?", "Hapus"))) return;
        try {
          applyState(await api(`/api/reminders/${encodeURIComponent(btn.dataset.delRem)}`, { method: "DELETE" }));
          toast("Pengingat dihapus");
        } catch (e) { toast(e.message, true); }
      };
    });
  }

  function renderSettings(root) {
    const s = appState.settings;
    const st = appState.syncStatus || {};
    const lastSyncText = s.lastSyncedAt ? new Date(s.lastSyncedAt).toLocaleString("id-ID") : "Belum pernah";

    root.innerHTML = `
      <div class="page-header">
        <div>
          <h1 class="page-title">Pengaturan</h1>
          <p class="page-subtitle">Tema aplikasi, sinkronisasi Google Drive, laporan PDF, dan cadangan data.</p>
        </div>
      </div>

      <div class="card settings-group">
        <h3 style="margin:0;font-size:15.5px">Tampilan</h3>
        <div class="chip-grid">
          ${[["SYSTEM","Ikuti Sistem"],["LIGHT","Terang"],["DARK","Gelap"]].map(([k, lbl]) => `
            <button class="chip ${s.themeMode === k ? "active" : ""}" data-theme-opt="${k}">${lbl}</button>
          `).join("")}
        </div>
      </div>

      <div class="card settings-group">
        <div class="settings-row">
          <div>
            <h3 style="margin:0;font-size:15.5px">Sinkronisasi Google Drive</h3>
            <p style="margin:4px 0 0;font-size:12.5px;color:var(--text-muted)">
              ${s.driveConnected ? `Terhubung • Terakhir sinkron: ${esc(lastSyncText)}` : "Simpan & sinkronkan celengan + foto ke folder tersembunyi appDataFolder."}
            </p>
            ${st.message ? `<p style="margin:4px 0 0;font-size:12px;color:${st.isError ? "var(--terracotta)" : "var(--sage)"}">${esc(st.message)}</p>` : ""}
          </div>
          <div style="display:flex;gap:8px;flex-wrap:wrap">
            <button class="btn btn-primary" id="btn-drive-sync" ${st.isSyncing ? "disabled" : ""}>
              ${st.isSyncing ? "Menyinkronkan..." : (s.driveConnected ? "Sinkronkan Sekarang" : "Hubungkan Google Drive")}
            </button>
            ${s.driveConnected ? `<button class="btn btn-danger" id="btn-drive-disconnect">Putuskan</button>` : ""}
          </div>
        </div>
      </div>

      <div class="card settings-group">
        <h3 style="margin:0;font-size:15.5px">Data & Laporan</h3>
        <div style="display:flex;gap:10px;flex-wrap:wrap">
          <button class="btn btn-outline" id="btn-pdf-all">Ekspor Laporan PDF</button>
          <button class="btn btn-outline" id="btn-backup-json">Ekspor Cadangan JSON</button>
          <button class="btn btn-outline" id="btn-restore-json">Pulihkan Cadangan JSON</button>
          <input type="file" id="restore-file-input" accept=".json,application/json" style="display:none" />
        </div>
      </div>

      <div class="card settings-group">
        <div class="settings-row">
          <div>
            <h3 style="margin:0;font-size:15.5px">Tentang Pundi Desktop</h3>
            <p style="margin:4px 0 0;font-size:12.5px;color:var(--text-muted)">Versi 1.0.0 • Pure Go + Edge WebView2 • 100% Data Lokal & Opsional Drive Sync</p>
          </div>
          <button class="btn btn-outline btn-sm" id="btn-licenses">Lisensi Open Source</button>
        </div>
      </div>
    `;

    root.querySelectorAll("[data-theme-opt]").forEach((b) => {
      b.onclick = async () => {
        applyState(await api("/api/preferences", { method: "POST", body: { themeMode: b.dataset.themeOpt } }));
      };
    });

    root.querySelector("#btn-drive-sync").onclick = async () => {
      try {
        if (!s.driveConnected) {
          const resp = await api("/api/sync/connect", { method: "POST", body: {} });
          applyState(resp.state);
          toast("Membuka browser untuk login Google...");
        } else {
          const resp = await api("/api/sync/now", { method: "POST", body: {} });
          applyState(resp.state);
          toast(resp.result?.message || "Sinkronisasi selesai");
        }
      } catch (e) {
        toast(e.message, true);
        await refreshState().catch(() => {});
      }
    };

    const discBtn = root.querySelector("#btn-drive-disconnect");
    if (discBtn) {
      discBtn.onclick = async () => {
        if (!(await confirmDialog("Putuskan Google Drive", "Putuskan sambungan Google Drive? Data lokal di komputer tetap aman.", "Putuskan"))) return;
        applyState(await api("/api/sync/disconnect", { method: "POST", body: {} }));
        toast("Google Drive diputuskan");
      };
    }

    root.querySelector("#btn-pdf-all").onclick = () => {
      window.location.href = `/api/export/pdf?token=${encodeURIComponent(TOKEN)}`;
    };
    root.querySelector("#btn-backup-json").onclick = () => {
      window.location.href = `/api/backup/export?token=${encodeURIComponent(TOKEN)}`;
    };

    const fileInput = root.querySelector("#restore-file-input");
    root.querySelector("#btn-restore-json").onclick = () => fileInput.click();
    fileInput.onchange = async () => {
      const file = fileInput.files?.[0];
      if (!file) return;
      try {
        const jsonText = await file.text();
        const next = await api("/api/backup/restore", { method: "POST", body: { jsonText } });
        applyState(next);
        toast(`Berhasil memulihkan ${next.restoredCount || 0} celengan`);
      } catch (e) { toast(e.message, true); }
      fileInput.value = "";
    };

    root.querySelector("#btn-licenses").onclick = () => {
      openModal(`
        <h3 class="modal-title">Lisensi Open Source</h3>
        <div style="font-size:13px;color:var(--text-muted);display:flex;flex-direction:column;gap:10px">
          <div><strong>Go Standard Library</strong> — BSD-3-Clause License</div>
          <div><strong>github.com/jchv/go-webview2</strong> — MIT License</div>
          <div><strong>golang.org/x/sys</strong> — BSD-3-Clause License</div>
          <div class="modal-actions"><button class="btn btn-primary" id="close-lic">Tutup</button></div>
        </div>
      `);
      document.getElementById("close-lic").onclick = closeModal;
    };
  }

  function openModal(html) {
    const backdrop = document.getElementById("modal-root");
    backdrop.innerHTML = `<div class="modal-panel">${html}</div>`;
    backdrop.classList.remove("hidden");
    backdrop.onclick = (e) => { if (e.target === backdrop) closeModal(); };
  }

  function closeModal() {
    const backdrop = document.getElementById("modal-root");
    backdrop.classList.add("hidden");
    backdrop.innerHTML = "";
  }

  function confirmDialog(title, message, confirmLabel = "Hapus") {
    return new Promise((resolve) => {
      const backdrop = document.getElementById("modal-root");
      let settled = false;
      const finish = (ok) => {
        if (settled) return;
        settled = true;
        document.removeEventListener("keydown", onKey);
        closeModal();
        resolve(ok);
      };
      const onKey = (e) => { if (e.key === "Escape") finish(false); };
      document.addEventListener("keydown", onKey);
      backdrop.innerHTML = `
        <div class="modal-panel" style="max-width:420px">
          <h3 class="modal-title">${esc(title)}</h3>
          <p style="margin:0 0 18px;color:var(--text-muted);font-size:13.5px;line-height:1.5">${esc(message)}</p>
          <div class="modal-actions">
            <button type="button" class="btn btn-outline" id="confirm-no">Batal</button>
            <button type="button" class="btn btn-danger" id="confirm-yes">${esc(confirmLabel)}</button>
          </div>
        </div>
      `;
      backdrop.classList.remove("hidden");
      backdrop.onclick = (e) => { if (e.target === backdrop) finish(false); };
      document.getElementById("confirm-no").onclick = () => finish(false);
      document.getElementById("confirm-yes").onclick = () => finish(true);
    });
  }

  async function compressImageToJpegDataUrl(file) {
    return new Promise((resolve, reject) => {
      const img = new Image();
      const url = URL.createObjectURL(file);
      img.onload = () => {
        URL.revokeObjectURL(url);
        let w = img.width;
        let h = img.height;
        const maxDim = 800;
        if (w > maxDim || h > maxDim) {
          if (w >= h) { h = Math.round(h * (maxDim / w)); w = maxDim; }
          else { w = Math.round(w * (maxDim / h)); h = maxDim; }
        }
        const canvas = document.createElement("canvas");
        canvas.width = w;
        canvas.height = h;
        const ctx = canvas.getContext("2d");
        ctx.drawImage(img, 0, 0, w, h);
        resolve(canvas.toDataURL("image/jpeg", 0.82));
      };
      img.onerror = () => { URL.revokeObjectURL(url); reject(new Error("Gagal membaca gambar")); };
      img.src = url;
    });
  }

  function openGoalModal(existing) {
    const g = existing || {
      id: "",
      name: "",
      targetAmount: 0,
      planAmount: 0,
      planFrequency: "DAILY",
      imageHash: null,
      presetIcon: "PIGGY",
      presetTint: "SAGE",
    };
    let chosenIcon = g.presetIcon || "PIGGY";
    let chosenTint = g.presetTint || "SAGE";
    let chosenFreq = g.planFrequency || "DAILY";
    let chosenImageHash = g.imageHash || null;

    openModal(`
      <h3 class="modal-title">${existing ? "Edit Celengan" : "Celengan Baru"}</h3>
      <div class="form-stack">
        <div>
          <label class="field-label">Nama Target</label>
          <input type="text" id="g-name" value="${esc(g.name)}" placeholder="Contoh: Kamera Baru, Dana Darurat" />
        </div>
        <div style="display:grid;grid-template-columns:1fr 1fr;gap:10px">
          <div>
            <label class="field-label">Target Dana (Rp)</label>
            <input type="text" id="g-target" placeholder="300.000" />
          </div>
          <div>
            <label class="field-label">Nominal Pengisian (Rp)</label>
            <input type="text" id="g-plan" placeholder="20.000" />
          </div>
        </div>
        <div>
          <label class="field-label">Frekuensi</label>
          <div class="chip-grid" id="g-freq-chips">
            ${[["DAILY","Harian"],["WEEKLY","Mingguan"],["MONTHLY","Bulanan"]].map(([k, lbl]) => `
              <button type="button" class="chip ${chosenFreq === k ? "active" : ""}" data-freq="${k}">${lbl}</button>
            `).join("")}
          </div>
        </div>
        <div>
          <label class="field-label">Foto Target (Opsional)</label>
          <div style="display:flex;align-items:center;gap:10px;flex-wrap:wrap">
            <span id="g-img-status" style="font-size:12.5px;color:var(--text-muted)">${chosenImageHash ? "Foto terpasang" : "Pakai ikon bawaan"}</span>
            <button type="button" class="btn btn-outline btn-sm" id="g-pick-img">Pilih Foto</button>
            <button type="button" class="btn btn-danger btn-sm ${chosenImageHash ? "" : "hidden"}" id="g-clear-img">Hapus Foto</button>
            <input type="file" id="g-file-img" accept="image/*" style="display:none" />
          </div>
        </div>
        <div>
          <label class="field-label">Ikon Bawaan</label>
          <div class="icon-grid">
            ${PRESET_ICONS.map((p) => `
              <button type="button" class="icon-opt ${chosenIcon === p.key ? "active" : ""}" data-ico="${p.key}">
                ${iconSvg(p.key, 19)}
                <span>${p.label}</span>
              </button>
            `).join("")}
          </div>
        </div>
        <div>
          <label class="field-label">Warna Latar</label>
          <div class="tint-row">
            ${Object.entries(TINTS).map(([k, t]) => `
              <button type="button" class="tint-swatch ${chosenTint === k ? "active" : ""}" data-tint="${k}" style="background:${t.bg}" title="${t.label}"></button>
            `).join("")}
          </div>
        </div>
        <div class="modal-actions">
          <button type="button" class="btn btn-outline" id="g-cancel">Batal</button>
          <button type="button" class="btn btn-primary" id="g-save">Simpan Celengan</button>
        </div>
      </div>
    `);

    const targetInput = document.getElementById("g-target");
    const planInput = document.getElementById("g-plan");
    attachRupiahMask(targetInput, g.targetAmount);
    attachRupiahMask(planInput, g.planAmount);

    document.querySelectorAll("[data-freq]").forEach((b) => {
      b.onclick = () => {
        chosenFreq = b.dataset.freq;
        document.querySelectorAll("[data-freq]").forEach((x) => x.classList.toggle("active", x === b));
      };
    });
    document.querySelectorAll("[data-ico]").forEach((b) => {
      b.onclick = () => {
        chosenIcon = b.dataset.ico;
        document.querySelectorAll("[data-ico]").forEach((x) => x.classList.toggle("active", x === b));
      };
    });
    document.querySelectorAll("[data-tint]").forEach((b) => {
      b.onclick = () => {
        chosenTint = b.dataset.tint;
        document.querySelectorAll("[data-tint]").forEach((x) => x.classList.toggle("active", x === b));
      };
    });

    const fileInput = document.getElementById("g-file-img");
    const statusEl = document.getElementById("g-img-status");
    const clearBtn = document.getElementById("g-clear-img");
    document.getElementById("g-pick-img").onclick = () => fileInput.click();
    clearBtn.onclick = () => {
      chosenImageHash = null;
      statusEl.textContent = "Pakai ikon bawaan";
      clearBtn.classList.add("hidden");
    };
    fileInput.onchange = async () => {
      const file = fileInput.files?.[0];
      if (!file) return;
      try {
        statusEl.textContent = "Mengompresi & menyimpan foto...";
        const dataUrl = await compressImageToJpegDataUrl(file);
        const res = await api("/api/images/upload", { method: "POST", body: { dataUrl } });
        chosenImageHash = res.imageHash;
        statusEl.textContent = "Foto terpasang (siap sinkron)";
        clearBtn.classList.remove("hidden");
      } catch (e) {
        statusEl.textContent = "Gagal unggah foto";
        toast(e.message, true);
      }
    };

    document.getElementById("g-cancel").onclick = closeModal;
    document.getElementById("g-save").onclick = async () => {
      const payload = {
        id: g.id,
        name: document.getElementById("g-name").value.trim(),
        targetAmount: parseMaskedAmount(targetInput),
        planAmount: parseMaskedAmount(planInput),
        planFrequency: chosenFreq,
        imageHash: chosenImageHash,
        presetIcon: chosenIcon,
        presetTint: chosenTint,
        createdAt: g.createdAt || 0,
      };
      try {
        const next = await api("/api/goals", { method: "POST", body: payload });
        closeModal();
        applyState(next);
        toast(existing ? "Celengan diperbarui" : "Celengan ditambahkan");
      } catch (e) { toast(e.message, true); }
    };
  }

  function openTxModal(goal, initialType, existing) {
    let txType = existing ? existing.type : initialType;
    const ed = existing ? existing.dateEpochDay : appState.todayEpochDay;
    const suggestions = Array.from(new Set([goal.planAmount, 10000, 50000, 100000].filter((v) => v > 0)));

    openModal(`
      <h3 class="modal-title">${existing ? "Edit Transaksi" : "Catat Transaksi"} — ${esc(goal.name)}</h3>
      <div class="form-stack">
        <div class="chip-grid">
          <button type="button" class="chip ${txType === "DEPOSIT" ? "active" : ""}" data-tx-type="DEPOSIT">+ Setoran</button>
          <button type="button" class="chip ${txType === "WITHDRAWAL" ? "active" : ""}" data-tx-type="WITHDRAWAL">- Penarikan</button>
        </div>
        <div>
          <label class="field-label">Nominal (Rp)</label>
          <input type="text" id="t-amount" placeholder="50.000" />
          <div class="chip-grid" style="margin-top:8px">
            ${suggestions.map((amt) => `<button type="button" class="chip" data-quick="${amt}">${formatRupiah(amt)}</button>`).join("")}
          </div>
        </div>
        <div>
          <label class="field-label">Tanggal</label>
          <input type="date" id="t-date" value="${epochDayToISO(ed)}" />
        </div>
        <div>
          <label class="field-label">Catatan (Opsional)</label>
          <input type="text" id="t-note" value="${esc(existing?.note || "")}" placeholder="Contoh: Gajian minggu ini" />
        </div>
        <div class="modal-actions">
          <button type="button" class="btn btn-outline" id="t-cancel">Batal</button>
          <button type="button" class="btn btn-primary" id="t-save">Simpan</button>
        </div>
      </div>
    `);

    const amtInput = document.getElementById("t-amount");
    attachRupiahMask(amtInput, existing ? existing.amount : 0);

    document.querySelectorAll("[data-tx-type]").forEach((b) => {
      b.onclick = () => {
        txType = b.dataset.txType;
        document.querySelectorAll("[data-tx-type]").forEach((x) => x.classList.toggle("active", x === b));
      };
    });
    document.querySelectorAll("[data-quick]").forEach((b) => {
      b.onclick = () => {
        amtInput.value = formatMaskedDigits(String(Number(b.dataset.quick)));
      };
    });

    document.getElementById("t-cancel").onclick = closeModal;
    document.getElementById("t-save").onclick = async () => {
      const payload = {
        id: existing ? existing.id : "",
        goalId: goal.id,
        type: txType,
        amount: parseMaskedAmount(amtInput),
        dateEpochDay: isoToEpochDay(document.getElementById("t-date").value),
        note: document.getElementById("t-note").value.trim(),
        createdAt: existing ? existing.createdAt : 0,
      };
      try {
        const next = await api("/api/transactions", { method: "POST", body: payload });
        closeModal();
        applyState(next);
        toast("Transaksi disimpan");
      } catch (e) { toast(e.message, true); }
    };
  }

  function openReminderModal(existing) {
    const r = existing || { id: "", goalId: null, title: "Waktunya Menabung", message: "Yuk isi celenganmu hari ini", hour: 19, minute: 0, repeatDays: [], isEnabled: true };
    const selectedDays = new Set(r.repeatDays || []);
    const timeStr = `${String(r.hour).padStart(2, "0")}:${String(r.minute).padStart(2, "0")}`;

    openModal(`
      <h3 class="modal-title">${existing ? "Edit Pengingat" : "Pengingat Baru"}</h3>
      <div class="form-stack">
        <div>
          <label class="field-label">Jam</label>
          <input type="time" id="r-time" value="${timeStr}" />
        </div>
        <div>
          <label class="field-label">Hari Pengulangan (Kosong = Setiap Hari)</label>
          <div class="chip-grid">
            ${DAYS_SHORT.map((lbl, idx) => `
              <button type="button" class="chip ${selectedDays.has(idx + 1) ? "active" : ""}" data-rday="${idx + 1}">${lbl}</button>
            `).join("")}
          </div>
        </div>
        <div>
          <label class="field-label">Celengan Terkait</label>
          <select id="r-goal">
            <option value="">Umum (Semua Celengan)</option>
            ${(appState.goals || []).map((g) => `<option value="${esc(g.goal.id)}" ${r.goalId === g.goal.id ? "selected" : ""}>${esc(g.goal.name)}</option>`).join("")}
          </select>
        </div>
        <div>
          <label class="field-label">Judul</label>
          <input type="text" id="r-title" value="${esc(r.title)}" />
        </div>
        <div>
          <label class="field-label">Pesan</label>
          <input type="text" id="r-msg" value="${esc(r.message)}" />
        </div>
        <div class="modal-actions">
          <button type="button" class="btn btn-outline" id="r-cancel">Batal</button>
          <button type="button" class="btn btn-primary" id="r-save">Simpan</button>
        </div>
      </div>
    `);

    document.querySelectorAll("[data-rday]").forEach((b) => {
      b.onclick = () => {
        const d = Number(b.dataset.rday);
        if (selectedDays.has(d)) selectedDays.delete(d);
        else selectedDays.add(d);
        b.classList.toggle("active", selectedDays.has(d));
      };
    });
    document.getElementById("r-cancel").onclick = closeModal;
    document.getElementById("r-save").onclick = async () => {
      const [hh, mm] = (document.getElementById("r-time").value || "19:00").split(":").map(Number);
      const gVal = document.getElementById("r-goal").value;
      const payload = {
        id: r.id,
        goalId: gVal ? gVal : null,
        title: document.getElementById("r-title").value.trim(),
        message: document.getElementById("r-msg").value.trim(),
        hour: hh,
        minute: mm,
        repeatDays: Array.from(selectedDays).sort((a, b) => a - b),
        isEnabled: r.isEnabled !== false,
        requestCode: r.requestCode || 0,
        createdAt: r.createdAt || 0,
      };
      try {
        const next = await api("/api/reminders", { method: "POST", body: payload });
        closeModal();
        applyState(next);
        toast("Pengingat disimpan");
      } catch (e) { toast(e.message, true); }
    };
  }

  document.querySelectorAll(".nav-ico").forEach((el) => {
    el.innerHTML = UI_ICONS[el.dataset.icon] || "";
  });
  document.querySelectorAll(".nav-item").forEach((btn) => {
    btn.onclick = () => { route = btn.dataset.route; render(); };
  });
  document.getElementById("sidebar-sync-pill").onclick = () => {
    route = "settings";
    render();
  };

  const titlebar = document.getElementById("window-titlebar");
  if (titlebar) {
    titlebar.addEventListener("mousedown", (e) => {
      if (e.button !== 0 || e.target.closest("[data-no-drag]")) return;
      if (e.detail === 2) {
        api("/api/window/maximize", { method: "POST" }).catch(() => {});
        return;
      }
      api("/api/window/drag", { method: "POST" }).catch(() => {});
    });
  }
  document.getElementById("win-min-btn")?.addEventListener("click", () => api("/api/window/minimize", { method: "POST" }).catch(() => {}));
  document.getElementById("win-max-btn")?.addEventListener("click", () => api("/api/window/maximize", { method: "POST" }).catch(() => {}));
  document.getElementById("win-close-btn")?.addEventListener("click", () => api("/api/window/close", { method: "POST" }).catch(() => {}));

  refreshState().catch((e) => toast(e.message, true));
})();
