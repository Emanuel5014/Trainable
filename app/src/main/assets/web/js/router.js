// Client-side routes. Links inside the app are plain <a href="/...">: clicks are caught here and the page
// changes without a reload; back and forward work as usual.

let routes = [];
let onChange = () => {};
let listening = false;

/** Sets the route table; safe to call again (after pairing again the shell is rebuilt). */
export function initRouter(table, handler) {
  routes = table.map((r) => ({ ...r, regex: new RegExp('^' + r.path.replace(/:(\w+)/g, '(?<$1>[^/]+)') + '/?$') }));
  onChange = handler;
  if (listening) return;
  listening = true;
  document.addEventListener('click', (e) => {
    // composedPath: the link of an M3E component lives in its shadow DOM, where target and closest do not reach
    const a = e.composedPath().find((el) => el instanceof HTMLAnchorElement && el.hasAttribute('href'));
    if (!a || a.target || a.hasAttribute('download') || e.metaKey || e.ctrlKey || e.shiftKey || e.altKey || e.button !== 0) return;
    const url = new URL(a.href, location.href);
    if (url.origin !== location.origin || url.pathname.startsWith('/api/')) return;
    e.preventDefault();
    navigate(url.pathname + url.search + url.hash);
  });
  window.addEventListener('popstate', () => resolve());
}

export function navigate(to, { replace = false } = {}) {
  if (to === location.pathname + location.search + location.hash) return;
  history[replace ? 'replaceState' : 'pushState'](null, '', to);
  resolve();
}

export function resolve() {
  const path = location.pathname;
  for (const r of routes) {
    const m = r.regex.exec(path);
    if (m) return onChange(r, m.groups || {});
  }
  return onChange(routes.find((r) => r.notFound) || routes[0], {});
}
