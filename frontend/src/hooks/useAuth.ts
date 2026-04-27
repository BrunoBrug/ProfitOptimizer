import { useMutation } from "@tanstack/react-query";
import { useNavigate } from "react-router-dom";
import { authApi } from "../lib/api";
import type { AuthResponse } from "../types/auth";

function persistAuth(data: AuthResponse) {
  localStorage.setItem("accessToken", data.accessToken);
  localStorage.setItem("refreshToken", data.refreshToken);
  localStorage.setItem("userId", String(data.userId));
  localStorage.setItem("orgId", String(data.orgId));
  localStorage.setItem("name", data.name);
}

export function useLogin() {
  const navigate = useNavigate();
  return useMutation({
    mutationFn: authApi.login,
    onSuccess: (data: AuthResponse) => {
      persistAuth(data);
      navigate("/dashboard");
    },
  });
}

export function useRegister() {
  const navigate = useNavigate();
  return useMutation({
    mutationFn: authApi.register,
    onSuccess: (data: AuthResponse) => {
      persistAuth(data);
      navigate("/dashboard");
    },
  });
}

export function useLogout() {
  const navigate = useNavigate();
  return () => {
    localStorage.clear();
    navigate("/login");
  };
}

export function isAuthenticated(): boolean {
  return !!localStorage.getItem("accessToken");
}
