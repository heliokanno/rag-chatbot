import { createContext, useContext, useState, useEffect, useCallback } from 'react';
import { useMutation } from '@tanstack/react-query';
import { useNavigate } from 'react-router-dom';
import { User } from '../../../domain/entities/User';
import { loginUseCase } from '../../../application/auth/LoginUseCase';
import { registerUseCase } from '../../../application/auth/RegisterUseCase';
import { getToken, setToken, removeToken } from '../../../infrastructure/http/httpClient';

interface AuthContextValue {
  user: User | null;
  token: string | null;
  isAuthenticated: boolean;
  login: (username: string, password: string) => void;
  register: (username: string, password: string) => void;
  logout: () => void;
  isLoginLoading: boolean;
  isRegisterLoading: boolean;
  loginError: Error | null;
  registerError: Error | null;
}

export const AuthContext = createContext<AuthContextValue | null>(null);

export function useAuthProvider() {
  const navigate = useNavigate();
  const [user, setUser] = useState<User | null>(null);
  const [token, setTokenState] = useState<string | null>(getToken());

  useEffect(() => {
    const storedToken = getToken();
    if (storedToken) {
      setTokenState(storedToken);
      const storedUsername = localStorage.getItem('auth_username');
      if (storedUsername) {
        setUser({ username: storedUsername });
      }
    }
  }, []);

  const loginMutation = useMutation({
    mutationFn: ({ username, password }: { username: string; password: string }) =>
      loginUseCase.execute(username, password),
    onSuccess: (data) => {
      setToken(data.token);
      setTokenState(data.token);
      setUser({ username: data.username });
      localStorage.setItem('auth_username', data.username);
      navigate('/home');
    },
  });

  const registerMutation = useMutation({
    mutationFn: ({ username, password }: { username: string; password: string }) =>
      registerUseCase.execute(username, password),
    onSuccess: (_data, variables) => {
      loginMutation.mutate({ username: variables.username, password: variables.password });
    },
  });

  const logout = useCallback(() => {
    removeToken();
    setTokenState(null);
    setUser(null);
    localStorage.removeItem('auth_username');
    navigate('/');
  }, [navigate]);

  const login = useCallback(
    (username: string, password: string) => {
      loginMutation.mutate({ username, password });
    },
    [loginMutation]
  );

  const register = useCallback(
    (username: string, password: string) => {
      registerMutation.mutate({ username, password });
    },
    [registerMutation]
  );

  return {
    user,
    token,
    isAuthenticated: !!token,
    login,
    register,
    logout,
    isLoginLoading: loginMutation.isPending,
    isRegisterLoading: registerMutation.isPending,
    loginError: loginMutation.error,
    registerError: registerMutation.error,
  };
}

export function useAuth(): AuthContextValue {
  const context = useContext(AuthContext);
  if (!context) {
    throw new Error('useAuth must be used within an AuthProvider');
  }
  return context;
}
