export interface AuthResponse {
  accessToken: string;
  refreshToken: string;
  userId: number;
  orgId: number;
  role: string;
  name: string;
}

export interface AuthUser {
  userId: number;
  orgId: number;
  role: string;
  name: string;
}
