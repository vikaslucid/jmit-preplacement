import { createContext, useCallback, useContext, useEffect, useMemo, useState } from 'react';
import { api, tokenStore } from './api.js';

// Holds "who is logged in" for the whole app. Screens read it with useAuth().
const AuthContext = createContext(null);

export function AuthProvider({ children }) {
  const [user, setUser] = useState(null);
  const [loading, setLoading] = useState(Boolean(tokenStore.get())); // only wait if a saved token exists

  // On first load, turn a saved token back into a user.
  useEffect(() => {
    if (!tokenStore.get()) return;
    api.me()
      .then(setUser)
      .catch(() => tokenStore.set(null))
      .finally(() => setLoading(false));
  }, []);

  // The API client announces when a token stops working.
  useEffect(() => {
    const onExpired = () => setUser(null);
    window.addEventListener('auth-expired', onExpired);
    return () => window.removeEventListener('auth-expired', onExpired);
  }, []);

  const accept = useCallback((response) => {
    tokenStore.set(response.token);
    setUser(response.user);
    return response.user;
  }, []);

  const value = useMemo(() => ({
    user,
    loading,
    login: async (email, password, expectedRole) => {
      const response = await api.login(email, password);
      // The role picker on the login page is a convenience: a wrong pick is explained, not silently accepted.
      if (expectedRole && response.user.role !== expectedRole) {
        const names = { STUDENT: 'Student', FACULTY: 'Mentor', HOD: 'Admin', VIEWER: 'HOD' };
        throw new Error(`This is an account for the ${names[response.user.role]} role. Please choose "${names[response.user.role]}" above and log in again.`);
      }
      return accept(response);
    },
    refresh: async () => accept(await api.refresh()),
    reload: async () => setUser(await api.me()),
    logout: () => { tokenStore.set(null); setUser(null); },
  }), [user, loading, accept]);

  return <AuthContext.Provider value={value}>{children}</AuthContext.Provider>;
}

export function useAuth() {
  return useContext(AuthContext);
}
