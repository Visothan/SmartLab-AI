import React, { createContext, useContext, useState, useCallback } from 'react';
import axiosClient from '../api/axiosClient';

const AuthContext = createContext(null);

export function AuthProvider({ children }) {
  const [user, setUser] = useState(() => {
    try {
      const raw = localStorage.getItem('smartlab_user');
      return raw ? JSON.parse(raw) : null;
    } catch {
      return null;
    }
  });

  const [token, setToken] = useState(() => localStorage.getItem('smartlab_token'));

  const login = useCallback(async (email, password) => {
    const { data } = await axiosClient.post('/api/auth/login', { email, password });
    const payload = data.data;
    const userObj = {
      userId: payload.userId,
      name: payload.name,
      email: payload.email,
      role: payload.role,
      departmentId: payload.departmentId,
      departmentCode: payload.departmentCode,
    };
    localStorage.setItem('smartlab_token', payload.token);
    if (payload.refreshToken) {
      localStorage.setItem('smartlab_refresh_token', payload.refreshToken);
    }
    localStorage.setItem('smartlab_user', JSON.stringify(userObj));
    setToken(payload.token);
    setUser(userObj);
    return userObj;
  }, []);

  const logout = useCallback(async () => {
    try {
      if (localStorage.getItem('smartlab_token')) {
        await axiosClient.post('/api/auth/logout');
      }
    } catch {
      // Clear local session regardless of network errors
    } finally {
      localStorage.removeItem('smartlab_token');
      localStorage.removeItem('smartlab_refresh_token');
      localStorage.removeItem('smartlab_user');
      setToken(null);
      setUser(null);
    }
  }, []);

  return (
    <AuthContext.Provider value={{ user, token, isAuthenticated: Boolean(token && user), login, logout }}>
      {children}
    </AuthContext.Provider>
  );
}

export function useAuth() {
  const ctx = useContext(AuthContext);
  if (!ctx) throw new Error('useAuth must be used inside AuthProvider');
  return ctx;
}
