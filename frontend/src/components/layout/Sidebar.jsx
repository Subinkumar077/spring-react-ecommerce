import { NavLink } from 'react-router-dom';
import { Package, ClipboardList, Warehouse, LogOut } from 'lucide-react';
import { useAuth } from '../../auth/AuthProvider';

const BASE_URL = import.meta.env.VITE_API_BASE_URL || 'http://localhost:9000';

const navItems = [
  { to: '/products', label: 'Products', Icon: Package },
  { to: '/orders', label: 'Orders', Icon: ClipboardList },
  { to: '/inventory', label: 'Inventory', Icon: Warehouse },
];

export default function Sidebar({ onClose, isOpen }) {
  const { user, logout } = useAuth();

  return (
    <aside className={`sidebar${isOpen ? ' sidebar-open' : ''}`} aria-label="Main navigation">
      {/* Branding */}
      <div className="sidebar-header">
        <div className="brand" aria-label="stack.">
          stack<span className="brand-period">.</span>
        </div>
        <div className="sidebar-workspace-label">Service Workspace</div>
      </div>

      {/* Navigation */}
      <nav className="sidebar-nav">
        <div className="sidebar-nav-label">Services</div>
        {navItems.map(({ to, label, Icon }) => (
          <NavLink
            key={to}
            to={to}
            className={({ isActive }) =>
              `sidebar-nav-item${isActive ? ' active' : ''}`
            }
            onClick={onClose}
          >
            <Icon size={15} strokeWidth={1.75} aria-hidden="true" />
            {label}
          </NavLink>
        ))}
      </nav>

      {/* Footer */}
      <div className="sidebar-footer">
        <div className="sidebar-footer-label">API Gateway</div>
        <div className="sidebar-gateway-info">{BASE_URL}</div>
        <div className="sidebar-user">
          <span className="sidebar-username" title={user?.name}>
            {user?.name || 'User'}
          </span>
          <button
            className="sidebar-logout-btn"
            onClick={logout}
            aria-label="Log out"
          >
            <LogOut size={13} strokeWidth={2} />
          </button>
        </div>
      </div>
    </aside>
  );
}
