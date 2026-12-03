/**
 * Models tab: every price with provider, tier and sort filters, and a model card for one model
 * with what its official pricing page says about it.
 *
 * @author Abhinav Pandey
 * @author Nishan Giri
 */
import { $, esc, get, state } from './api.js'
import { PROVIDERS, TIERS, fail, priceTable, reaction, size, suggest, tag } from './ui.js'

PROVIDERS.forEach((p) => $('mProvider').add(new Option(p, p)))
$('mTier').add(new Option('all tiers', '')); TIERS.forEach((t) => $('mTier').add(new Option(t, t))); $('mTier').value = 'standard'

// free models and price warnings come from their own lists, filtered here by provider and tier
const VIEW_NOTE = {
  free: 'Models you can use without paying, on the tiers where they are free.',
  warnings: 'Prices that will change, limited-time offers and models that are being retired. Check these before you build on them.'
}

/** Loads the price table with the chosen view and filters. */
export function loadModels() {
  const view = $('mView').value, provider = $('mProvider').value, tier = $('mTier').value
  $('mViewNote').textContent = VIEW_NOTE[view] || ''
  $('mViewNote').classList.toggle('hidden', !view)
  const list = view ? get('/' + view).then((rows) => rows.filter((p) => (!provider || p.provider === provider) && (!tier || p.tier === tier)))
    : get(`/models?provider=${provider}&tier=${tier}`)
  list.then((rows) => {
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
;['mView', 'mProvider', 'mTier', 'mSort'].forEach((id) => $(id).onchange = () => { $('card').innerHTML = ''; loadModels() })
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
      ${priceTable(c, false, true)}<div id="cardFacts"></div></div>`
    $('closeCard').onclick = () => $('card').innerHTML = ''
    pageFacts(c[0].model, c[0].sourceUrl)
  }).catch((err) => { $('card').innerHTML = reaction('rejected', 'The model card was refused', esc(err.message)) })
}
$('card').onclick = (e) => { if (e.target.dataset.open) openCard(e.target.dataset.open) }

/**
 * Adds what the official pages say to the open card: the pages that name the model most, counted
 * with Boyer-Moore and KMP (frequency count), and the price notes found with regex on its pricing
 * page (long prompt limits, dated prices, limited-time free offers). Shows nothing when there is
 * nothing to say.
 */
function pageFacts(model, url) {
  Promise.all([
    get('/frequency?word=' + encodeURIComponent(model)).catch(() => []),
    get('/patterns?url=' + encodeURIComponent(url)).catch(() => ({}))
  ]).then(([counted, found]) => {
    if (!$('cardFacts')) return
    const facts = []
    const longLimits = Object.keys(found['long context thresholds'] || {})
    if (longLimits.length) facts.push('Long prompts have their own price: ' + longLimits.slice(0, 3).map(esc).join(', ') + '.')
    const dated = Object.keys(found['dated prices'] || {})
    if (dated.length) facts.push('Prices with a date: ' + dated.slice(0, 3).map(esc).join(', ') + '.')
    if ((found['free offers'] || {})['limited-time free']) facts.push('The pricing page has limited-time free offers, so some prices may go up later.')
    // the pages that name the model most come first
    const pages = counted.slice().sort((a, b) => b.boyerMoore - a.boyerMoore).slice(0, 3)
    let html = ''
    if (facts.length) {
      html += `<div class="note"><b class="block mb-1">Price notes from the pricing page</b>
        <ul class="list-disc pl-5 space-y-0.5">${facts.map((f) => `<li>${f}</li>`).join('')}</ul></div>`
    }
    if (pages.length) {
      html += `<p class="text-sm font-medium mt-3 mb-1">Read more about ${esc(model)}</p><ul class="text-sm leading-7">${pages.map((p) => `<li>
        <a class="link" href="${esc(p.url)}" target="_blank" rel="noreferrer">${esc(p.url.replace('https://', ''))}</a>
        <span class="text-xs text-muted-foreground">named ${p.boyerMoore} time(s)</span></li>`).join('')}</ul>`
    }
    $('cardFacts').innerHTML = html
  })
}
