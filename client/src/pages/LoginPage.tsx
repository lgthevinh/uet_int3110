import { useState, type FormEvent } from 'react';
import type { Account, ProblemDetail } from '../api/types';
import { LoginBoundary } from '../boundary/LoginBoundary';

interface Props {
  initialError?: ProblemDetail;
  onLogin: (account: Account) => void;
}

export function LoginPage({ initialError, onLogin }: Props) {
  const [username, setUsername] = useState('');
  const [password, setPassword] = useState('');
  const [error, displayError] = useState(initialError);
  const [busy, setBusy] = useState(false);

  const boundary = new LoginBoundary(onLogin, displayError);

  async function signIn(event: FormEvent) {
    event.preventDefault();
    setBusy(true);
    await boundary.submitCredentials(username, password);
    setBusy(false);
  }

  return (
    <div className="login">
      <h1>Internship registration</h1>
      <form onSubmit={signIn}>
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
