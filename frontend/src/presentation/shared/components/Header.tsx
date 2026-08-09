import { useAuth } from '../../auth/hooks/useAuth';

interface HeaderProps {
  onToggleSidebar: () => void;
}

export function Header({ onToggleSidebar }: HeaderProps) {
  const { user, logout } = useAuth();

  return (
    <header
      style={{
        display: 'flex',
        alignItems: 'center',
        justifyContent: 'space-between',
        padding: '0.75rem 1rem',
        borderBottom: '1px solid #e2e8f0',
        backgroundColor: '#fff',
      }}
    >
      <div style={{ display: 'flex', alignItems: 'center' }}>
        <button
          type="button"
          onClick={onToggleSidebar}
          aria-label="Alternar menu lateral"
          style={{
            background: 'none',
            border: 'none',
            cursor: 'pointer',
            fontSize: '1.25rem',
            padding: '0.25rem 0.5rem',
          }}
        >
          ☰
        </button>
        <span style={{ marginLeft: '0.75rem', fontWeight: 600, fontSize: '1.1rem' }}>
          RAG Chatbot
        </span>
      </div>
      <div style={{ display: 'flex', alignItems: 'center', gap: '0.75rem' }}>
        {user && (
          <span style={{ fontSize: '0.875rem', color: '#4a5568' }}>
            {user.username}
          </span>
        )}
        <button
          type="button"
          onClick={logout}
          aria-label="Sair da conta"
          style={{
            background: 'none',
            border: '1px solid #e2e8f0',
            borderRadius: '0.25rem',
            cursor: 'pointer',
            fontSize: '0.875rem',
            padding: '0.25rem 0.75rem',
            color: '#4a5568',
          }}
        >
          Sair
        </button>
      </div>
    </header>
  );
}
