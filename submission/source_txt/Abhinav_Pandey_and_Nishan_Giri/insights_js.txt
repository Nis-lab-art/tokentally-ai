/**
 * About the data tab: the data check per provider, the pricing pages we read and a new crawl.
 *
 * @author Abhinav Pandey
 * @author Nishan Giri
 */
import { $, call, esc, get } from './api.js'
import { fail } from './ui.js'

/** Loads the data check and the list of pages. */
export function loadInsights() {
  get('/quality').then((q) => $('quality').innerHTML = `<table class="w-full"><thead><tr>${['provider', 'pages', 'prices', 'models', 'no cached', 'no context', 'flagged'].map((h) => `<th class="text-left font-semibold text-muted-foreground py-1 pr-2">${h}</th>`).join('')}</tr></thead><tbody>${q.map((r) => `<tr><td class="py-1 pr-2"><span class="dot ${esc(r.provider)}"></span>${esc(r.provider)}</td><td>${r.pages}</td><td>${r.prices}</td><td>${r.models}</td><td>${r.noCached}</td><td>${r.noContext}</td><td>${r.flagged}</td></tr>`).join('')}</tbody></table>`).catch(fail)
  get('/problems').then((p) => $('problems').innerHTML = Object.keys(p).length === 0
    ? 'every crawled price passed the regex and sanity checks'
    : Object.entries(p).map(([k, v]) => `<p>${esc(k)}: ${esc(v.join(', '))}</p>`).join('')).catch(fail)
  get('/pages').then((pages) => {
    // one closed group per provider, so the list stays short
    const byProvider = {}
    pages.forEach((p) => (byProvider[p.provider] ||= []).push(p))
    $('pageList').innerHTML = Object.entries(byProvider).map(([provider, list]) => `<li><details>
      <summary class="cursor-pointer"><span class="dot ${esc(provider)}"></span>${esc(provider)} <span class="text-muted-foreground">${list.length} page(s)</span></summary>
      <ul class="pl-5">${list.map((p) => `<li><a class="link" href="${esc(p.url)}" target="_blank" rel="noreferrer">${esc(p.title || p.url.replace('https://', ''))}</a></li>`).join('')}</ul>
    </details></li>`).join('')
  }).catch(fail)
}

// a live crawl takes about a minute, Stop ends it before the next page
$('crawlBtn').onclick = () => {
  const b = $('crawlBtn'); b.disabled = true; b.textContent = 'reading the pages…'
  $('stopBtn').classList.remove('hidden')
  call('/crawl', {}).then((log) => { $('crawlLog').textContent = log.join('\n'); loadInsights() }).catch((e) => $('crawlLog').textContent = e.message)
    .finally(() => { b.disabled = false; b.textContent = 'Read the pricing pages again'; $('stopBtn').classList.add('hidden'); $('stopBtn').disabled = false })
}
$('stopBtn').onclick = () => {
  $('stopBtn').disabled = true
  call('/crawl/stop', {}).catch(fail)
}
