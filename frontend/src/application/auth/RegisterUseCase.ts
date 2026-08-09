import { AuthRepository } from '../../domain/contracts/AuthRepository';
import { RegisterResponse } from '../../domain/entities/User';
import { authRepository } from '../../infrastructure/repositories/AuthRepositoryImpl';

export class RegisterUseCase {
  constructor(private readonly authRepository: AuthRepository) {}

  async execute(username: string, password: string): Promise<RegisterResponse> {
    return this.authRepository.register(username, password);
  }
}

export const registerUseCase = new RegisterUseCase(authRepository);
