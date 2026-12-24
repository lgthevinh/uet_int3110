import { send } from '../api/RestClient';
import type { Account, ProblemDetail } from '../api/types';

/** Boundary of the login use case. */
export class LoginBoundary {
  constructor(
    private displayResult: (account: Account) => void,
    private displayError: (error: ProblemDetail) => void,
  ) {}

  submitCredentials(username: string, password: string) {
    return send<Account>('POST', '/auth/login', { username, password }).then(this.displayResult, this.displayError);
  }
}
