import { AuthRepository } from '../../domain/contracts/AuthRepository';
import { AuthResponse } from '../../domain/entities/User';
import { authRepository } from '../../infrastructure/repositories/AuthRepositoryImpl';

export class LoginUseCase {
  constructor(private readonly authRepository: AuthRepository) {}

  async execute(username: string, password: string): Promise<AuthResponse> {
    return this.authRepository.login(username, password);
  }
}

export const loginUseCase = new LoginUseCase(authRepository);
