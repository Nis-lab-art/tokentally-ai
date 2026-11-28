/**
 * Cost calculator tab: sends the workload form to /api/recommend and shows the cheapest models
 * per month. A wrong value is marked under its field.
 *
 * @author Abhinav Pandey
 * @author Nishan Giri
 */
import { $, call, esc } from './api.js'
import { PROVIDERS, clearFail, clearFieldErrors, fail, fieldError, reaction, size, tag } from './ui.js'

PROVIDERS.forEach((p) => document.querySelector('select[name=provider]').add(new Option(p, p)))

$('calcForm').onsubmit = (e) => {
  e.preventDefault(); clearFail(); clearFieldErrors(e.target)
  const f = new FormData(e.target)
  const form = Object.fromEntries(f.entries()); form.batchOk = e.target.batchOk.checked; form.skipFree = e.target.skipFree.checked
  call('/recommend', form).then((picks) => {
    if (!picks.length) return $('picks').innerHTML = reaction('ok', 'No model fits these limits', 'Nothing was broken. The program found no model under this budget or with this context window, and it does not guess a context window for models that do not list one. Try a bigger budget or a smaller context.')
    const max = picks[picks.length - 1].cost.total || 1
    $('picks').innerHTML = picks.map((p, i) => `<div class="flex gap-3.5 mb-2.5 p-4 rounded-lg border bg-card shadow-sm ${i === 0 ? 'border-primary ring-2 ring-primary' : ''}">
      <div class="w-4 font-semibold text-muted-foreground">${i + 1}</div>
      <div class="flex-1 min-w-0">
        <div class="flex gap-2.5 items-center flex-wrap"><b>${esc(p.price.model)}</b>${tag(p.price.provider)}
          <span class="text-sm text-muted-foreground">${esc(p.why)}${p.cost.longPrices ? ', long context prices' : ''}</span>
          <span class="ml-auto font-semibold text-lg tabular-nums">$${p.cost.total.toFixed(2)}</span></div>
        <div class="h-1.5 bg-muted rounded-full my-2.5 overflow-hidden"><div class="h-full bg-primary rounded-full" style="width:${Math.max(2, p.cost.total / max * 100)}%"></div></div>
        <div class="text-xs text-muted-foreground">input $${p.cost.input.toFixed(2)} · cached $${p.cost.cached.toFixed(2)} · output $${p.cost.output.toFixed(2)}${p.price.contextWindow > 0 ? ' · context ' + size(p.price.contextWindow) : ''}</div>
      </div></div>`).join('')
  }).catch((err) => { err.field ? fieldError(e.target, err.field, err.message) : fail(err); $('picks').innerHTML = '' })
}
