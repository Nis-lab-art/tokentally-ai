/**
 * Compare tab: models picked as chips from a list that filters while you type, shown side by side
 * with the cheapest one named.
 *
 * @author Abhinav Pandey
 * @author Nishan Giri
 */
import { $, esc, get } from './api.js'
import { clearFail, fail, money, priceTable, reaction, suggest, tag } from './ui.js'

/** Compares the models in the hidden cmpText field. */
export function runCompare() {
  clearFail(); renderCmpChips()
  const names = $('cmpText').value.split(',').map((n) => n.trim()).filter(Boolean)
  get('/compare?ids=' + encodeURIComponent($('cmpText').value)).then(async (rows) => {
    const found = new Set(rows.map((r) => r.model))
    const missing = names.filter((n) => !found.has(n.toLowerCase()))
    $('cmpBest').innerHTML = ''
    if (rows.length) {
      const best = rows.reduce((a, b) => (a.input + a.output <= b.input + b.output ? a : b))
      $('cmpBest').innerHTML = `cheapest for input plus output: <b class="text-foreground">${esc(best.model)}</b>`
    }
    let note = ''
    for (const m of missing) {
      const alt = await suggest(m)
      note += reaction('ok', 'No model called "' + esc(m) + '"', 'The others are shown anyway.' + (alt.length ? ' Did you mean ' + alt.map((a) => esc(a)).join(', ') + '?' : ''))
    }
    $('cmpTable').innerHTML = note + (rows.length ? priceTable(rows) : '')
  }).catch((err) => { $('cmpBest').innerHTML = ''; $('cmpTable').innerHTML = reaction('rejected', 'The comparison was refused', esc(err.message)) })
}

// model picker: chosen models are chips, the list below filters while you type
let cmpAll = [], cmpActive = 0
get('/models?tier=standard').then((rows) => { cmpAll = rows; renderCmpChips() }).catch(() => {})
const cmpNames = () => $('cmpText').value.split(',').map((n) => n.trim()).filter(Boolean)

function renderCmpChips() {
  const names = cmpNames()
  $('cmpChips').innerHTML = names.map((n, i) => {
    const m = cmpAll.find((r) => r.model === n.toLowerCase())
    const look = m || !cmpAll.length ? 'bg-muted' : 'border-transparent bg-warning text-warning-foreground'
    return `<span class="inline-flex items-center gap-1.5 pl-2.5 pr-1.5 py-1 rounded-md border text-sm ${look}">${m ? `<span class="dot ${esc(m.provider)} -mr-1.5"></span>` : ''}${esc(n)}<button type="button" data-remove="${i}" aria-label="remove ${esc(n)}" class="px-1 text-muted-foreground hover:text-destructive">×</button></span>`
  }).join('')
  $('cmpAdd').placeholder = names.length ? 'add a model…' : 'pick the models to compare…'
}

const cmpMatches = () => {
  const q = $('cmpAdd').value.trim().toLowerCase()
  const chosen = new Set(cmpNames().map((n) => n.toLowerCase()))
  return cmpAll.filter((r) => !chosen.has(r.model) && (r.model.includes(q) || r.provider.includes(q)))
}
function renderCmpList() {
  const found = cmpMatches()
  cmpActive = Math.max(0, Math.min(cmpActive, found.length - 1))
  $('cmpList').innerHTML = found.length ? found.map((r, i) => `<li data-add="${esc(r.model)}" class="menu-item flex items-center gap-3 ${i === cmpActive ? 'bg-accent text-accent-foreground' : ''}">
      <span class="flex-1">${esc(r.model)}</span>${tag(r.provider)}<span class="w-32 text-right text-xs text-muted-foreground tabular-nums">${money(r.input)} in · ${money(r.output)} out</span></li>`).join('')
    : '<li class="px-3 py-2 text-sm text-muted-foreground">no model matches, press Enter to check this name anyway</li>'
  $('cmpList').classList.remove('hidden')
  $('cmpList').children[cmpActive]?.scrollIntoView({ block: 'nearest' })
}
const closeCmpList = () => $('cmpList').classList.add('hidden')

function setCmp(names) {
  $('cmpText').value = names.join(', ')
  if (names.length) return runCompare()
  renderCmpChips(); $('cmpBest').innerHTML = ''; $('cmpTable').innerHTML = ''
}
function addCmp(text) {
  const names = cmpNames()
  text.split(',').map((n) => n.trim()).filter(Boolean).forEach((n) => { if (!names.some((x) => x.toLowerCase() === n.toLowerCase())) names.push(n) })
  if (names.length > 10) return fail(new Error('compare up to 10 models at a time, remove one first'))
  $('cmpAdd').value = ''; cmpActive = 0
  setCmp(names)
}

$('cmpBox').onclick = (e) => {
  const i = e.target.dataset.remove
  if (i !== undefined) { setCmp(cmpNames().filter((_, j) => j !== Number(i))); return closeCmpList() }
  $('cmpAdd').focus(); renderCmpList()
}
$('cmpAdd').onfocus = renderCmpList
$('cmpAdd').oninput = () => { cmpActive = 0; renderCmpList() }
$('cmpAdd').onblur = closeCmpList
$('cmpAdd').onkeydown = (e) => {
  if (e.key === 'ArrowDown' || e.key === 'ArrowUp') { e.preventDefault(); cmpActive += e.key === 'ArrowDown' ? 1 : -1; renderCmpList() }
  if (e.key === 'Escape') closeCmpList()
  if (e.key === 'Backspace' && !$('cmpAdd').value) { setCmp(cmpNames().slice(0, -1)); renderCmpList() }
}
// mousedown keeps the focus in the box, so several models can be picked one after another
$('cmpList').onmousedown = (e) => {
  e.preventDefault()
  const li = e.target.closest('[data-add]')
  if (li) { addCmp(li.dataset.add); renderCmpList() }
}
$('cmpForm').onsubmit = (e) => {
  e.preventDefault()
  const typed = $('cmpAdd').value.trim()
  if (!typed) return
  const pick = typed.includes(',') ? null : cmpMatches()[cmpActive]
  addCmp(pick ? pick.model : typed); closeCmpList()
}
