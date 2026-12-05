/**
 * Search tab: word completion while typing, popular searches, "did you mean" from the spell
 * checker, the matching models and the official pricing pages that cover the search, best first.
 * A page that has the search words side by side (phrase search in the inverted index) gets an
 * "exact phrase" badge.
 *
 * @author Abhinav Pandey
 * @author Nishan Giri
 */
import { $, esc, get } from './api.js'
import { clearFail, priceTable, reaction } from './ui.js'

// page titles by url, so the pricing pages show a name and not only a link
const titles = {}
get('/pages').then((pages) => pages.forEach((p) => { titles[p.url] = p.title })).catch(() => {})

let hintTimer
$('q').oninput = () => {
  clearTimeout(hintTimer)
  const last = $('q').value.split(' ').pop()
  if (last.length < 2) return $('hints').classList.add('hidden')
  hintTimer = setTimeout(() => get('/complete?prefix=' + encodeURIComponent(last)).then((h) => {
    $('hints').innerHTML = h.map((w) => `<li data-w="${esc(w)}" class="menu-item">${esc(w)}</li>`).join('')
    $('hints').classList.toggle('hidden', !h.length)
  }).catch(() => {}), 150)
}
$('hints').onmousedown = (e) => {
  if (!e.target.dataset.w) return
  const words = $('q').value.split(' '); words[words.length - 1] = e.target.dataset.w
  $('q').value = words.join(' '); runSearch()
}
$('q').onblur = () => $('hints').classList.add('hidden')
$('searchForm').onsubmit = (e) => { e.preventDefault(); runSearch() }

/** Shows what people search for most, as buttons that run the search. */
function loadPopular() {
  get('/top-searches?known=true').then((top) => {
    $('popular').innerHTML = !top.length ? '' : '<span class="text-muted-foreground mr-1">Popular:</span>'
      + top.slice(0, 6).map((t) => `<button type="button" class="badge bg-card hover:bg-accent" data-fix="${esc(t.word)}">${esc(t.word)}</button>`).join('')
  }).catch(() => {})
}
loadPopular()
$('popular').onclick = (e) => { if (e.target.dataset.fix) { $('q').value = e.target.dataset.fix; runSearch() } }

/** Searches for what is in the search box. */
function runSearch() {
  const q = $('q').value.trim()
  if (!q) return $('searchOut').innerHTML = reaction('rejected', 'Nothing to search for', 'The search box is empty. Type a word or a model name and press Search.')
  clearFail(); $('hints').classList.add('hidden')
  get('/search?q=' + encodeURIComponent(q)).then((r) => {
    let html = ''
    r.unknownWords.forEach((w) => {
      const sug = r.suggestions[w] || []
      html += `<div class="note">"${esc(w)}" is not on the pricing pages. ${sug.length ? 'Did you mean ' + sug.map((s) => `<a class="link mx-1" data-fix="${esc(s.word)}">${esc(s.word)}</a>`).join('') + '?' : 'Nothing close was found.'}</div>`
    })
    if (r.searchedInstead) html += `<p class="my-2">Showing results for <b>${esc(r.searchedInstead)}</b></p>`
    if (r.models.length) html += `<h3 class="h mt-6">Models</h3>` + priceTable(r.models)
    const pages = r.pages.slice(0, 5)
    if (pages.length) {
      // phraseHits: how often the words stand side by side, in order, on each page
      const phrase = r.phraseHits || {}
      html += `<h3 class="h mt-6">Official pricing pages</h3><p class="text-sm text-muted-foreground mb-2">The pages that say the most about your search come first.${Object.keys(phrase).length ? ' "Exact phrase" means the words stand side by side on that page.' : ''}</p>
        <ul class="box !p-0 divide-y">${pages.map((p) => `<li class="px-4 py-3">
          <a class="link font-medium" href="${esc(p.url)}" target="_blank" rel="noreferrer">${esc(titles[p.url] || p.url.replace('https://', ''))}</a>
          ${phrase[p.url] ? `<span class="badge bg-secondary text-secondary-foreground ml-2" title="${esc(r.query)} appears ${Number(phrase[p.url])} time(s) on this page">exact phrase</span>` : ''}
          <div class="text-xs text-muted-foreground truncate">${esc(p.url.replace('https://', ''))}</div></li>`).join('')}</ul>`
    }
    if (!r.models.length && !pages.length) html += `<div class="empty">Nothing on the pricing pages matches "${esc(r.searchedInstead || r.query)}".</div>`
    $('searchOut').innerHTML = html
    loadPopular()
  }).catch((err) => { $('searchOut').innerHTML = reaction('rejected', 'The search was refused', esc(err.message)) })
}

$('searchOut').onclick = (e) => {
  if (e.target.dataset.fix) { $('q').value = e.target.dataset.fix; runSearch() }
}
