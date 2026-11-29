import { createContext, useCallback, useContext, useEffect, useMemo, useState } from "react";
import type { ReactNode } from "react";
import { api, clearTokens, hasAccessToken, saveTokens } from "../api/client";
import type { Tokens, User } from "../api/types";

interface AuthContextValue {
  user: User | null;
  loading: boolean;
  sessionExpired: boolean;
  signIn(email: string, password: string): Promise<void>;
  signUp(payload: { email: string; password: string; firstName: string; lastName: string }): Promise<void>;
  signOut(): Promise<void>;
}

const AuthContext = createContext<AuthContextValue | null>(null);

export function AuthProvider({ children }: { children: ReactNode }) {
  const [user, setUser] = useState<User | null>(null);
  const [loading, setLoading] = useState(true);
  const [sessionExpired, setSessionExpired] = useState(false);

  useEffect(() => {
    function handleSessionExpired() {
      setUser(null);
      setSessionExpired(true);
      setLoading(false);
    }
    window.addEventListener("opm:session-expired", handleSessionExpired);
    return () => window.removeEventListener("opm:session-expired", handleSessionExpired);
  }, []);

  const hydrateUser = useCallback(async () => {
    if (!hasAccessToken()) {
      setLoading(false);
      return;
    }
    try {
      setUser(await api.get<User>("/auth/me"));
    } catch {
      clearTokens();
      setUser(null);
    } finally {
      setLoading(false);
    }
  }, []);

  useEffect(() => {
    void hydrateUser();
  }, [hydrateUser]);

  const signIn = useCallback(async (email: string, password: string) => {
    const tokens = await api.post<Tokens>("/auth/login", { email, password });
    saveTokens(tokens.accessToken, tokens.refreshToken);
    setUser(tokens.user);
    setSessionExpired(false);
  }, []);

  const signUp = useCallback(async (payload: {
    email: string;
    password: string;
    firstName: string;
    lastName: string;
  }) => {
    await api.post<User>("/auth/register", payload);
    await signIn(payload.email, payload.password);
  }, [signIn]);

  const signOut = useCallback(async () => {
    try {
      await api.post<void>("/auth/logout");
    } finally {
      clearTokens();
      setUser(null);
      setSessionExpired(false);
    }
  }, []);

  const value = useMemo(
    () => ({ user, loading, sessionExpired, signIn, signUp, signOut }),
    [user, loading, sessionExpired, signIn, signUp, signOut],
  );
  return <AuthContext.Provider value={value}>{children}</AuthContext.Provider>;
}

export function useAuth() {
  const context = useContext(AuthContext);
  if (!context) throw new Error("useAuth must be used within AuthProvider");
  return context;
}
