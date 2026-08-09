import { Navigate, Outlet } from 'react-router-dom';
import { useAuth } from '../../auth/hooks/useAuth';

/**
 * Hook that checks authentication state and returns whether the user
 * is allowed to access protected routes.
 */
export function useProtectedRoute() {
  const { isAuthenticated } = useAuth();
  return { isAuthenticated };
}

/**
 * Route guard component that redirects unauthenticated users to the login page.
 * Used as a layout route element in React Router to protect nested routes.
 */
export function ProtectedRoute() {
  const { isAuthenticated } = useProtectedRoute();

  if (!isAuthenticated) {
    return <Navigate to="/" replace />;
  }

  return <Outlet />;
}
