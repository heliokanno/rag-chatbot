export interface User {
  username: string;
}

export interface AuthResponse {
  token: string;
  username: string;
}

export interface RegisterResponse {
  id: number;
  username: string;
}
