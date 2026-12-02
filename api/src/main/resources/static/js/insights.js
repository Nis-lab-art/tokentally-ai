/**
 * Insights tab: top searches, the data check, a new crawl, free models, price warnings and the
 * patterns found with regex.
 *
 * @author Abhinav Pandey
 * @author Nishan Giri
 */
import { $, call, esc, get } from './api.js'
import { fail, priceTable } from './ui.js'

/** Loads every box of the tab. */
export function loadInsights() {
  get('/top-searches').then((t) => $('top').innerHTML = t.length
    ? `<ol class="list-decimal pl-5 leading-7 text-sm">${t.map((x) => `<li><b>${x.count}</b> ${esc(x.word)}</li>`).join('')}</ol>`
    : '<p class="text-sm text-muted-foreground">nothing searched yet</p>').catch(fail)
  get('/quality').then((q) => $('quality').innerHTML = `<table class="w-full"><thead><tr>${['provider', 'pages', 'prices', 'models', 'no cached', 'no context', 'flagged'].map((h) => `<th class="text-left font-semibold text-muted-foreground py-1 pr-2">${h}</th>`).join('')}</tr></thead><tbody>${q.map((r) => `<tr><td class="py-1 pr-2"><span class="dot ${esc(r.provider)}"></span>${esc(r.provider)}</td><td>${r.pages}</td><td>${r.prices}</td><td>${r.models}</td><td>${r.noCached}</td><td>${r.noContext}</td><td>${r.flagged}</td></tr>`).join('')}</tbody></table>`).catch(fail)
  get('/problems').then((p) => $('problems').innerHTML = Object.keys(p).length === 0
    ? 'every crawled price passed the regex and sanity checks'
    : Object.entries(p).map(([k, v]) => `<p>${esc(k)}: ${esc(v.join(', '))}</p>`).join('')).catch(fail)
  get('/free').then((r) => $('free').innerHTML = priceTable(r)).catch(fail)
  get('/warnings').then((r) => $('warnings').innerHTML = priceTable(r)).catch(fail)
  get('/pages').then((pages) => {
    $('patUrl').innerHTML = `<option value="">all ${pages.length} pages</option>` + pages.map((p) => `<option value="${esc(p.url)}">${esc(p.url.replace('https://', ''))}</option>`).join('')
    loadPatterns()
  }).catch(fail)
}

function loadPatterns() {
  get('/patterns?url=' + encodeURIComponent($('patUrl').value)).then((found) => {
    $('patterns').innerHTML = Object.entries(found).map(([kind, items]) => `<div class="box !p-4">
      <h4 class="font-semibold text-sm mb-2 capitalize">${esc(kind)} <span class="text-muted-foreground font-normal">(${Object.keys(items).length})</span></h4>
      ${Object.entries(items).slice(0, 10).map(([v, n]) => `<div><span class="text-muted-foreground">${n}×</span> ${esc(v)}</div>`).join('')}</div>`).join('')
  }).catch(fail)
}
$('patUrl').onchange = loadPatterns

// a live crawl takes about a minute, progress shows in the backend log, Stop ends it before the next page
$('crawlBtn').onclick = () => {
  const b = $('crawlBtn'); b.disabled = true; b.textContent = 'crawling…'
  $('stopBtn').classList.remove('hidden'); $('logBox').open = true
  call('/crawl', {}).then((log) => { $('crawlLog').textContent = log.join('\n'); loadInsights() }).catch((e) => $('crawlLog').textContent = e.message)
    .finally(() => { b.disabled = false; b.textContent = 'Crawl the live pages again'; $('stopBtn').classList.add('hidden'); $('stopBtn').disabled = false })
}
$('stopBtn').onclick = () => {
  $('stopBtn').disabled = true
  call('/crawl/stop', {}).catch(fail)
}
