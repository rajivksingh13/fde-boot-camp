// Signs a person in and keeps the token in the memory of this page, never in localStorage.
// For the training, every person has the same password. The pages for the team use it, so that you can change the person quickly.
const tokens = {};

async function signIn(person, password = 'pizza') {
  const response = await fetch('/login', {
    method: 'POST',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify({ person, password })
  });
  if (!response.ok) throw new Error(response.status === 401 ? 'wrong name or password' : response.status === 429 ? 'too many sign-ins, please wait a moment' : 'the login is not available');
  return tokens[person] = (await response.json()).token;
}

/**
 * Like fetch, but as this person. If the token is too old, it signs in again, once.
 * @param again false for a customer: only the customer knows the password, so the page has to ask
 */
async function fetchAs(person, url, options, again = true) {
  const send = token => fetch(url, { ...options, headers: { ...options.headers, Authorization: 'Bearer ' + token } });
  const response = await send(tokens[person] ?? await signIn(person));
  return response.status === 401 && again ? send(await signIn(person)) : response;
}

/** What is written in a token. Everybody can read it, but nobody can change it without breaking the signature. */
function contentOf(token) {
  const bytes = Uint8Array.from(atob(token.split('.')[1].replaceAll('-', '+').replaceAll('_', '/')), letter => letter.charCodeAt(0));
  return JSON.parse(new TextDecoder().decode(bytes));
}
