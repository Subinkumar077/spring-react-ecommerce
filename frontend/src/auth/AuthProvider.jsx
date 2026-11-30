import { createContext, useContext, useEffect, useRef, useState } from 'react';
import keycloak from './keycloak';
import { setApiTokenProvider } from '../api/apiClient';

const AuthContext = createContext(null);

export function AuthProvider({ children }) {
  const [authState, setAuthState] = useState({
    initialized: false,
    authenticated: false,
    user: null,
    error: null,
  });
  const initCalled = useRef(false);

  useEffect(() => {
    setApiTokenProvider(async () => {
      if (!keycloak.authenticated) return null;
      await keycloak.updateToken(30);
      return keycloak.token || null;
    });
    if (initCalled.current) return;
    initCalled.current = true;

    keycloak
      .init({
        onLoad: 'login-required',
        pkceMethod: 'S256',
        checkLoginIframe: false,
        redirectUri: `${window.location.origin}/products`,
      })
      .then((authenticated) => {
        const user = authenticated
          ? {
              username: keycloak.tokenParsed?.preferred_username || keycloak.tokenParsed?.sub || 'User',
              name: keycloak.tokenParsed?.name || keycloak.tokenParsed?.preferred_username || 'User',
            }
          : null;

        setAuthState({ initialized: true, authenticated, user, error: null });

        // Proactive token refresh: refresh 60s before expiry
        if (authenticated) {
          keycloak.onTokenExpired = () => {
            keycloak.updateToken(60).catch(() => {
              keycloak.login();
            });
          };
        }
      })
      .catch((err) => {
        console.error('Keycloak init failed:', err);
        setAuthState({
          initialized: true,
          authenticated: false,
          user: null,
          error: 'Authentication service unavailable. Please refresh.',
        });
      });
  }, []);

  const logout = () => {
    keycloak.logout({
      redirectUri: window.location.origin,
    });
  };

  const getToken = async () => {
    try {
      await keycloak.updateToken(30);
      return keycloak.token;
    } catch {
      keycloak.login();
      throw new Error('Your session has expired. Sign in again to continue.');
    }
  };

  return (
    <AuthContext.Provider value={{ ...authState, logout, getToken }}>
      {children}
    </AuthContext.Provider>
  );
}

export function useAuth() {
  const ctx = useContext(AuthContext);
  if (!ctx) throw new Error('useAuth must be used inside AuthProvider');
  return ctx;
}
