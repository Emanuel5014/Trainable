// The paired browser as the phone last described it (name and permissions), for pages that offer edits.

let current = null;

export function setSession(session) { current = session; }

/** The browser may change data (it was paired with read and edit). */
export function canEdit() { return !!(current && current.browser && current.browser.canEdit); }
