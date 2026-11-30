import { Link, Navigate, Route, Routes, useNavigate } from 'react-router-dom';
import { getToken, getUser, logout } from './api';
import { ChangePassword, ForgotPassword, Login, Register } from './pages/Auth.jsx';
import Dashboard from './pages/Dashboard.jsx';
import Products from './pages/Products.jsx';
import ProductDetail from './pages/ProductDetail.jsx';

function Protected({ children }) {
  return getToken() ? children : <Navigate to="/login" replace />;
}

function Layout({ children }) {
  const nav = useNavigate();
  const user = getUser();

  return (
    <>
      <header className="nav">
        <Link to="/" className="brand">🔧 FixTrack</Link>
        <nav>
          <Link to="/">Dashboard</Link>
          <Link to="/products">Products</Link>
        </nav>
        <div className="grow" />
        <span className="muted">{user?.name}</span>
        <Link to="/change-password" className="btn ghost">Change Password</Link>
        <button className="btn ghost" onClick={() => { logout(); nav('/login'); }}>Logout</button>
      </header>
      <main className="container">{children}</main>
    </>
  );
}

export default function App() {
  return (
    <Routes>
      <Route path="/login" element={<Login />} />
      <Route path="/register" element={<Register />} />
      <Route path="/forgot-password" element={<ForgotPassword />} />
      <Route path="/change-password" element={<Protected><Layout><ChangePassword /></Layout></Protected>} />
      <Route path="/" element={<Protected><Layout><Dashboard /></Layout></Protected>} />
      <Route path="/products" element={<Protected><Layout><Products /></Layout></Protected>} />
      <Route path="/products/:id" element={<Protected><Layout><ProductDetail /></Layout></Protected>} />
      <Route path="*" element={<Navigate to="/" replace />} />
    </Routes>
  );
}
