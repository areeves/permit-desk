// Runs inside every page of the recording, before the app starts. It draws three things on top
// of the app: a caption bar, a timer for slow steps and a visible mouse pointer. Playwright does
// not draw a pointer, and a viewer cannot follow a click they cannot see.
//
// This file is plain JavaScript on purpose: the TypeScript runner would add helpers to
// functions, and those helpers do not exist in the browser.
(() => {
  if (window.__demo) {
    return;
  }

  const BAR_HEIGHT = 56;
  const STORAGE_KEY = 'demo-caption';
  let timerStart = null;
  let timerLabel = '';
  let timerHandle = null;
  let bar = null;
  let captionText = null;
  let timerPill = null;
  let pointer = null;

  const css = `
    #demo-bar {
      position: fixed; left: 0; right: 0; bottom: 0; height: ${BAR_HEIGHT}px;
      display: flex; align-items: center; justify-content: space-between; gap: 16px;
      padding: 0 16px; box-sizing: border-box;
      background: #111; color: #fff; z-index: 2147483646; pointer-events: none;
      font: 600 18px/1.25 system-ui, 'Liberation Sans', Arial, sans-serif;
    }
    #demo-timer {
      flex: none; padding: 4px 10px; border-radius: 999px;
      background: #ffd54f; color: #111; font-size: 15px;
      font-variant-numeric: tabular-nums; white-space: nowrap;
    }
    #demo-timer[hidden] { display: none; }
    body { padding-bottom: ${BAR_HEIGHT}px !important; }
    html.demo-clean #demo-bar, html.demo-clean #demo-pointer { display: none; }
    html.demo-clean body { padding-bottom: 0 !important; }
    #demo-pointer {
      position: fixed; left: 0; top: 0; width: 22px; height: 22px; margin: -11px 0 0 -11px;
      border-radius: 50%; box-sizing: border-box; z-index: 2147483647; pointer-events: none;
      background: rgba(255, 255, 255, 0.9); border: 3px solid #1565c0;
      box-shadow: 0 0 0 2px rgba(0, 0, 0, 0.35);
      transition: transform 0.3s ease-out, opacity 0.2s; opacity: 0;
    }
    #demo-pointer.down::after {
      content: ''; position: absolute; inset: -12px; border-radius: 50%;
      border: 3px solid #1565c0; animation: demo-ping 0.4s ease-out forwards;
    }
    @keyframes demo-ping { from { transform: scale(0.4); opacity: 1; } to { transform: scale(1.4); opacity: 0; } }
  `;

  function render() {
    if (timerPill) {
      if (timerStart === null) {
        timerPill.hidden = true;
        return;
      }
      const seconds = Math.floor((Date.now() - timerStart) / 1000);
      const clock = `${Math.floor(seconds / 60)}:${String(seconds % 60).padStart(2, '0')}`;
      timerPill.textContent = `${timerLabel} ${clock}`;
      timerPill.hidden = false;
    }
  }

  function install() {
    if (document.getElementById('demo-bar')) {
      return;
    }
    const style = document.createElement('style');
    style.textContent = css;
    document.head.append(style);

    bar = document.createElement('div');
    bar.id = 'demo-bar';
    // The page underneath is what matters to a screen reader.
    bar.setAttribute('aria-hidden', 'true');
    captionText = document.createElement('span');
    timerPill = document.createElement('span');
    timerPill.id = 'demo-timer';
    timerPill.hidden = true;
    bar.append(captionText, timerPill);

    pointer = document.createElement('div');
    pointer.id = 'demo-pointer';
    pointer.setAttribute('aria-hidden', 'true');
    document.body.append(bar, pointer);

    try {
      captionText.textContent = sessionStorage.getItem(STORAGE_KEY) ?? '';
    } catch {
      // Storage can be blocked; the caption is then set again by the next step.
    }
    render();
  }

  document.addEventListener(
    'mousemove',
    (event) => {
      if (pointer) {
        pointer.style.opacity = '1';
        pointer.style.transform = `translate(${event.clientX}px, ${event.clientY}px)`;
      }
    },
    true,
  );
  document.addEventListener(
    'mousedown',
    () => {
      if (pointer) {
        pointer.classList.remove('down');
        // Reading a layout property restarts the animation.
        void pointer.offsetWidth;
        pointer.classList.add('down');
      }
    },
    true,
  );

  window.__demo = {
    /** Takes the bar and the pointer away, for a screenshot of the app alone. */
    setClean(clean) {
      document.documentElement.classList.toggle('demo-clean', clean);
    },
    caption(text) {
      try {
        sessionStorage.setItem(STORAGE_KEY, text);
      } catch {
        // See above.
      }
      if (captionText) {
        captionText.textContent = text;
      }
    },
    startTimer(label) {
      timerStart = Date.now();
      timerLabel = label;
      window.clearInterval(timerHandle);
      timerHandle = window.setInterval(render, 250);
      render();
    },
    stopTimer() {
      timerStart = null;
      window.clearInterval(timerHandle);
      render();
    },
  };

  if (document.readyState === 'loading') {
    document.addEventListener('DOMContentLoaded', install);
  } else {
    install();
  }
})();
