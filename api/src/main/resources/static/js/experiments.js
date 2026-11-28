/**
 * Experiments tab: each member's data structure or algorithm against the plain way, measured on
 * the real data. Lavender bars are ours, mint bars are the plain way.
 *
 * @author Abhinav Pandey
 * @author Nishan Giri
 */
import { $, esc, get } from './api.js'
import { MEMBER_COLOR, fail } from './ui.js'

$('expRun').onclick = () => {
  const b = $('expRun'); b.disabled = true; b.textContent = 'measuring…'
  get('/experiments').then((rows) => {
    let last = ''
    $('expOut').innerHTML = rows.map((r) => {
      const head = r.member !== last ? `<h4 class="pt-5 pb-1 flex items-center gap-2 text-sm font-semibold"><span class="w-2.5 h-2.5 rounded-full" style="background:${MEMBER_COLOR[r.member] || '#888'}"></span>${esc(r.member)}</h4>` : ''
      last = r.member
      const max = Math.max(r.aValue, r.bValue) || 1
      const bar = (label, v, color) => `<div class="flex items-center gap-3 text-xs"><div class="w-44 shrink-0 text-muted-foreground truncate" title="${esc(label)}">${esc(label)}</div><div class="flex-1 h-5 rounded-sm bg-muted overflow-hidden"><div class="h-full rounded-sm" style="width:${Math.max(1.5, v / max * 100)}%;background:${color}"></div></div><div class="w-24 text-right tabular-nums font-medium">${v.toLocaleString()}</div></div>`
      return head + `<div class="rounded-lg border bg-card p-4 mb-2.5 shadow-sm">
        <div class="text-xs text-muted-foreground">${esc(r.feature)}</div>
        <div class="font-semibold text-sm">${esc(r.title)}</div>
        <div class="text-xs text-muted-foreground mt-0.5 mb-3">${esc(r.question)}</div>
        <div class="space-y-1.5">${bar(r.aLabel, r.aValue, 'hsl(var(--chart-1))')}${bar(r.bLabel, r.bValue, 'hsl(var(--chart-2))')}</div>
        <div class="text-[11px] text-muted-foreground mt-1.5">${esc(r.unit)}</div>
        <div class="text-sm mt-2">${esc(r.takeaway)}</div></div>`
    }).join('')
  }).catch(fail).finally(() => { b.disabled = false; b.textContent = 'Run again' })
}
