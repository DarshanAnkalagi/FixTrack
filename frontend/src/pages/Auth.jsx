import { useRef, useState } from 'react';
import { Link, Navigate, useLocation, useNavigate } from 'react-router-dom';
import { api, logout, saveSession, SECURITY_QUESTIONS } from '../api';

const PASSWORD_RULES = [
  { id: 'len', label: 'At least 8 characters', test: (v) => v.length >= 8 },
  { id: 'upper', label: 'At least 1 uppercase letter (A-Z)', test: (v) => /[A-Z]/.test(v) },
  { id: 'lower', label: 'At least 1 lowercase letter (a-z)', test: (v) => /[a-z]/.test(v) },
  { id: 'digit', label: 'At least 1 number (0-9)', test: (v) => /[0-9]/.test(v) },
  { id: 'special', label: 'At least 1 special character (!@#$...)', test: (v) => /[^A-Za-z0-9\s]/.test(v) },
];

const isPasswordStrong = (v) => PASSWORD_RULES.every((r) => r.test(v));

function AuthShell({ title, subtitle, activeTab, children }) {
  return (
    <div className="auth-shell">
      <aside className="auth-hero">
        <div className="auth-logo">
          <span className="auth-logo-mark">🔧</span>
          <span>FixTrack</span>
        </div>
        <h1>Smart Warranty, Receipt &amp; Repair Vault</h1>
        <p className="auth-hero-sub">
          Keep every purchase receipt, live warranty countdown, and service history organized in one secure place.
        </p>
        <ul className="auth-features">
          <li>
            <strong>Live Warranty Tracking</strong>
            <span>Automatic expiry dates and 30-day expiring soon alerts.</span>
          </li>
          <li>
            <strong>Digital Receipt Vault</strong>
            <span>Secure PDF, PNG &amp; JPG invoice storage on your account.</span>
          </li>
          <li>
            <strong>Repair Spend Analytics</strong>
            <span>Spot products where repairs exceed 50% of purchase value.</span>
          </li>
          <li>
            <strong>Strong Account Security</strong>
            <span>BCrypt password hashing, password policy &amp; recovery verification.</span>
          </li>
        </ul>
        <div className="auth-hero-foot">Java 17 · Spring Security JWT · PostgreSQL</div>
      </aside>

      <section className="auth-panel">
        <div className="auth-card">
          {activeTab && (
            <div className="auth-tabs" role="tablist">
              <Link to="/login" className={activeTab === 'login' ? 'active' : ''}>Sign In</Link>
              <Link to="/register" className={activeTab === 'register' ? 'active' : ''}>Create Account</Link>
            </div>
          )}
          <div className="auth-header">
            <h2>{title}</h2>
            <p className="muted">{subtitle}</p>
          </div>
          {children}
        </div>
      </section>
    </div>
  );
}

function PasswordInput({ label, value, onChange, placeholder, autoComplete, rightLabel }) {
  const [show, setShow] = useState(false);
  return (
    <label>
      <div className="between">
        <span>{label}</span>
        {rightLabel}
      </div>
      <div className="pwd-wrap">
        <input
          type={show ? 'text' : 'password'}
          required
          value={value}
          onChange={onChange}
          placeholder={placeholder}
          autoComplete={autoComplete}
        />
        <button
          type="button"
          className="pwd-toggle"
          onClick={() => setShow((s) => !s)}
          aria-label={show ? 'Hide password' : 'Show password'}
        >
          {show ? 'Hide' : 'Show'}
        </button>
      </div>
    </label>
  );
}

function PasswordChecklist({ password }) {
  return (
    <ul className="pwd-rules" aria-label="Password requirements">
      {PASSWORD_RULES.map((r) => {
        const ok = r.test(password);
        return (
          <li key={r.id} className={ok ? 'ok' : ''}>
            <span>{ok ? '✓' : '○'}</span> {r.label}
          </li>
        );
      })}
    </ul>
  );
}

