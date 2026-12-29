// Simple IPTV — Navegación D-pad 2D (Android TV) + Interacciones de maqueta
(function () {
  function getActiveModal() {
    const modals = Array.from(document.querySelectorAll('[role="dialog"][aria-modal="true"]'));
    return modals.find((m) => {
      if (m.offsetParent === null) return false;
      const style = window.getComputedStyle(m);
      return style.visibility !== "hidden" && style.display !== "none";
    }) || null;
  }

  function getFocusables() {
    const modal = getActiveModal();
    const root = modal || document;
    return Array.from(root.querySelectorAll(".focusable")).filter((el) => {
      if (el.offsetParent === null) return false;
      const style = window.getComputedStyle(el);
      return style.visibility !== "hidden" && style.display !== "none";
    });
  }

  function setFocused(el) {
    if (!el) return;
    document.querySelectorAll(".is-focused").forEach((n) => n.classList.remove("is-focused"));
    el.classList.add("is-focused");
    el.focus({ preventScroll: true });
  }

  // Navegación espacial 2D real basada en la posición en pantalla
  function moveDirectional(current, key) {
    const items = getFocusables();
    if (!items.length) return;
    if (!current || !items.includes(current)) {
      setFocused(items[0]);
      return;
    }

    const r = current.getBoundingClientRect();
    const cx = r.left + r.width / 2;
    const cy = r.top + r.height / 2;

    let best = null;
    let bestScore = Infinity;

    for (const candidate of items) {
      if (candidate === current) continue;
      const cr = candidate.getBoundingClientRect();
      const dx = cr.left + cr.width / 2 - cx;
      const dy = cr.top + cr.height / 2 - cy;

      const valid =
        (key === "ArrowRight" && dx > 12) ||
        (key === "ArrowLeft" && dx < -12) ||
        (key === "ArrowDown" && dy > 12) ||
        (key === "ArrowUp" && dy < -12);

      if (!valid) continue;

      const primary = key === "ArrowLeft" || key === "ArrowRight" ? Math.abs(dx) : Math.abs(dy);
      const secondary = key === "ArrowLeft" || key === "ArrowRight" ? Math.abs(dy) : Math.abs(dx);
      const score = primary + secondary * 2.2;

      if (score < bestScore) {
        bestScore = score;
        best = candidate;
      }
    }

    if (best) setFocused(best);
  }

  function showToast(message) {
    let toast = document.getElementById("tv-toast");
    if (!toast) {
      toast = document.createElement("div");
      toast.id = "tv-toast";
      toast.className = "toast";
      toast.setAttribute("role", "status");
      toast.setAttribute("aria-live", "polite");
      const screen = document.querySelector(".tv-screen") || document.body;
      screen.appendChild(toast);
    }
    toast.textContent = message;
    toast.classList.add("is-visible");
    clearTimeout(toast._timer);
    toast._timer = setTimeout(() => toast.classList.remove("is-visible"), 2600);
  }

  document.addEventListener("DOMContentLoaded", () => {
    // Restaurar y permitir cambiar el color semilla de Material You (dynamic color preview)
    const savedSeed = localStorage.getItem("simple-iptv-m3-seed") || "cyan";
    if (savedSeed === "cyan") {
      document.documentElement.removeAttribute("data-seed");
    } else {
      document.documentElement.setAttribute("data-seed", savedSeed);
    }

    const seedDots = document.querySelectorAll("[data-seed-choice]");
    seedDots.forEach((dot) => {
      dot.classList.toggle("is-active", dot.dataset.seedChoice === savedSeed);
      dot.setAttribute("aria-pressed", String(dot.dataset.seedChoice === savedSeed));
      dot.addEventListener("click", () => {
        const seed = dot.dataset.seedChoice;
        localStorage.setItem("simple-iptv-m3-seed", seed);
        if (seed === "cyan") {
          document.documentElement.removeAttribute("data-seed");
        } else {
          document.documentElement.setAttribute("data-seed", seed);
        }
        seedDots.forEach((d) => {
          const active = d === dot;
          d.classList.toggle("is-active", active);
          d.setAttribute("aria-pressed", String(active));
        });
        showToast("Paleta Material You actualizada: " + (dot.dataset.seedLabel || seed));
      });
    });

    const initial = document.querySelector("[data-autofocus]") || getFocusables()[0];
    setFocused(initial);

    document.addEventListener("focusin", (e) => {
      if (e.target.classList && e.target.classList.contains("focusable")) {
        document.querySelectorAll(".is-focused").forEach((el) => el.classList.remove("is-focused"));
        e.target.classList.add("is-focused");
      }
    });

    document.addEventListener("keydown", (e) => {
      const isInput = document.activeElement && document.activeElement.tagName === "INPUT";
      if (isInput && (e.key === "ArrowLeft" || e.key === "ArrowRight")) return;

      if (e.key === "Tab") {
        const items = getFocusables();
        if (items.length && getActiveModal()) {
          e.preventDefault();
          const idx = items.indexOf(document.activeElement);
          const next = e.shiftKey
            ? (idx - 1 + items.length) % items.length
            : (idx + 1) % items.length;
          setFocused(items[next]);
        }
      } else if (["ArrowLeft", "ArrowRight", "ArrowUp", "ArrowDown"].includes(e.key)) {
        e.preventDefault();
        moveDirectional(document.activeElement, e.key);
      } else if (e.key === "Escape" && document.body.dataset.back) {
        e.preventDefault();
        window.location.href = document.body.dataset.back;
      }
    });

    // Botones de acción en Playlists
    document.querySelectorAll("[data-toast]").forEach((btn) => {
      btn.addEventListener("click", () => showToast(btn.dataset.toast));
    });

    // Filtros, búsqueda y favoritos en Channels
    const chips = document.querySelectorAll("[data-group-filter]");
    const search = document.getElementById("channel-search");
    const cards = document.querySelectorAll("[data-channel-group]");
    const countLabel = document.getElementById("channel-count");
    const emptyState = document.getElementById("channels-empty");
    let activeGroup = "Favoritos";

    function applyFilter() {
      const q = (search ? search.value : "").trim().toLowerCase();
      let visible = 0;

      cards.forEach((card) => {
        const group = card.dataset.channelGroup;
        const name = (card.dataset.channelName || "").toLowerCase();
        const isFav = card.dataset.favorite === "true";
        const matchGroup =
          activeGroup === "Todos" ||
          (activeGroup === "Favoritos" && isFav) ||
          group === activeGroup;
        const matchQuery = !q || name.includes(q) || group.toLowerCase().includes(q);
        const show = matchGroup && matchQuery;
        card.style.display = show ? "flex" : "none";
        if (show) visible++;
      });

      if (countLabel) {
        countLabel.textContent = `${visible} de ${cards.length} canales`;
      }
      if (emptyState) {
        emptyState.classList.toggle("is-visible", visible === 0);
      }
    }

    chips.forEach((chip) => {
      chip.addEventListener("click", () => {
        chips.forEach((c) => {
          c.classList.remove("is-active");
          c.setAttribute("aria-pressed", "false");
        });
        chip.classList.add("is-active");
        chip.setAttribute("aria-pressed", "true");
        activeGroup = chip.dataset.groupFilter;
        applyFilter();
      });
    });

    if (search) {
      search.addEventListener("input", applyFilter);
    }

    if (cards.length) {
      applyFilter();
    }

    document.querySelectorAll(".fav-btn").forEach((btn) => {
      btn.addEventListener("click", (e) => {
        e.preventDefault();
        e.stopPropagation();
        const card = btn.closest("[data-channel-group]");
        const nowFav = !btn.classList.contains("is-fav");
        btn.classList.toggle("is-fav", nowFav);
        btn.setAttribute("aria-pressed", String(nowFav));
        const svg = btn.querySelector("svg");
        if (svg) svg.setAttribute("fill", nowFav ? "currentColor" : "none");
        if (card) card.dataset.favorite = String(nowFav);
        showToast(nowFav ? "Agregado a Favoritos" : "Quitado de Favoritos");
        applyFilter();
      });
    });

    // Controles del Reproductor
    const playerScreen = document.getElementById("player-screen");
    const playPauseBtn = document.getElementById("btn-play-pause");
    const playPauseText = document.getElementById("play-pause-text");
    const stateBadge = document.getElementById("stream-state-badge");
    const stateText = document.getElementById("stream-state-text");
    const normBtn = document.getElementById("btn-audio-norm");
    const normText = document.getElementById("audio-norm-text");
    const normBadge = document.getElementById("audio-norm-badge");
    const favPlayerBtn = document.getElementById("btn-player-fav");

    if (playPauseBtn && playerScreen) {
      playPauseBtn.addEventListener("click", () => {
        const paused = playerScreen.classList.toggle("is-paused");
        playPauseBtn.setAttribute("aria-pressed", String(paused));
        if (playPauseText) playPauseText.textContent = paused ? "Reanudar" : "Pausar";
        if (stateBadge && stateText) {
          stateBadge.className = paused ? "badge badge-paused" : "badge badge-live";
          stateText.textContent = paused ? "PAUSADO" : "EN VIVO";
        }
        showToast(paused ? "Transmisión pausada" : "Transmisión reanudada");
      });
    }

    if (normBtn && playerScreen) {
      let normOn = true;
      normBtn.addEventListener("click", () => {
        normOn = !normOn;
        playerScreen.classList.toggle("is-norm-off", !normOn);
        normBtn.setAttribute("aria-pressed", String(normOn));
        normBtn.classList.toggle("btn-primary", normOn);
        normBtn.classList.toggle("btn-ghost", !normOn);
        if (normText) normText.textContent = normOn ? "Audio Normalizado: ON" : "Audio Normalizado: OFF";
        if (normBadge) {
          normBadge.textContent = normOn ? "NORM ON" : "NORM OFF";
          normBadge.className = normOn ? "badge badge-norm-on" : "badge";
        }
        showToast(normOn ? "Normalización de audio activada" : "Normalización de audio desactivada");
      });
    }

    if (favPlayerBtn) {
      let isFav = true;
      favPlayerBtn.addEventListener("click", () => {
        isFav = !isFav;
        favPlayerBtn.setAttribute("aria-pressed", String(isFav));
        const svg = favPlayerBtn.querySelector("svg");
        if (svg) svg.setAttribute("fill", isFav ? "currentColor" : "none");
        showToast(isFav ? "Canal guardado en Favoritos" : "Canal quitado de Favoritos");
      });
    }
  });
})();
