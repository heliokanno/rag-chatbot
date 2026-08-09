import { NavLink } from 'react-router-dom';
import { useMediaQuery } from '../hooks/useMediaQuery';

interface SidebarProps {
  isOpen: boolean;
}

export function Sidebar({ isOpen }: SidebarProps) {
  const isMobile = useMediaQuery('(max-width: 767px)');

  if (!isOpen) {
    return null;
  }

  const sidebarStyle: React.CSSProperties = {
    width: '240px',
    borderRight: '1px solid #e2e8f0',
    padding: '1rem',
    backgroundColor: '#f8fafc',
    ...(isMobile
      ? {
          position: 'fixed',
          top: 0,
          left: 0,
          bottom: 0,
          zIndex: 50,
          boxShadow: '2px 0 8px rgba(0, 0, 0, 0.15)',
        }
      : {}),
  };

  const overlayStyle: React.CSSProperties = {
    position: 'fixed',
    inset: 0,
    backgroundColor: 'rgba(0, 0, 0, 0.3)',
    zIndex: 40,
  };

  const linkStyle: React.CSSProperties = {
    textDecoration: 'none',
    color: '#334155',
    display: 'block',
    padding: '0.5rem 0.75rem',
    borderRadius: '0.25rem',
  };

  const activeLinkStyle: React.CSSProperties = {
    ...linkStyle,
    backgroundColor: '#e2e8f0',
    fontWeight: 600,
  };

  return (
    <>
      {isMobile && <div style={overlayStyle} aria-hidden="true" />}
      <aside style={sidebarStyle} aria-label="Menu lateral">
        <nav aria-label="Menu principal">
          <ul style={{ listStyle: 'none', margin: 0, padding: 0 }}>
            <li>
              <NavLink
                to="/home"
                style={({ isActive }) => (isActive ? activeLinkStyle : linkStyle)}
              >
                Home
              </NavLink>
            </li>
          </ul>
        </nav>
      </aside>
    </>
  );
}
