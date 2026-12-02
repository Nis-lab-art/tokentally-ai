/**
 * Starts the page: the header numbers and the tab bar. Each tab lives in its own module; a tab
 * that needs data loads it the first time it is opened.
 *
 * @author Abhinav Pandey
 * @author Nishan Giri
 */
import { $, get, state } from './api.js'
import { clearFail, fail } from './ui.js'
import './calculator.js'
import './search.js'
import './experiments.js'
import { loadModels } from './models.js'
import { runCompare } from './compare.js'
import { loadHistory } from './history.js'
import { loadInsights } from './insights.js'
import { loadErrors } from './errors.js'
import './log.js'

// the Error handling and Experiments tabs are hidden for now. To show them again add
// ['errors', 'Error handling'] and ['experiments', 'Experiments'] at the end of this list
const TABS = [['calculator', 'Cost calculator'], ['search', 'Search'], ['models', 'Models'], ['compare', 'Compare'], ['history', 'Price history'], ['insights', 'Insights']]
const FIRST_OPEN = { models: loadModels, compare: runCompare, history: loadHistory, insights: loadInsights, errors: loadErrors }
const loaded = {}

function show(id) {
  clearFail()
  document.querySelectorAll('.tab').forEach((s) => s.classList.toggle('hidden', s.id !== id))
  $('tabs').innerHTML = TABS.map(([t, label]) => `<button data-tab="${t}" class="tab-trigger" ${t === id ? 'data-active' : ''}>${label}</button>`).join('')
  if (!loaded[id]) { loaded[id] = true; FIRST_OPEN[id]?.() }
}
$('tabs').onclick = (e) => { if (e.target.dataset.tab) show(e.target.dataset.tab) }

get('/stats').then((s) => {
  state.totalPrices = s.prices
  $('stats').innerHTML = [['prices', s.prices], ['pages', s.pages], ['words', s.words]]
    .map(([k, v]) => `<span class="badge bg-card"><b class="text-foreground mr-1">${v}</b> ${k}</span>`).join('')
}).catch(() => fail(new Error('the api is not running, start it with ./run.sh web')))

show('calculator')
