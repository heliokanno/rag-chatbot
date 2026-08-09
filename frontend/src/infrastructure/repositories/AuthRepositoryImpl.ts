import { AuthRepository } from '../../domain/contracts/AuthRepository';
import { AuthResponse, RegisterResponse } from '../../domain/entities/User';
import { httpClient } from '../http/httpClient';

export class AuthRepositoryImpl implements AuthRepository {
  async login(username: string, password: string): Promise<AuthResponse> {
    return httpClient.post<AuthResponse>('/api/auth/login', { username, password });
  }

  async register(username: string, password: string): Promise<RegisterResponse> {
    return httpClient.post<RegisterResponse>('/api/auth/register', { username, password });
  }
}

export const authRepository = new AuthRepositoryImpl();
