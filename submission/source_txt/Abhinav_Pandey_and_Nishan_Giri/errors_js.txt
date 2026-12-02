/**
 * Error handling tab: the bad, odd and extreme input cases of every member, grouped by member,
 * and a form to try to break the program yourself.
 *
 * @author Abhinav Pandey
 * @author Nishan Giri
 */
import { $, call, esc, get } from './api.js'
import { MEMBER_COLOR, fail } from './ui.js'

let errCases = [], errFilter = ''

/** Runs the cases on the server and shows them. */
export function loadErrors() {
  $('errList').innerHTML = '<p class="text-sm text-muted-foreground">running the cases…</p>'
  get('/error-demo').then((cases) => { errCases = cases; renderErrors() }).catch(fail)
}

function renderErrors() {
  const handled = errCases.filter((c) => c.handled).length
  const members = [...new Set(errCases.map((c) => c.member))]
  $('errSummary').innerHTML = [['cases run', errCases.length, ''], ['handled well', handled, 'text-secondary-foreground'], ['crashed', errCases.length - handled, errCases.length - handled ? 'text-destructive' : 'text-foreground'], ['members covered', members.length - 1, '']]
    .map(([k, v, c]) => `<div class="box !p-4"><div class="text-2xl font-semibold ${c}">${v}</div><div class="text-xs text-muted-foreground">${k}</div></div>`).join('')
  $('errChips').innerHTML = ['', ...members].map((m) => `<button data-memberchip="${esc(m)}" class="px-3 py-1 text-xs font-medium rounded-full border transition-colors ${m === errFilter ? 'bg-primary border-transparent text-primary-foreground' : 'bg-card text-muted-foreground hover:bg-accent hover:text-accent-foreground'}">${m ? esc(m.split(' ')[0]) + ' (' + errCases.filter((c) => c.member === m).length + ')' : 'everyone'}</button>`).join('')
  // one collapsible block for each member, the chosen member (or the first one) starts open
  const shownMembers = members.filter((m) => !errFilter || m === errFilter)
  $('errList').innerHTML = shownMembers.map((m, i) => {
    const mine = errCases.filter((c) => c.member === m)
    const good = mine.filter((c) => c.handled).length
    const rows = mine.map((c) => {
      const rej = c.kind.startsWith('rejected')
      return `<div class="rounded-lg border bg-card p-3.5 flex gap-3">
        <div class="text-lg leading-6">${c.handled ? (rej ? '🛡️' : '✅') : '❌'}</div>
        <div class="min-w-0 flex-1">
          <div class="flex gap-2 items-center flex-wrap text-sm"><b>${esc(c.feature)}</b><span class="text-muted-foreground">${esc(c.scenario)}</span></div>
          <div class="text-xs mt-1 text-muted-foreground">input <code class="px-1.5 py-0.5 rounded-sm bg-muted text-foreground break-all">${esc(c.input)}</code></div>
          <div class="text-sm mt-1.5 break-words"><span class="text-[11px] uppercase tracking-wide font-semibold mr-1.5 ${rej ? 'text-warning-foreground' : c.handled ? 'text-secondary-foreground' : 'text-destructive'}">${esc(c.kind)}</span>${esc(c.result)}</div>
        </div></div>`
    }).join('')
    return `<details class="group" ${(errFilter || i === 0) ? 'open' : ''}>
      <summary class="cursor-pointer list-none flex items-center gap-2.5 px-4 py-3 rounded-lg border bg-card shadow-sm">
        <span class="w-2.5 h-2.5 rounded-full" style="background:${MEMBER_COLOR[m] || '#888'}"></span>
        <b class="text-sm">${esc(m)}</b>
        <span class="text-xs text-muted-foreground">${[...new Set(mine.map((c) => c.feature))].join(', ')}</span>
        <span class="ml-auto text-xs font-medium ${good === mine.length ? 'text-secondary-foreground' : 'text-destructive'}">${good} of ${mine.length} handled</span>
        <span class="text-muted-foreground group-open:rotate-90 transition">›</span>
      </summary>
      <div class="space-y-2 pt-2.5 pb-3">${rows}</div></details>`
  }).join('')
}
$('errChips').onclick = (e) => { if (e.target.dataset.memberchip !== undefined) { errFilter = e.target.dataset.memberchip; renderErrors() } }
$('errRun').onclick = loadErrors

// try to break it yourself: the same endpoints the other tabs use
$('tryForm').onsubmit = (e) => {
  e.preventDefault()
  const v = $('tryInput').value, kind = $('tryKind').value
  const q = encodeURIComponent(v)
  const request = {
    search: () => get('/search?q=' + q),
    complete: () => get('/complete?prefix=' + q),
    tokens: () => call('/recommend', { inputPerDay: v, outputPerDay: '100K' }),
    compare: () => get('/compare?ids=' + q),
    card: () => get('/models/' + q),
    frequency: () => get('/frequency?word=' + q),
  }[kind]
  const show = (ok, text) => $('tryOut').innerHTML = `<div class="alert ${ok ? 'alert-ok' : 'alert-warn'}">${ok ? '✅' : '🛡️'} <div>${text}</div></div>`
  request().then((r) => {
    const n = Array.isArray(r) ? r.length : (r.pages ? r.pages.length : 0)
    show(true, kind === 'search' && r.unknownWords.length ? `answered, "${esc(r.unknownWords.join(', '))}" is not in the pages and ${r.searchedInstead ? 'the search used "' + esc(r.searchedInstead) + '" instead' : 'no close word was found'}` : `answered safely with ${n} result(s)`)
  }).catch((err) => show(false, 'handled, the server refused with a clear message: <b>' + esc(err.message) + '</b>'))
}
