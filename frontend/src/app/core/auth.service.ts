import { Injectable, signal } from '@angular/core';
import Keycloak from 'keycloak-js';
import { environment } from '../../environments/environment';

interface TokenClaims {
  email?: string;
}

@Injectable({ providedIn: 'root' })
export class AuthService {
  private readonly issuer = new URL(environment.keycloakIssuer);
  private readonly realm = this.issuer.pathname.split('/').filter(Boolean).at(-1) ?? 'shop';
  private readonly keycloak = new Keycloak({
    url: this.issuer.origin,
    realm: this.realm,
    clientId: environment.clientId
  });

  readonly authenticated = signal(false);
  readonly email = signal('');

  async initialize(): Promise<void> {
    await this.keycloak.init({
      onLoad: 'check-sso',
      pkceMethod: 'S256',
      silentCheckSsoRedirectUri: `${window.location.origin}/silent-check-sso.html`,
      checkLoginIframe: false
    });
    this.syncState();
  }

  async login(): Promise<void> {
    await this.keycloak.login({ redirectUri: window.location.href });
  }

  async logout(): Promise<void> {
    await this.keycloak.logout({ redirectUri: window.location.origin });
  }

  async getValidToken(): Promise<string | undefined> {
    if (!this.keycloak.authenticated) {
      return undefined;
    }
    await this.keycloak.updateToken(30);
    this.syncState();
    return this.keycloak.token;
  }

  private syncState(): void {
    this.authenticated.set(this.keycloak.authenticated ?? false);
    this.email.set((this.keycloak.tokenParsed as TokenClaims | undefined)?.email ?? '');
  }
}
