// src/AuthContext.jsx
import { createContext, useContext, useEffect, useState } from "react";
import api from "./api"; // 🔗 Axios instance pointing to backend (http://localhost:8085/api etc.)
import { ROLES, PERMISSIONS } from "./rbacConstants";

const AuthContext = createContext(null);

function normalizeRole(raw) {
  if (!raw) return null;
  return String(raw).toUpperCase();
}

export function AuthProvider({ children }) {
  const [user, setUser] = useState(null); // {id, name, email, role}

  useEffect(() => {
    let current = true;
    const expire = () => { current = false; setUser(null); };
    window.addEventListener("session-ended", expire);
    api.get("/auth/me").then(({data}) => {if (current) setUser(data)}).catch(() => {});
    return () => {current=false;window.removeEventListener("session-ended", expire)};
  }, []);

  async function login(email,password) {
    try {
      await api.post("/auth/login",new URLSearchParams({email,password}));
      const {data}=await api.get("/auth/me");
      setUser(data);
    } catch {
      throw new Error("Unable to sign in. Check your credentials or try again later.");
    }
  }

  async function logout(){
    try {await api.post("/auth/logout");setUser(null)}
    catch {window.alert("Sign-out could not be confirmed. Close this browser session.")}
  }

  function hasRole(role) {
    if (!user || !role) return false;
    return normalizeRole(user.role) === normalizeRole(role);
  }

  function hasAnyRole(roles = []) {
    if (!user || !Array.isArray(roles) || roles.length === 0) return false;
    const userRole = normalizeRole(user.role);
    return roles.map(normalizeRole).includes(userRole);
  }

  function can(action) {
    const allowed = PERMISSIONS[action];
    if (!allowed) return false;
    return hasAnyRole(allowed);
  }

  return (
    <AuthContext.Provider
      value={{ user, login, logout, hasRole, hasAnyRole, can, ROLES }}
    >
      {children}
    </AuthContext.Provider>
  );
}

export function useAuth() {
  return useContext(AuthContext);
}
