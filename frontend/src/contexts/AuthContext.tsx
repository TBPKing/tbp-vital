
import {
  createContext,
  useCallback,
  useContext,
  useEffect,
  useState,
  type ReactNode,
} from 'react';
import { Platform } from 'react-native';
import * as SecureStore from 'expo-secure-store';

import { apiRequest } from '@/api/client';

type AuthResponse = {
  accessToken: string;
  tokenType: string;
  userId: number;
  email: string;
  displayName: string;
};

type AuthSession = {
  accessToken: string;
  tokenType: string;
  userId: number;
  email: string;
  displayName: string;
};

type AuthContextType = {
  session: AuthSession | null;
  isLoading: boolean;
  signIn: (email: string, password: string) => Promise<void>;
  updateDisplayName: (displayName: string) => Promise<void>;
  signOut: () => Promise<void>;
};

const SESSION_KEY = 'tbp-vital-session';

const AuthContext = createContext<AuthContextType | undefined>(undefined);

type AuthProviderProps = {
  children: ReactNode;
};

export function AuthProvider({ children }: AuthProviderProps) {
  const [session, setSession] = useState<AuthSession | null>(null);
  const [isLoading, setIsLoading] = useState(true);

  useEffect(() => {
    async function restoreSession() {
      try {
        if (Platform.OS !== 'web') {
          const storedSession = await SecureStore.getItemAsync(SESSION_KEY);

          if (storedSession) {
            const parsedSession = JSON.parse(storedSession) as AuthSession;

            if (parsedSession.accessToken) {
              setSession({
                ...parsedSession,
                displayName: parsedSession.displayName ||
                  parsedSession.email?.split('@')[0] || 'Utilizator',
              });
            }
          }
        }
      } catch {
        if (Platform.OS !== 'web') {
          await SecureStore.deleteItemAsync(SESSION_KEY);
        }
      } finally {
        setIsLoading(false);
      }
    }

    void restoreSession();
  }, []);

  const signIn = useCallback(
    async (email: string, password: string) => {
      const response = await apiRequest<AuthResponse>(
        '/api/auth/login',
        {
          method: 'POST',
          body: JSON.stringify({ email, password }),
        }
      );

      const newSession: AuthSession = {
        accessToken: response.accessToken,
        tokenType: response.tokenType,
        userId: response.userId,
        email: response.email,
        displayName: response.displayName || response.email.split('@')[0],
      };

      if (Platform.OS !== 'web') {
        await SecureStore.setItemAsync(
          SESSION_KEY,
          JSON.stringify(newSession)
        );
      }

      setSession(newSession);
    },
    []
  );

  const updateDisplayName = useCallback(
    async (displayName: string) => {
      if (!session) return;

      const updatedSession = { ...session, displayName };
      setSession(updatedSession);

      if (Platform.OS !== 'web') {
        await SecureStore.setItemAsync(
          SESSION_KEY,
          JSON.stringify(updatedSession)
        );
      }
    },
    [session]
  );

  const signOut = useCallback(async () => {
    setSession(null);

    if (Platform.OS !== 'web') {
      await SecureStore.deleteItemAsync(SESSION_KEY);
    }
  }, []);

  return (
    <AuthContext.Provider
      value={{
        session,
        isLoading,
        signIn,
        updateDisplayName,
        signOut,
      }}
    >
      {children}
    </AuthContext.Provider>
  );
}

export function useAuth() {
  const context = useContext(AuthContext);

  if (!context) {
    throw new Error('useAuth trebuie folosit în interiorul AuthProvider.');
  }

  return context;
}
