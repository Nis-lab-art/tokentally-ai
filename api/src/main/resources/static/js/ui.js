/**
 * Pieces of the page that several tabs share: toasts, field errors, the price table and the
 * "how the program reacted" box.
 *
 * @author Abhinav Pandey
 * @author Nishan Giri
 */
import { $, esc, get } from './api.js'

export const PROVIDERS = ['openai', 'gemini', 'anthropic', 'zai', 'xai']
export const TIERS = ['standard', 'batch', 'flex', 'priority', 'fast']
export const MEMBER_COLOR = { 'Nishan Giri': '#d97757', 'Abhinav Pandey': '#10a37f', 'Shrijana Karki': '#4285f4', 'Aakriti Mainali': '#8b5cf6', 'Khem Raj Adhikari': '#71717a', 'shared parts': '#52525b' }

/** Shows a message in the corner that goes away by itself. */
export function fail(e) {
  const t = document.createElement('div')
  t.className = 'alert alert-warn shadow-lg'
  t.innerHTML = '<span class="mt-0.5">⚠️</span><div class="flex-1"><b class="block">That did not work</b>' + esc(e.message) + '</div><button class="text-lg leading-none opacity-60 hover:opacity-100">×</button>'
  t.querySelector('button').onclick = () => t.remove()
  $('toasts').appendChild(t)
  setTimeout(() => t.remove(), 8000)
}

/** Removes every message in the corner. */
export const clearFail = () => { $('toasts').innerHTML = '' }

const FIELD_ERROR = ['!border-destructive', '!ring-2', '!ring-destructive/30']

/** Removes the field error marks of a form. */
export function clearFieldErrors(form) {
  form.querySelectorAll('.ferr').forEach((p) => p.remove())
  form.querySelectorAll('.inp').forEach((i) => i.classList.remove(...FIELD_ERROR))
}

/** Marks one input of a form and says what is wrong under it. */
export function fieldError(form, name, msg) {
  const el = form.elements[name]
  if (!el) return fail(new Error(msg))
  const d = el.closest('details'); if (d) d.open = true
  el.classList.add(...FIELD_ERROR)
  const p = document.createElement('p')
  p.className = 'ferr col-span-2 text-xs text-destructive -mt-2 mb-3'
  p.textContent = msg
  el.closest('label').insertAdjacentElement('afterend', p)
  el.focus()
}

/** A price in dollars per million tokens: "free", "–" when not listed. */
export const money = (v) => (v === undefined || v === null || v < 0) ? '–' : v === 0 ? 'free' : '$' + Math.round(v * 10000) / 10000

/** A token amount like 128K or 1.05M. */
export const size = (n) => (!n || n < 0) ? '–' : n >= 1000000 ? Math.round(n / 10000) / 100 + 'M' : Math.round(n / 1000) + 'K'

/** A provider name with its colour dot. */
export const tag = (p) => `<span class="dot ${esc(p)} text-xs text-muted-foreground">${esc(p)}</span>`

/** One table layout for model prices, used on every tab. pickable makes the model names links. */
export function priceTable(rows, pickable, flat) {
  const head = ['model', 'provider', 'tier', 'input', 'cached', 'output', 'long input', 'context', 'notes']
  const num = [3, 4, 5, 6, 7]
  return `<div class="${flat ? 'overflow-x-auto' : 'table-wrap'}"><table class="w-full text-[13px]">
    <thead><tr>${head.map((h, i) => `<th class="th ${num.includes(i) ? '!text-right' : ''}">${h}</th>`).join('')}</tr></thead><tbody>
    ${rows.map((p) => `<tr class="transition-colors hover:bg-muted/50">
      <td class="td">${pickable ? `<a class="link" data-model="${esc(p.model)}">${esc(p.model)}</a>` : esc(p.model)}</td>
      <td class="td">${tag(p.provider)}</td><td class="td">${esc(p.tier)}</td>
      <td class="td text-right tabular-nums">${money(p.input)}</td><td class="td text-right tabular-nums">${money(p.cachedInput)}</td>
      <td class="td text-right tabular-nums">${money(p.output)}</td><td class="td text-right tabular-nums">${money(p.longInput)}</td>
      <td class="td text-right tabular-nums">${size(p.contextWindow)}</td>
      <td class="td text-xs text-muted-foreground max-w-[260px] truncate" title="${esc(p.notes)}">${esc(p.notes)}</td></tr>`).join('')}
    </tbody></table></div>`
}

/**
 * A box that says how the program reacted: "ok" (answered safely, mint) or "rejected" (refused
 * with a reason, amber).
 */
export function reaction(kind, title, text) {
  const rejected = kind === 'rejected'
  return `<div class="alert mb-3 ${rejected ? 'alert-warn' : 'alert-ok'}">
    <span>${rejected ? '🛡️' : '✅'}</span><div><b class="block">${title}</b>${text}${rejected ? '<div class="text-xs mt-1 opacity-70">Handled: the program refused the input with this message and nothing crashed.</div>' : ''}</div></div>`
}

/** Words that start like the typed name, for "did you mean". Model ids (with a digit) come first. */
export function suggest(name) {
  const prefix = String(name).trim().slice(0, Math.max(2, Math.min(6, String(name).trim().length - 1)))
  if (prefix.length < 2) return Promise.resolve([])
  return get('/complete?prefix=' + encodeURIComponent(prefix)).then((w) => { const ids = w.filter((x) => /\d/.test(x)); return (ids.length ? ids : w).slice(0, 4) }).catch(() => [])
}
