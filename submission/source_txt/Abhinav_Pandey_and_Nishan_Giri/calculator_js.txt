/**
 * Cost calculator tab: sends the workload form to /api/recommend and shows the cheapest models
 * per month. It runs when the tab opens and when a value changes. A wrong value is marked under its
 * field.
 *
 * @author Abhinav Pandey
 * @author Nishan Giri
 */
import { $, call, esc } from './api.js'
import { PROVIDERS, clearFail, clearFieldErrors, fail, fieldError, reaction, size, tag } from './ui.js'

PROVIDERS.forEach((p) => document.querySelector('select[name=provider]').add(new Option(p, p)))

const calcForm = $('calcForm')
let autoRun = false // true while the run was not started by the button, so the cursor stays where it is

// the heading over the results says which workload the list is for
function title(text) { $('picksTitle').textContent = text || 'Cheapest per month' }

const money2 = (v) => '$' + v.toFixed(2)
const breakdown = (p) => `input ${money2(p.cost.input)} · cached ${money2(p.cost.cached)} · output ${money2(p.cost.output)}${p.price.contextWindow > 0 ? ' · context ' + size(p.price.contextWindow) : ''}`
const why = (p) => esc(p.why) + (p.cost.longPrices ? ', long context prices' : '')

// the cheapest model, big
function bestCard(p) {
  return `<div class="rounded-lg border border-primary ring-2 ring-primary bg-card p-5 mb-4 shadow-sm">
    <div class="text-xs font-medium text-muted-foreground mb-2">Best pick</div>
    <div class="flex flex-wrap items-baseline gap-x-3 gap-y-1">
      <b class="text-2xl tracking-tight">${esc(p.price.model)}</b>${tag(p.price.provider)}
      <span class="ml-auto text-3xl font-bold tabular-nums">${money2(p.cost.total)}<span class="text-sm font-normal text-muted-foreground"> / month</span></span>
    </div>
    <div class="text-sm text-muted-foreground mt-1">${why(p)}</div>
    <div class="text-xs text-muted-foreground mt-3">${breakdown(p)}</div></div>`
}

// every other model: its price, how much more than the cheapest, and a bar against the dearest one shown
function row(p, rank, best, max) {
  const more = p.cost.total - best.cost.total
  return `<div class="flex gap-3.5 mb-2.5 p-4 rounded-lg border bg-card shadow-sm">
    <div class="w-4 font-semibold text-muted-foreground">${rank}</div>
    <div class="flex-1 min-w-0">
      <div class="flex gap-2.5 items-center flex-wrap"><b>${esc(p.price.model)}</b>${tag(p.price.provider)}
        <span class="text-sm text-muted-foreground">${why(p)}</span>
        <span class="ml-auto text-right"><span class="font-semibold text-lg tabular-nums">${money2(p.cost.total)}</span>
          <span class="block text-xs text-muted-foreground">${more < 0.005 ? 'same as the cheapest' : '+' + money2(more) + ' more'}</span></span></div>
      <div class="h-1.5 bg-muted rounded-full my-2.5 overflow-hidden"><div class="h-full bg-primary rounded-full" style="width:${Math.max(2, p.cost.total / max * 100)}%"></div></div>
      <div class="text-xs text-muted-foreground">${breakdown(p)}</div>
    </div></div>`
}

calcForm.onsubmit = (e) => {
  e.preventDefault(); clearFail(); clearFieldErrors(e.target)
  const keepFocus = autoRun ? document.activeElement : null
  autoRun = false
  const f = new FormData(e.target)
  const form = Object.fromEntries(f.entries()); form.batchOk = e.target.batchOk.checked; form.skipFree = e.target.skipFree.checked
  call('/recommend', form).then((picks) => {
    if (!picks.length) { title(); return $('picks').innerHTML = reaction('ok', 'No model fits these limits', 'Nothing was broken. The program found no model under this budget or with this context window, and it does not guess a context window for models that do not list one. Try a bigger budget or a smaller context.') }
    title('Cheapest for ' + form.inputPerDay.trim() + ' in + ' + form.outputPerDay.trim() + ' out per day')
    const best = picks[0]
    const max = picks[picks.length - 1].cost.total || 1
    $('picks').innerHTML = bestCard(best) + picks.slice(1).map((p, i) => row(p, i + 2, best, max)).join('')
  }).catch((err) => { title(); err.field ? fieldError(e.target, err.field, err.message) : fail(err); $('picks').innerHTML = ''; keepFocus?.focus() })
}

// the list follows the form: a change (leaving a field, a tick, a pick) runs it again
calcForm.onchange = () => { autoRun = true; calcForm.requestSubmit() }

// show the answer for the values already in the form when the tab opens
autoRun = true
calcForm.requestSubmit()
