import { useEffect, useState } from 'react';
import { send } from './api/RestClient';
import type { Account, ProblemDetail } from './api/types';
import { InternshipRegistrationPage } from './pages/InternshipRegistrationPage';
import { LoginPage } from './pages/LoginPage';

const ROLE_NAMES = {
  ACADEMIC_SUPERVISOR: 'Giảng viên hướng dẫn',
  INTERNSHIP_COORDINATOR: 'Cán bộ phụ trách',
};

export function App() {
  const [account, setAccount] = useState<Account | null>();
  const [error, setError] = useState<ProblemDetail>();

  // Also makes the server issue the CSRF token needed to sign in.
  const loadAccount = () =>
    send<Account>('GET', '/auth/me').then(setAccount, (problem: ProblemDetail) => {
      setAccount(null);
      setError(problem.status === 401 ? undefined : problem);
    });

  useEffect(() => {
    loadAccount();
  }, []);

  const logout = () =>
    send('POST', '/auth/logout').then(() => {
      window.location.hash = '';
      return loadAccount();
    }, setError);

  if (account === undefined) {
    return null;
  }
  if (account === null) {
    return <LoginPage initialError={error} onLogin={setAccount} />;
  }
  return (
    <>
      <header className="topbar">
        <h1>Đăng ký thực tập</h1>
        <span>{account.username}</span>
        <button onClick={logout}>Đăng xuất</button>
      </header>
      <main>
        {error && (
          <p className="error" role="alert">
            {error.detail}
          </p>
        )}
        {account.role === 'STUDENT' ? <InternshipRegistrationPage /> : <h2>{ROLE_NAMES[account.role]}</h2>}
      </main>
    </>
  );
}
