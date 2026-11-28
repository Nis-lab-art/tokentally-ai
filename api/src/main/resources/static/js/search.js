/**
 * Search tab: word completion while typing, spell suggestions, pages ranked by keyword count and
 * a frequency count of the word on one page.
 *
 * @author Abhinav Pandey
 * @author Nishan Giri
 */
import { $, esc, get } from './api.js'
import { clearFail, fail, priceTable, reaction } from './ui.js'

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

/** Searches for what is in the search box. */
function runSearch() {
  const q = $('q').value.trim()
  if (!q) return $('searchOut').innerHTML = reaction('rejected', 'Nothing to search for', 'The search box is empty. Type a word or a model name and press Search.')
  clearFail(); $('hints').classList.add('hidden')
  get('/search?q=' + encodeURIComponent(q)).then((r) => {
    let html = `<p class="text-sm text-muted-foreground">searched ${r.timesSearched} time(s)</p>`
    r.unknownWords.forEach((w) => {
      const sug = r.suggestions[w] || []
      html += `<div class="note">"${esc(w)}" is not in the pages. ${sug.length ? 'did you mean ' + sug.map((s) => `<a class="link mx-1" data-fix="${esc(s.word)}">${esc(s.word)}</a>`).join('') : 'nothing close was found.'}</div>`
    })
    if (r.searchedInstead) html += `<p class="my-2">showing results for <b>${esc(r.searchedInstead)}</b></p>`
    if (r.models.length) html += `<h3 class="h mt-6">Models</h3>` + priceTable(r.models)
    html += `<h3 class="h mt-6">Pages ranked by keyword count</h3>`
    html += !r.pages.length ? '<p class="text-muted-foreground">no page has these words</p>' : `<div class="table-wrap"><table class="w-full text-[13px]">
      <thead><tr><th class="th">#</th><th class="th">score</th><th class="th">keywords</th><th class="th">page</th><th class="th"></th></tr></thead><tbody>
      ${r.pages.map((p, i) => `<tr class="transition-colors hover:bg-muted/50"><td class="td">${i + 1}</td><td class="td">${p.score}</td><td class="td">${p.keywordsFound}</td>
        <td class="td"><a class="link" href="${esc(p.url)}" target="_blank" rel="noreferrer">${esc(p.url.replace('https://', ''))}</a></td>
        <td class="td"><button class="btn btn-secondary btn-sm" data-count="${esc(p.url)}">count</button></td></tr>`).join('')}
      </tbody></table></div>`
    html += '<div id="freq"></div>'
    $('searchOut').innerHTML = html
    $('searchOut').dataset.word = (r.searchedInstead || r.query).split(' ')[0]
  }).catch((err) => { $('searchOut').innerHTML = reaction('rejected', 'The search was refused', esc(err.message)) })
}

$('searchOut').onclick = (e) => {
  if (e.target.dataset.fix) { $('q').value = e.target.dataset.fix; runSearch() }
  const url = e.target.dataset.count
  if (url) {
    const word = $('searchOut').dataset.word
    get('/frequency?word=' + encodeURIComponent(word) + '&url=' + encodeURIComponent(url)).then((r) => {
      const x = r[0] || { boyerMoore: 0, kmp: 0 }
      $('freq').innerHTML = `<div class="note">"${esc(word)}" shows up <b>${x.boyerMoore}</b> time(s) on ${esc(url.replace('https://', ''))}. Boyer-Moore checked ${x.bmComparisons ?? 0} chars, KMP checked ${x.kmpComparisons ?? 0}.</div>`
    }).catch(fail)
  }
}