export function Login() {
  const nav = useNavigate();
  const loc = useLocation();
  const emailInputRef = useRef(null);
  const [email, setEmail] = useState(loc.state?.email ?? '');
  const [password, setPassword] = useState('');
  const [error, setError] = useState('');
  const [busy, setBusy] = useState(false);
  const notice = loc.state?.notice ?? '';

  async function submit(e) {
    e.preventDefault();
    setError('');
    setBusy(true);
    try {
      const res = await api.login({ email, password });
      saveSession(res);
      nav('/');
    } catch (err) {
      setError(err.message);
    } finally {
      setBusy(false);
    }
  }

  async function goForgotPassword() {
    setError('');
    if (!email.trim()) {
      setError('Enter your registered email address above, then click Forgot password.');
      emailInputRef.current?.focus();
      return;
    }
    setBusy(true);
    try {
      const res = await api.securityQuestion({ email: email.trim() });
      nav('/forgot-password', { state: { email: res.email, question: res.question } });
    } catch (err) {
      setError(err.message);
    } finally {
      setBusy(false);
    }
  }

  return (
    <AuthShell
      title="Welcome back"
      subtitle="Sign in to manage your warranties, receipts, and repairs."
      activeTab="login"
    >
      <form className="form" onSubmit={submit}>
        {notice && <div className="success-box">{notice}</div>}
        <label>
          Email address
          <input
            ref={emailInputRef}
            type="email"
            required
            autoComplete="email"
            placeholder="you@example.com"
            value={email}
            onChange={(e) => setEmail(e.target.value)}
          />
        </label>
        <PasswordInput
          label="Password"
          value={password}
          onChange={(e) => setPassword(e.target.value)}
          placeholder="Enter your password"
          autoComplete="current-password"
          rightLabel={
            <button type="button" className="link-btn small" disabled={busy} onClick={goForgotPassword}>
              Forgot password?
            </button>
          }
        />
        {error && <div className="error">{error}</div>}
        <button className="btn auth-submit" disabled={busy}>
          {busy ? 'Please wait…' : 'Sign In'}
        </button>
        <p className="muted center small">
          New to FixTrack? <Link to="/register">Create an account</Link>
        </p>
      </form>
    </AuthShell>
  );
}

export function Register() {
  const nav = useNavigate();
  const [name, setName] = useState('');
  const [email, setEmail] = useState('');
  const [password, setPassword] = useState('');
  const [securityQuestion, setSecurityQuestion] = useState(SECURITY_QUESTIONS[0].value);
  const [securityAnswer, setSecurityAnswer] = useState('');
  const [error, setError] = useState('');
  const [busy, setBusy] = useState(false);

  async function submit(e) {
    e.preventDefault();
    if (!isPasswordStrong(password)) {
      setError('Please meet all password strength requirements below.');
      return;
    }
    if (securityAnswer.trim().length < 2) {
      setError('Please provide a security answer (at least 2 characters).');
      return;
    }
    setError('');
    setBusy(true);
    try {
      const res = await api.register({
        name,
        email,
        password,
        securityQuestion,
        securityAnswer,
      });
      saveSession(res);
      nav('/');
    } catch (err) {
      setError(err.message);
    } finally {
      setBusy(false);
    }
  }

  return (
    <AuthShell
      title="Create your account"
      subtitle="Set a strong password and a recovery question for account protection."
      activeTab="register"
    >
      <form className="form" onSubmit={submit}>
        <label>
          Full name
          <input
            required
            autoComplete="name"
            placeholder="Darshan Ankalagi"
            value={name}
            onChange={(e) => setName(e.target.value)}
          />
        </label>
        <label>
          Email address
          <input
            type="email"
            required
            autoComplete="email"
            placeholder="you@example.com"
            value={email}
            onChange={(e) => setEmail(e.target.value)}
          />
        </label>
        <PasswordInput
          label="Password"
          value={password}
          onChange={(e) => setPassword(e.target.value)}
          placeholder="Create a strong password"
          autoComplete="new-password"
        />
        <PasswordChecklist password={password} />
        <label>
          Security question (used for password recovery)
          <select value={securityQuestion} onChange={(e) => setSecurityQuestion(e.target.value)}>
            {SECURITY_QUESTIONS.map((q) => (
              <option key={q.value} value={q.value}>{q.label}</option>
            ))}
          </select>
        </label>
        <label>
          Security answer
          <input
            required
            minLength={2}
            placeholder="Your private answer"
            value={securityAnswer}
            onChange={(e) => setSecurityAnswer(e.target.value)}
          />
        </label>
        {error && <div className="error">{error}</div>}
        <button className="btn auth-submit" disabled={busy}>
          {busy ? 'Creating account…' : 'Create Account'}
        </button>
        <p className="muted center small">
          Already have an account? <Link to="/login">Sign In</Link>
        </p>
      </form>
    </AuthShell>
  );
}

