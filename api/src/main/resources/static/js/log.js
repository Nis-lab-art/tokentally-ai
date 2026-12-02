/**
 * Backend log at the bottom of the page: every request the server handled and how it worked the
 * answer out (spell check, index lookups, ranking scores, cost formula, crawl progress).
 *
 * @author Abhinav Pandey
 * @author Nishan Giri
 */
import { $, get, esc } from './api.js'

let last = 0
let lines = []

function poll() {
  get('/log?after=' + last).then((found) => {
    if (!found.length) return
    for (const n of found) {
      const [num, time, ...text] = n.split('|')
      last = Math.max(last, Number(num))
      lines.push(`<span class="text-muted-foreground">${esc(time)}</span>  ${esc(text.join('|'))}`)
    }
    lines = lines.slice(-300)
    const box = $('logLines')
    box.innerHTML = lines.join('\n')
    box.scrollTop = box.scrollHeight
  }).catch(() => {})
}

$('logClear').onclick = () => { lines = []; $('logLines').innerHTML = '' }
setInterval(poll, 1200)
poll()
