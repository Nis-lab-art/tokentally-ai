/**
 * Models tab: every price with provider, tier and sort filters, and a model card for one model.
 *
 * @author Abhinav Pandey
 * @author Nishan Giri
 */
import { $, esc, get, state } from './api.js'
import { PROVIDERS, TIERS, fail, priceTable, reaction, size, suggest, tag } from './ui.js'

PROVIDERS.forEach((p) => $('mProvider').add(new Option(p, p)))
$('mTier').add(new Option('all tiers', '')); TIERS.forEach((t) => $('mTier').add(new Option(t, t))); $('mTier').value = 'standard'

/** Loads the price table with the chosen filters. */
export function loadModels() {
  get(`/models?provider=${$('mProvider').value}&tier=${$('mTier').value}`).then((rows) => {
    const sort = $('mSort').value
    rows.sort((a, b) => {
      if (sort === 'model') return a.model.localeCompare(b.model)
      const x = a[sort] < 0 ? Infinity : a[sort], y = b[sort] < 0 ? Infinity : b[sort]
      return sort === 'contextWindow' ? y - x : x - y
    })
    $('mCount').textContent = rows.length + ' rows'
    $('mTable').innerHTML = rows.length ? priceTable(rows, true) : reaction('ok', 'No model matches this filter', 'That provider has no prices on this tier. Choose another tier or provider.')
  }).catch(fail)
}
;['mProvider', 'mTier', 'mSort'].forEach((id) => $(id).onchange = loadModels)
$('mTable').onclick = (e) => { if (e.target.dataset.model) openCard(e.target.dataset.model) }

/** Shows the card of one model, or "did you mean" when it does not exist. */
function openCard(id) {
  get('/models/' + encodeURIComponent(id)).then((c) => {
    if (!c.length) {
      return suggest(id).then((alt) => {
        $('card').innerHTML = reaction('ok', 'No model called "' + esc(id) + '"', 'It is not in the ' + state.totalPrices + ' prices we crawled.' + (alt.length ? ' Did you mean ' + alt.map((a) => '<a class="link mx-1" data-open="' + esc(a) + '">' + esc(a) + '</a>').join('') + '?' : ''))
      })
    }
    $('card').innerHTML = `<div class="relative rounded-lg border-2 border-primary bg-card p-5 mb-4 mt-1 shadow-sm">
      <button class="absolute right-3 top-2 text-xl text-muted-foreground hover:text-foreground" id="closeCard">×</button>
      <h3 class="font-semibold">${esc(c[0].model)} ${tag(c[0].provider)}</h3>
      <p class="text-sm my-2 text-muted-foreground">${[c[0].contextWindow > 0 ? `context window <b class="text-foreground">${size(c[0].contextWindow)}</b>` : '', c[0].maxOutput > 0 ? `max output <b class="text-foreground">${size(c[0].maxOutput)}</b>` : '', `<a class="link" href="${esc(c[0].sourceUrl)}" target="_blank" rel="noreferrer">source</a>`].filter(Boolean).join(' · ')}</p>
      ${priceTable(c, false, true)}</div>`
    $('closeCard').onclick = () => $('card').innerHTML = ''
  }).catch((err) => { $('card').innerHTML = reaction('rejected', 'The model card was refused', esc(err.message)) })
}
$('card').onclick = (e) => { if (e.target.dataset.open) openCard(e.target.dataset.open) }
