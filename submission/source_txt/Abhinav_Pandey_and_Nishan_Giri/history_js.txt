/**
 * Price history tab: prices that moved and models that are new since tracking started, plus a
 * clearly marked made-up example of a price change.
 *
 * @author Abhinav Pandey
 * @author Nishan Giri
 */
import { $, esc, get } from './api.js'
import { fail, money, tag } from './ui.js'

function historyTable(heads, rows) {
  return `<div class="table-wrap"><table class="w-full text-[13px]">
    <thead><tr>${heads.map((h) => `<th class="th">${h}</th>`).join('')}</tr></thead><tbody>${rows.join('')}</tbody></table></div>`
}

function changeTable(rows) {
  const arrow = (a, b, pct) => `${money(a)} → <b>${money(b)}</b> ${pct ? `<span class="font-medium ${pct < 0 ? 'text-secondary-foreground' : 'text-destructive'}">${pct > 0 ? '+' : ''}${pct}%</span>` : ''}`
  return historyTable(['date', 'model', 'provider', 'tier', 'input', 'output'], rows.map((c) => `<tr><td class="td">${esc(c.after.date)}</td><td class="td">${esc(c.after.model)}</td><td class="td">${tag(c.after.provider)}</td><td class="td">${esc(c.after.tier)}</td>
    <td class="td">${arrow(c.before.input, c.after.input, c.inputPercent)}</td><td class="td">${arrow(c.before.output, c.after.output, c.outputPercent)}</td></tr>`))
}

/** Loads the price changes and the new models. */
export function loadHistory() {
  Promise.all([get('/history/changes'), get('/history/new')]).then(([changes, added]) => {
    let html = changes.length ? '<h3 class="h">Prices that moved</h3>' + changeTable(changes)
      : '<div class="empty !p-10">no price has changed since tracking started<br><span class="text-xs">"Read the pricing pages again" on the About the data tab checks for new prices</span></div>'
    if (added.length) html += '<h3 class="h mt-6">New since tracking started</h3>' + historyTable(['date', 'model', 'provider', 'tier', 'input', 'output'], added.map((e) => `<tr><td class="td">${esc(e.date)}</td><td class="td">${esc(e.model)}</td><td class="td">${tag(e.provider)}</td><td class="td">${esc(e.tier)}</td><td class="td">${money(e.input)}</td><td class="td">${money(e.output)}</td></tr>`))
    html += '<button id="histExample" class="btn btn-secondary mt-5">Show me an example of a price change</button><div id="histDemo" class="mt-4"></div>'
    $('histOut').innerHTML = html
    $('histExample').onclick = showHistoryExample
  }).catch(fail)
}

// takes two real prices and pretends they moved. nothing is saved
function showHistoryExample() {
  get('/models?tier=standard').then((rows) => {
    const picks = [['gpt-6.2-astra', 0.75], ['claude-opus-5-5', 1.1]].map(([id, factor]) => [rows.find((r) => r.model === id), factor]).filter(([m]) => m)
    const round = (v) => Math.round(v * 10000) / 10000
    const example = picks.map(([m, f]) => ({ after: { date: 'example', model: m.model, provider: m.provider, tier: m.tier, input: round(m.input * f), output: round(m.output * f) },
      before: m, inputPercent: Math.round((f - 1) * 100), outputPercent: Math.round((f - 1) * 100) }))
    $('histDemo').innerHTML = '<div class="alert alert-warn my-3"><div><b>Example only.</b> These two changes are made up to show how the tab looks. They are not real prices and nothing is saved.</div></div>' + changeTable(example)
  }).catch(fail)
}
