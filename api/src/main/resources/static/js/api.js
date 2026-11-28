/**
 * Talks to the Spring Boot api, plus the two helpers every tab needs: find an element by id and
 * escape text before it goes into innerHTML.
 *
 * @author Abhinav Pandey
 * @author Nishan Giri
 */

/** The element with this id. */
export const $ = (id) => document.getElementById(id)

/** Escapes text so it can go into innerHTML. Use it on every value from the server or the user. */
export const esc = (s) => String(s ?? '').replace(/[&<>"]/g, (c) => ({ '&': '&amp;', '<': '&lt;', '>': '&gt;', '"': '&quot;' }[c]))

/**
 * Calls the api: a GET when there is no data, a JSON POST when there is. A failed answer becomes
 * an Error with the server's message; error.field names the form field when there is one.
 */
export async function call(path, data) {
  let res
  try {
    res = await fetch('/api' + path, data === undefined ? {} : {
      method: 'POST', headers: { 'Content-Type': 'application/json' }, body: JSON.stringify(data) })
  } catch (e) {
    throw new Error('cannot reach the server. Is it running? Start it with ./run.sh web (or run.bat web on Windows)')
  }
  const body = await res.json().catch(() => ({}))
  if (!res.ok) {
    const err = new Error(body.error || 'the server answered with an error (' + res.status + ')')
    err.field = body.field
    throw err
  }
  return body
}

/** A GET call. */
export const get = (path) => call(path)

/** Page state shared by the tabs. totalPrices comes from /api/stats. */
export const state = { totalPrices: 0 }
