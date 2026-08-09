import { AuthResponse, RegisterResponse } from '../entities/User';

export interface AuthRepository {
  login(username: string, password: string): Promise<AuthResponse>;
  register(username: string, password: string): Promise<RegisterResponse>;
}
