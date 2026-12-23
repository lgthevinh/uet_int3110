import type { ProblemDetail } from './types';

/** Sends a request to the server; rejects with a ProblemDetail when it fails. */
export async function send<T>(method: 'GET' | 'POST', path: string, body?: object): Promise<T> {
  const headers: Record<string, string> = {};
  const csrfToken = document.cookie.match(/(?:^|; )XSRF-TOKEN=([^;]*)/)?.[1];
  if (method !== 'GET' && csrfToken) {
    headers['X-XSRF-TOKEN'] = csrfToken;
  }
  const isForm = body instanceof FormData;
  if (body && !isForm) {
    headers['Content-Type'] = 'application/json';
  }

  let response: Response;
  try {
    response = await fetch(`/api${path}`, { method, headers, body: isForm ? body : body && JSON.stringify(body) });
  } catch {
    throw problem(0, 'The server cannot be reached');
  }
  const isJson = response.headers.get('Content-Type')?.includes('json');
  const data = isJson ? await response.json() : undefined;
  if (response.ok) {
    return data;
  }
  // An expired session: reloading brings the login form back.
  if (response.status === 401 && !path.startsWith('/auth/')) {
    window.location.reload();
  }
  throw problem(response.status, data?.detail ?? `The request failed with status ${response.status}`);
}

/** Builds a multipart request with a JSON part and files. */
export function multipart(partName: string, part: object, files: File[]): FormData {
  const form = new FormData();
  form.append(partName, new Blob([JSON.stringify(part)], { type: 'application/json' }));
  files.forEach((file) => form.append('files', file));
  return form;
}

function problem(status: number, detail: string): ProblemDetail {
  return { status, detail };
}
