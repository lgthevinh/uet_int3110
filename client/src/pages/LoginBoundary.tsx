import { useState, type FormEvent } from 'react';
import { send } from '../api/RestClient';
import type { Account, ProblemDetail } from '../api/types';

interface Props {
  initialError?: ProblemDetail;
  onLogin: (account: Account) => void;
}

export function LoginBoundary({ initialError, onLogin }: Props) {
  const [username, setUsername] = useState('');
  const [password, setPassword] = useState('');
  const [error, displayError] = useState(initialError);
  const [busy, setBusy] = useState(false);

  async function requestLogin(event: FormEvent) {
    event.preventDefault();
    setBusy(true);
    try {
      onLogin(await send<Account>('POST', '/auth/login', { username, password }));
    } catch (problem) {
      displayError(problem as ProblemDetail);
      setBusy(false);
    }
  }

  return (
    <div className="login">
      <h1>Internship registration</h1>
      <form onSubmit={requestLogin}>
        <h2>Sign in</h2>
        <label>
          Username
          <input
            value={username}
            onChange={(e) => setUsername(e.target.value)}
            autoComplete="username"
            autoFocus
            required
          />
        </label>
        <label>
          Password
          <input
            type="password"
            value={password}
            onChange={(e) => setPassword(e.target.value)}
            autoComplete="current-password"
            required
          />
        </label>
        {error && (
          <p className="error" role="alert">
            {error.detail}
          </p>
        )}
        <button className="primary" disabled={busy}>
          Sign in
        </button>
      </form>
    </div>
  );
}
