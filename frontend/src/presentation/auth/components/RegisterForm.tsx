import { useForm } from 'react-hook-form';
import { zodResolver } from '@hookform/resolvers/zod';
import { z } from 'zod';
import { useAuth } from '../hooks/useAuth';

const registerSchema = z.object({
  username: z.string().min(3, 'Mínimo 3 caracteres').max(50, 'Máximo 50 caracteres'),
  password: z.string().min(8, 'Mínimo 8 caracteres'),
});

type RegisterFormData = z.infer<typeof registerSchema>;

export function RegisterForm() {
  const { register: registerUser, isRegisterLoading, registerError } = useAuth();
  const {
    register,
    handleSubmit,
    formState: { errors },
  } = useForm<RegisterFormData>({
    resolver: zodResolver(registerSchema),
  });

  const onSubmit = (data: RegisterFormData) => {
    registerUser(data.username, data.password);
  };

  return (
    <form onSubmit={handleSubmit(onSubmit)} noValidate>
      <div>
        <label htmlFor="register-username">Usuário</label>
        <input
          id="register-username"
          type="text"
          autoComplete="username"
          aria-invalid={!!errors.username}
          aria-describedby={errors.username ? 'register-username-error' : undefined}
          {...register('username')}
        />
        {errors.username && (
          <span id="register-username-error" role="alert">
            {errors.username.message}
          </span>
        )}
      </div>

      <div>
        <label htmlFor="register-password">Senha</label>
        <input
          id="register-password"
          type="password"
          autoComplete="new-password"
          aria-invalid={!!errors.password}
          aria-describedby={errors.password ? 'register-password-error' : undefined}
          {...register('password')}
        />
        {errors.password && (
          <span id="register-password-error" role="alert">
            {errors.password.message}
          </span>
        )}
      </div>

      {registerError && (
        <div role="alert" aria-live="assertive">
          {registerError.message}
        </div>
      )}

      <button type="submit" disabled={isRegisterLoading}>
        {isRegisterLoading ? 'Registrando...' : 'Registrar'}
      </button>
    </form>
  );
}