export function ForgotPassword() {
  const nav = useNavigate();
  const loc = useLocation();
  const email = loc.state?.email ?? '';
  const question = loc.state?.question ?? '';

  const [step, setStep] = useState('verifyAnswer'); // 'verifyAnswer' | 'setPassword'
  const [securityAnswer, setSecurityAnswer] = useState('');
  const [resetToken, setResetToken] = useState('');
  const [newPassword, setNewPassword] = useState('');
  const [confirmPassword, setConfirmPassword] = useState('');
  const [error, setError] = useState('');
  const [busy, setBusy] = useState(false);

  if (!email || !question) {
    return (
      <Navigate
        to="/login"
        replace
        state={{ notice: 'Enter your registered email address on Sign In, then click Forgot password.' }}
      />
    );
  }

  async function verifyAnswer(e) {
    e.preventDefault();
    setError('');
    setBusy(true);
    try {
      const res = await api.verifySecurityAnswer({ email, securityAnswer });
      setResetToken(res.resetToken);
      setStep('setPassword');
    } catch (err) {
      setError(err.message);
    } finally {
      setBusy(false);
    }
  }

  async function submitReset(e) {
    e.preventDefault();
    if (!isPasswordStrong(newPassword)) {
      setError('New password must meet all strength requirements below.');
      return;
    }
    if (newPassword !== confirmPassword) {
      setError('Passwords do not match.');
      return;
    }
    setError('');
    setBusy(true);
    try {
      await api.resetPassword({ email, resetToken, newPassword });
      logout();
      nav('/login', {
        state: {
          email,
          notice: 'Password reset successful! Sign in with your new password.',
        },
      });
    } catch (err) {
      setError(err.message);
    } finally {
      setBusy(false);
    }
  }

  return (
    <AuthShell
      title={step === 'verifyAnswer' ? 'Verify your identity' : 'Set new password'}
      subtitle={
        step === 'verifyAnswer'
          ? 'Answer your security question to unlock password reset.'
          : 'Identity verified! Choose a strong new password for your account.'
      }
    >
      {step === 'verifyAnswer' ? (
        <form className="form" onSubmit={verifyAnswer}>
          <div className="locked-email">
            Registered email: <strong>{email}</strong>
          </div>
          <div className="info-box">
            <strong>Security question:</strong> {question}
          </div>
          <label>
            Your security answer
            <input
              required
              autoFocus
              placeholder="Enter your security answer"
              value={securityAnswer}
              onChange={(e) => setSecurityAnswer(e.target.value)}
            />
          </label>
          {error && <div className="error">{error}</div>}
          <button className="btn auth-submit" disabled={busy || !securityAnswer.trim()}>
            {busy ? 'Verifying…' : 'Verify Answer'}
          </button>
          <p className="muted center small">
            <Link to="/login" state={{ email }}>Back to Sign In</Link>
          </p>
        </form>
      ) : (
        <form className="form" onSubmit={submitReset}>
          <div className="success-box">
            Security answer verified for <strong>{email}</strong>. You can now change your password.
          </div>
          <PasswordInput
            label="New password"
            value={newPassword}
            onChange={(e) => setNewPassword(e.target.value)}
            placeholder="Choose a strong password"
            autoComplete="new-password"
          />
          <PasswordChecklist password={newPassword} />
          <PasswordInput
            label="Confirm new password"
            value={confirmPassword}
            onChange={(e) => setConfirmPassword(e.target.value)}
            placeholder="Re-enter new password"
            autoComplete="new-password"
          />
          {error && <div className="error">{error}</div>}
          <button className="btn auth-submit" disabled={busy}>
            {busy ? 'Updating password…' : 'Change Password'}
          </button>
        </form>
      )}
    </AuthShell>
  );
}

export function ChangePassword() {
  const nav = useNavigate();
  const [currentPassword, setCurrentPassword] = useState('');
  const [newPassword, setNewPassword] = useState('');
  const [confirmPassword, setConfirmPassword] = useState('');
  const [error, setError] = useState('');
  const [busy, setBusy] = useState(false);

  async function submit(e) {
    e.preventDefault();
    if (!isPasswordStrong(newPassword)) {
      setError('New password must meet all strength requirements below.');
      return;
    }
    if (newPassword !== confirmPassword) {
      setError('Passwords do not match.');
      return;
    }
    setError('');
    setBusy(true);
    try {
      await api.changePassword({ currentPassword, newPassword });
      logout();
      nav('/login', {
        state: { notice: 'Password updated! Please sign in with your new password.' },
      });
    } catch (err) {
      setError(err.message);
    } finally {
      setBusy(false);
    }
  }

  return (
    <div className="card" style={{ maxWidth: 460, margin: '1.5rem auto' }}>
      <h2>Change Password</h2>
      <p className="muted small">Enter your current password to verify your identity and set a new strong password.</p>
      <form className="form" onSubmit={submit}>
        <PasswordInput
          label="Current password"
          value={currentPassword}
          onChange={(e) => setCurrentPassword(e.target.value)}
          placeholder="Enter current password"
          autoComplete="current-password"
        />
        <PasswordInput
          label="New password"
          value={newPassword}
          onChange={(e) => setNewPassword(e.target.value)}
          placeholder="Create a strong password"
          autoComplete="new-password"
        />
        <PasswordChecklist password={newPassword} />
        <PasswordInput
          label="Confirm new password"
          value={confirmPassword}
          onChange={(e) => setConfirmPassword(e.target.value)}
          placeholder="Re-enter new password"
          autoComplete="new-password"
        />
        {error && <div className="error">{error}</div>}
        <div className="actions">
          <button className="btn" disabled={busy}>{busy ? 'Updating…' : 'Update Password'}</button>
          <Link to="/" className="btn ghost">Cancel</Link>
        </div>
      </form>
    </div>
  );
}
