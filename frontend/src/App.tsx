import { QueryClient, QueryClientProvider } from '@tanstack/react-query';
import { Routes, Route } from 'react-router-dom';
import { AuthProvider } from './presentation/auth/components/AuthProvider';
import { ProtectedRoute } from './presentation/shared/hooks/useProtectedRoute';
import { Layout } from './presentation/shared/components/Layout';
import { LoginPage } from './presentation/auth/pages/LoginPage';
import { HomePage } from './presentation/home/pages/HomePage';

const queryClient = new QueryClient();

function App() {
  return (
    <QueryClientProvider client={queryClient}>
      <AuthProvider>
        <Routes>
          <Route path="/" element={<LoginPage />} />
          <Route element={<ProtectedRoute />}>
            <Route element={<Layout />}>
              <Route path="/home" element={<HomePage />} />
            </Route>
          </Route>
        </Routes>
      </AuthProvider>
    </QueryClientProvider>
  );
}

export default App;
